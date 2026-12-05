#!/usr/bin/env bash
# Run the desktop app on a hidden X display and drive it with the mouse and keyboard, so an agent
# can check a UI change and capture screenshots without touching the user's screen or data.
# Linux only: needs Xvfb, xdotool and ImageMagick (import, convert).
set -euo pipefail

cd "$(dirname "$0")/.."
DISPLAY_NUMBER=${DESKTOP_DISPLAY:-:99}
STATE=${XDG_RUNTIME_DIR:-/tmp}/islamsenegal-desktop-drive
# A fixed sandbox: library database and preferences are reset by start, never the user's own.
DATA_DIR=$STATE/data
PREFS_NODE=islamsenegal-desktop-sandbox
export DISPLAY=$DISPLAY_NUMBER

usage() {
    cat <<EOF
Usage: scripts/desktop-drive.sh <command>

  start [WxH]          start Xvfb and the app (default 1280x800), wait for the window
  shot <file> [WxH+X+Y] capture the window (or a crop of the screen) as PNG
  click <x> <y>        move the pointer and click; coordinates are window pixels
  hover <x> <y>        move the pointer only (tooltips appear after 450 ms)
  key <keys...>        send keys to the window, e.g. Tab, Escape, alt+Left, space
  type <text>          type text into the focused field
  resize <WxH>         resize the window (narrow layout starts below 800 dp)
  stop                 quit the app and Xvfb

Wait with sleep between an action and a shot: the app animates and loads over the network.
Data lives in $DATA_DIR and preferences node $PREFS_NODE. KEEP_DATA=1 start keeps them.
EOF
}

fail() {
    printf 'desktop-drive: %s\n' "$1" >&2
    exit 1
}

window() {
    [[ -f $STATE/window ]] || fail 'not running; use start first.'
    cat "$STATE/window"
}

start() {
    local size=${1:-1280x800} id
    for tool in Xvfb xdotool import; do command -v "$tool" >/dev/null || fail "$tool is required."; done
    [[ ! -f $STATE/window ]] || fail 'already running; use stop first.'
    mkdir -p "$STATE"
    if [[ -z ${KEEP_DATA:-} ]]; then
        rm -rf "$DATA_DIR" "$HOME/.java/.userPrefs/$PREFS_NODE"
    fi
    mkdir -p "$DATA_DIR"
    # A crashed Xvfb leaves its lock behind and the next one refuses to start.
    if ! xdotool getmouselocation >/dev/null 2>&1; then
        rm -f "/tmp/.X${DISPLAY_NUMBER#:}-lock"
        setsid Xvfb "$DISPLAY_NUMBER" -screen 0 1600x1000x24 >"$STATE/xvfb.log" 2>&1 </dev/null &
        echo $! >"$STATE/xvfb.pid"
        sleep 2
    fi
    # setsid: the app outlives the shell that started it, which agent shells end after each call.
    ISLAMSENEGAL_DESKTOP_DATA_DIR=$DATA_DIR ISLAMSENEGAL_DESKTOP_PREFS_NODE=$PREFS_NODE \
        setsid ./gradlew -q :desktopApp:run >"$STATE/app.log" 2>&1 </dev/null &
    for _ in $(seq 1 180); do
        id=$(xdotool search --name '^Islam Sénégal$' 2>/dev/null | head -1 || true)
        [[ -n $id ]] && break
        sleep 1
    done
    [[ -n ${id:-} ]] || fail "no window after 180 s; see $STATE/app.log"
    echo "$id" >"$STATE/window"
    xdotool windowmove "$id" 0 0 windowsize "$id" "${size%x*}" "${size#*x}"
    # Xvfb has no window manager to focus the window, so keys go nowhere until it is focused once.
    # Focus it only here: refocusing later drops focus from the text field a click selected.
    xdotool windowfocus --sync "$id"
    sleep 2
    printf 'Running on %s, window %s (%s). Log: %s\n' "$DISPLAY_NUMBER" "$id" "$size" "$STATE/app.log"
}

shot() {
    local file=${1:?a file is required} crop=${2:-}
    if [[ -n $crop ]]; then
        import -window root -crop "$crop" "$file"
    else
        import -window "$(window)" "$file"
    fi
    printf '%s\n' "$file"
}

stop() {
    # Only the sandboxed app: a desktop app the user started has no sandbox node in its environment.
    # The bracket keeps pgrep from matching this script's own command line.
    local pid
    for pid in $(pgrep -f '[c]om.islamsenegal.desktop.MainKt' || true); do
        if tr '\0' '\n' <"/proc/$pid/environ" 2>/dev/null | grep -qx "ISLAMSENEGAL_DESKTOP_PREFS_NODE=$PREFS_NODE"; then
            kill "$pid"
        fi
    done
    if [[ -f $STATE/xvfb.pid ]]; then
        kill "$(cat "$STATE/xvfb.pid")" 2>/dev/null || true
    fi
    rm -f "$STATE/window" "$STATE/xvfb.pid"
}

case ${1:-} in
    start) start "${2:-}" ;;
    shot) shot "${2:-}" "${3:-}" ;;
    click) window >/dev/null && xdotool mousemove "${2:?x}" "${3:?y}" click 1 ;;
    hover) window >/dev/null && xdotool mousemove "${2:?x}" "${3:?y}" ;;
    key) window >/dev/null && shift && xdotool key --delay 80 "$@" ;;
    type) window >/dev/null && xdotool type --delay 60 "${2:?text}" ;;
    resize) xdotool windowsize "$(window)" "${2%x*}" "${2#*x}" ;;
    stop) stop ;;
    -h|--help|help|'') usage ;;
    *) usage >&2; fail "unknown command: $1" ;;
esac
