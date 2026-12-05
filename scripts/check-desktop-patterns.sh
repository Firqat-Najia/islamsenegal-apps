#!/usr/bin/env bash
# Desktop UI conventions that a text search can enforce. Each rule names the helper to use instead.
set -euo pipefail

cd "$(dirname "$0")/../desktopApp/src/main/kotlin"
status=0

check() {
    local pattern=$1 message=$2 allowed=${3:-} matches
    matches=$(grep -rnE "$pattern" --include='*.kt' . | { [[ -n $allowed ]] && grep -v "^\./$allowed:" || cat; }) || true
    if [[ -n $matches ]]; then
        printf '%s\n%s\n\n' "$message" "$matches" >&2
        status=1
    fi
}

check '\.onFocusChanged \{ *[A-Za-z]+ = it\.isFocused *\}' \
    'Focus rings: use .onFocusVisibleChanged { focused = it } (DesktopTheme.kt) so a mouse click or a focus request draws no ring. Text fields keep onFocusChanged with hasFocus.'
check 'widthIn\(max = (960|DESKTOP_PAGE_WIDTH)' \
    'Page frame: take start/end padding from pageInsets() (DesktopTheme.kt) so every section starts at the same edge and the scrollbar stays at the pane edge.'
check 'TooltipArea\(' \
    'Tooltips: use DesktopTooltip, which places the tooltip above its control instead of under the pointer.' \
    com/islamsenegal/desktop/DesktopTheme.kt

exit $status
