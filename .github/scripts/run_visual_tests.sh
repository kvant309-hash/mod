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
TEMP_SCREENSHOT="$OUTPUT_DIR/menu-current.png"
mkdir -p "$OUTPUT_DIR"
rm -f "$SCREENSHOT" "$CLIENT_LOG" "$OPENGL_INFO" "$TEMP_SCREENSHOT"

for tool in xdotool scrot identify glxinfo tesseract awk; do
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

click_label() {
  local pattern="$1"
  local description="$2"
  local attempt
  local max_attempts="${3:-45}"
  local coordinates
  local x
  local y

  for attempt in $(seq 1 "$max_attempts"); do
    if ! kill -0 "$CLIENT_PID" 2>/dev/null; then
      printf 'Minecraft exited while waiting for menu control: %s\n' "$description" >&2
      tail -n 180 "$CLIENT_LOG" >&2 || true
      return 1
    fi

    scrot --overwrite "$TEMP_SCREENSHOT"
    coordinates="$(tesseract "$TEMP_SCREENSHOT" stdout --psm 11 tsv 2>/dev/null |
      awk -F '\t' -v pattern="$pattern" '
        $1 == 5 && tolower($12) ~ pattern {
          x = $7 + int($9 / 2)
          y = $8 + int($10 / 2)
          last_x = x
          last_y = y
          found = 1
        }
        END {
          if (found) printf "%d %d", last_x, last_y
        }
      ')"

    if [[ -n "$coordinates" ]]; then
      read -r x y <<<"$coordinates"
      xdotool mousemove "$x" "$y" click 1
      printf 'Clicked menu control "%s" at %s,%s\n' "$description" "$x" "$y"
      sleep 2
      return 0
    fi
    sleep 1
  done

  printf 'Timed out waiting for menu control: %s\n' "$description" >&2
  scrot --overwrite "$OUTPUT_DIR/menu-timeout.png"
  tesseract "$OUTPUT_DIR/menu-timeout.png" stdout --psm 6 >&2 || true
  return 1
}

# The first-run accessibility prompt is stable at the center-bottom of the 854x480 UI.
# The UI is centered in the 1280x720 virtual display.
xdotool mousemove 640 565 click 1
sleep 3
scrot --overwrite "$OUTPUT_DIR/main-menu.png"

# Tab focuses the first title-screen button (Singleplayer); Enter activates it.
xdotool key Tab
sleep 0.3
xdotool key Return
sleep 5
scrot --overwrite "$OUTPUT_DIR/world-selection.png"

# The Create New World button is the bottom-right action on the world selection screen.
# Capture OCR text as a diagnostic even if the click layout changes.
tesseract "$OUTPUT_DIR/world-selection.png" stdout --psm 6 >"$OUTPUT_DIR/world-selection-ocr.txt" 2>&1 || true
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

# Capture immediately: the visual-test entity intentionally has a limited lifetime.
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
 "accessibility prompt" 8; then
  printf '%s\n' "Accessibility prompt was not detected; checking whether the main menu is already open."
fi

click_label '^(singleplayer|single player)$' "Singleplayer"
click_label '^(create)$' "Create New World"
click_label '^(create)$' "Create World"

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

# Capture immediately: the visual-test entity intentionally has a limited lifetime.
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
