#!/usr/bin/env bash
set -Eeuo pipefail

if [[ -z "${DISPLAY:-}" ]]; then
  printf '%s\n' "DISPLAY is not set. Run inside xvfb-run." >&2
  exit 2
fi

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
OUTPUT_DIR="$ROOT_DIR/build/visual-tests"
SCREENSHOT="$OUTPUT_DIR/dagon-beam-in-world.png"
CLIENT_LOG="$OUTPUT_DIR/minecraft-client.log"
OPENGL_INFO="$OUTPUT_DIR/opengl-info.txt"
mkdir -p "$OUTPUT_DIR"
rm -f "$SCREENSHOT" "$CLIENT_LOG" "$OPENGL_INFO"

for tool in xdotool scrot identify glxinfo convert; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    printf 'Required tool missing: %s\n' "$tool" >&2
    exit 2
  fi
done

glxinfo -B >"$OPENGL_INFO" 2>&1
cd "$ROOT_DIR"
export LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe _JAVA_AWT_WM_NONREPARENTING=1

setsid timeout --signal=TERM --kill-after=15s 480s gradle runClient -PgameTest=true -PvisualTest=true --no-daemon >"$CLIENT_LOG" 2>&1 &
CLIENT_PID=$!

cleanup() {
  if kill -0 "$CLIENT_PID" 2>/dev/null; then
    kill -- "-$CLIENT_PID" 2>/dev/null || true
    wait "$CLIENT_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

WINDOW_ID=""
for attempt in $(seq 1 240); do
  if ! kill -0 "$CLIENT_PID" 2>/dev/null; then
    printf '%s\n' "Minecraft exited before creating a window." >&2
    tail -n 160 "$CLIENT_LOG" >&2 || true
    exit 1
  fi
  WINDOW_ID="$(xdotool search --onlyvisible --name 'Minecraft' 2>/dev/null | head -n 1 || true)"
  if [[ -n "$WINDOW_ID" ]]; then
    break
  fi
  sleep 1
done

if [[ -z "$WINDOW_ID" ]]; then
  printf '%s\n' "Timed out waiting for Minecraft window." >&2
  tail -n 160 "$CLIENT_LOG" >&2 || true
  exit 1
fi

# Minecraft renders an 854x480 client area centered inside the 1280x720 virtual display.
# The accessibility prompt's Continue button is at the lower center of that client area.
# The window appears before Minecraft finishes loading its first-run screens.
# Wait for resource loading so the click cannot land on the red Forge loading screen.
# Wait until the red Forge loading screen is gone. It can take longer than a fixed delay.
LOADING_FINISHED=0
for attempt in $(seq 1 240); do
  if ! kill -0 "$CLIENT_PID" 2>/dev/null; then
    printf '%s\\n' "Minecraft exited while loading its first-run screens." >&2
    tail -n 180 "$CLIENT_LOG" >&2 || true
    exit 1
  fi
  scrot --overwrite "$OUTPUT_DIR/loading-current.png"
  CENTER_PIXEL="$(convert "$OUTPUT_DIR/loading-current.png" -format '%[pixel:p{640,360}]' info:)"
  if [[ "$CENTER_PIXEL" != "srgb(239,50,61)" ]]; then
    LOADING_FINISHED=1
    break
  fi
  sleep 1
done
if [[ "$LOADING_FINISHED" -ne 1 ]]; then
  printf '%s\\n' "Timed out waiting for the Minecraft first-run screen." >&2
  exit 1
fi
xdotool mousemove --sync --window "$WINDOW_ID" 427 445 click 1
sleep 4
scrot --overwrite "$OUTPUT_DIR/main-menu.png"

# Tab focuses Singleplayer on the title screen.
xdotool key Tab
sleep 0.3
xdotool key Return
sleep 5
scrot --overwrite "$OUTPUT_DIR/world-selection.png"

# The Create New World action is the lower-center action on the world-selection screen.
xdotool mousemove --sync --window "$WINDOW_ID" 427 445 click 1
sleep 5
scrot --overwrite "$OUTPUT_DIR/create-world.png"

# Activate Create World on the world-creation screen.
xdotool mousemove --sync --window "$WINDOW_ID" 427 445 click 1

for attempt in $(seq 1 240); do
  if grep -q "DAGON_VISUAL_TEST: spawned tier-5 beam entity" "$CLIENT_LOG"; then
    break
  fi
  if ! kill -0 "$CLIENT_PID" 2>/dev/null; then
    printf '%s\n' "Minecraft exited before the Dagon beam was spawned." >&2
    tail -n 200 "$CLIENT_LOG" >&2 || true
    exit 1
  fi
  sleep 1
done

if ! grep -q "DAGON_VISUAL_TEST: spawned tier-5 beam entity" "$CLIENT_LOG"; then
  printf '%s\n' "Timed out waiting for the Dagon beam test entity." >&2
  tail -n 200 "$CLIENT_LOG" >&2 || true
  exit 1
fi

# The client-side visual-test beam stays alive for 80 ticks; capture it immediately.
sleep 0.5
if ! xdotool getwindowname "$WINDOW_ID" >/dev/null 2>&1; then
  printf '%s\n' "Minecraft window disappeared during the Dagon beam test." >&2
  tail -n 200 "$CLIENT_LOG" >&2 || true
  exit 1
fi

scrot --overwrite "$SCREENSHOT"
if [[ ! -s "$SCREENSHOT" ]]; then
  printf '%s\n' "Dagon beam screenshot is missing or empty." >&2
  exit 1
fi

DIMENSIONS="$(identify -format '%wx%h' "$SCREENSHOT")"
if [[ "$DIMENSIONS" != "1280x720" ]]; then
  printf 'Unexpected screenshot dimensions: %s\n' "$DIMENSIONS" >&2
  exit 1
fi

printf 'Dagon beam test: entity spawned in active singleplayer world\nMinecraft client window: %s\nScreenshot: %s (%s)\n' "$(xdotool getwindowname "$WINDOW_ID")" "$SCREENSHOT" "$DIMENSIONS"
