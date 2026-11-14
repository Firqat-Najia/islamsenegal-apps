#!/usr/bin/env bash
# Capture locally into the repository using the supplied dedicated emulator.
set -euo pipefail
cd "$(dirname "$0")/.."
out=store/play/screenshots
adb=${ADB:-${ANDROID_HOME:?Set ANDROID_HOME}/platform-tools/adb}
serial=${ANDROID_SERIAL:?Set ANDROID_SERIAL to a dedicated emulator}
[[ $serial == emulator-* ]] || { echo 'Only a dedicated emulator is allowed.' >&2; exit 1; }
out=$(realpath -m "$out")
mkdir -p "$out"
work=$(mktemp -d)
config=store/screenshots.json
width=$(jq -r .width "$config")
height=$(jq -r .height "$config")
density=$(jq -r .density "$config")
[[ $("$adb" -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r') == "$(jq -r .api "$config")" ]]
fixture_pid=
cleanup() {
  if [[ -n $fixture_pid ]]; then kill "$fixture_pid"; wait "$fixture_pid" 2>/dev/null || true; fi
  "$adb" -s "$serial" reverse --remove tcp:18764 >/dev/null 2>&1 || true
  rm -rf "$work"
}
trap cleanup EXIT
"$adb" -s "$serial" shell wm size "${width}x${height}"
"$adb" -s "$serial" shell wm density "$density"
"$adb" -s "$serial" shell cmd uimode night no
"$adb" -s "$serial" shell settings put system font_scale 1.0
for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
  "$adb" -s "$serial" shell settings put global "$scale" 0
done
"$adb" -s "$serial" shell settings put system accelerometer_rotation 0
"$adb" -s "$serial" shell settings put system user_rotation 0
"$adb" -s "$serial" shell settings put global sysui_demo_allowed 1
"$adb" -s "$serial" shell am broadcast -a com.android.systemui.demo -e command enter
"$adb" -s "$serial" shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941
"$adb" -s "$serial" shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
"$adb" -s "$serial" shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
"$adb" -s "$serial" shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e fully true -e mobile hide
"$adb" -s "$serial" reverse tcp:18764 tcp:18764
for locale in $(jq -r '.locales[]' "$config"); do
  mkdir -p "$out/$locale"
  python3 tools/fixture-api/server.py > "$work/$locale-fixture.log" 2>&1 &
  fixture_pid=$!
  for attempt in {1..50}; do
    if curl -fsS http://127.0.0.1:18764/scenario >/dev/null 2>&1; then break; fi
    sleep 0.1
  done
  kill -0 "$fixture_pid"
  "$adb" -s "$serial" shell pm clear com.islam.senegal >/dev/null
  "$adb" -s "$serial" shell cmd locale set-app-locales com.islam.senegal --user 0 --locales "$locale"
  "$adb" -s "$serial" shell am instrument -w com.islam.senegal.test/com.islamsenegal.screenshots.StoreScreenshots > "$work/$locale-scenario.log"
  grep -q SCREENSHOTS_OK "$work/$locale-scenario.log" || { cat "$work/$locale-scenario.log"; exit 1; }
  for screen in $(jq -r '.screens[]' "$config"); do
    "$adb" -s "$serial" pull "/sdcard/Android/data/com.islam.senegal/files/store-screenshots/$screen.png" "$work/$screen.png" >/dev/null
    # RGB JPEG, quality 92, no metadata, resizing, cropping or UI retouching.
    convert "$work/$screen.png" -colorspace sRGB -alpha off -strip -quality 92 "$out/$locale/$screen.jpg"
  done
  "$adb" -s "$serial" shell am force-stop com.islam.senegal
  kill "$fixture_pid"
  wait "$fixture_pid" 2>/dev/null || true
  fixture_pid=
done
python3 scripts/play_screenshots.py
