#!/usr/bin/env bash
# Capture the emulator screen, scaled down so an agent can read it cheaply: scripts/screenshot.sh out.png [width]
set -euo pipefail
out=${1:?usage: scripts/screenshot.sh out.png [width]}
width=${2:-432}
adb=${ADB:-adb}
resize=$(command -v magick || command -v convert) || { echo 'Install ImageMagick (magick or convert).' >&2; exit 1; }
"$adb" exec-out screencap -p | "$resize" png:- -resize "${width}x" "$out"
echo "$out"
