#!/usr/bin/env bash
set -Eeuo pipefail
if [[ -z "${DISPLAY:-}" ]]; then printf '%s\n' "DISPLAY is not set. Run inside xvfb-run." >&2; exit 2; fi
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
OUTPUT_DIR="$ROOT_DIR/build/visual-tests"
SCREENSHOT="$OUTPUT_DIR/dagon-beam-in-world.png"
CLIENT_LOG="$OUTPUT_DIR/minecraft-client.log"
OPENGL_INFO="$OUTPUT_DIR/opengl-info.txt"
TEMP_SCREENSHOT="$OUTPUT_DIR/menu-current.png"
mkdir -p "$OUTPUT_DIR"
rm -f "$SCREENSHOT" "$CLIENT_LOG" "$OPENGL_INFO" "$TEMP_SCREENSHOT"
for tool in xdotool scrot identify glxinfo tesseract; do
  if ! command -v "$tool" >/dev/null 2>&1; then printf 'Required tool missing: %s\n' "$tool" >&2; exit 2; fi
done
glxinfo -B >"$OPENGL_INFO" 2>&1
cd "$ROOT_DIR"
export LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe _JAVA_AWT_WM_NONREPARENTING=1
setsid timeout --signal=TERM --kill-after=15s 480s gradle runClient -PgameTest=true -PvisualTest=true --no-daemon >"$CLIENT_LOG" 2>&1 &
CLIENT_PID=$!
cleanup() { if kill -0 "$CLIENT_PID" 2>/dev/null; then kill -- "-$CLIENT_PID" 2>/dev/null || true; wait "$CLIENT_PID" 2>/dev/null || true; fi; }
trap cleanup EXIT
WINDOW_ID=""
for attempt in $(seq 1 240); do
  if ! kill -0 "$CLIENT_PID" 2>/dev/null; then printf '%s\n' "Minecraft exited before creating a window." >&2; tail -n 160 "$CLIENT_LOG" >&2 || true; exit 1; fi
  WINDOW_ID="$(xdotool search --onlyvisible --name 'Minecraft' 2>/dev/null | head -n 1 || true)"
  if [[ -n "$WINDOW_ID" ]]; then break; fi
  sleep 1
done
if [[ -z "$WINDOW_ID" ]]; then printf '%s\n' "Timed out waiting for Minecraft window." >&2; tail -n 160 "$CLIENT_LOG" >&2 || true; exit 1; fi
click_text() {
  local pattern="$1"
  local timeout_seconds="$2"
  local found=""
  for attempt in $(seq 1 "$timeout_seconds"); do
    scrot --overwrite "$TEMP_SCREENSHOT"
    found="$(tesseract "$TEMP_SCREENSHOT" stdout 2>/dev/null | grep -i -m 1 "$pattern" || true)"
    if [[ -n "$found" ]]; then
      local coordinates
      coordinates="$(tesseract "$TEMP_SCREENSHOT" stdout tsv 2>/dev/null | awk -F '\t' -v p="$pattern" 'tolower($12) ~ tolower(p) { x=$7+($9/2); y=$8+($10/2); found=1 } END { if (found) printf "%.0f %.0f",x,y }')"
      if [[ -n "$coordinates" ]]; then
        xdotool mousemove $coordinates click 1
        sleep 3
        return 0
      fi
    fi
    sleep 1
  done
  printf 'Could not find menu text: %s\n' "$pattern" >&2
  tesseract "$TEMP_SCREENSHOT" stdout >&2 2>/dev/null || true
  return 1
}
click_text "Continue" 45
click_text "Singleplayer" 45
click_text "Create New World" 60
click_text "Create New World" 60
for attempt in $(seq 1 240); do
  if grep -q "DAGON_VISUAL_TEST: spawned tier-5 beam entity" "$CLIENT_LOG"; then break; fi
  if ! kill -0 "$CLIENT_PID" 2>/dev/null; then printf '%s\n' "Minecraft exited before the Dagon beam was spawned." >&2; tail -n 200 "$CLIENT_LOG" >&2 || true; exit 1; fi
  sleep 1
done
if ! grep -q "DAGON_VISUAL_TEST: spawned tier-5 beam entity" "$CLIENT_LOG"; then printf '%s\n' "Timed out waiting for the Dagon beam test entity." >&2; tail -n 200 "$CLIENT_LOG" >&2 || true; exit 1; fi
sleep 2
if ! xdotool getwindowname "$WINDOW_ID" >/dev/null 2>&1; then printf '%s\n' "Minecraft window disappeared during the Dagon beam test." >&2; tail -n 200 "$CLIENT_LOG" >&2 || true; exit 1; fi
scrot --overwrite "$SCREENSHOT"
if [[ ! -s "$SCREENSHOT" ]]; then printf '%s\n' "Dagon beam screenshot is missing or empty." >&2; exit 1; fi
DIMENSIONS="$(identify -format '%wx%h' "$SCREENSHOT")"
if [[ "$DIMENSIONS" != "1280x720" ]]; then printf 'Unexpected screenshot dimensions: %s\n' "$DIMENSIONS" >&2; exit 1; fi
printf 'Dagon beam test: entity spawned in active singleplayer world\nMinecraft client window: %s\nScreenshot: %s (%s)\n' "$(xdotool getwindowname "$WINDOW_ID")" "$SCREENSHOT" "$DIMENSIONS"
