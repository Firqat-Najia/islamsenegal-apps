#!/usr/bin/env bash
# .github/scripts/slack-release.sh with stand-ins for gh and curl: what the release notes become in
# the message. Runs outside the Python image of `make ci` because it needs jq.
set -euo pipefail
script=$(cd "$(dirname "$0")/../.." && pwd)/.github/scripts/slack-release.sh
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

mkdir "$work/bin"
printf '#!/bin/sh\ncat "%s/release.json"\n' "$work" > "$work/bin/gh"
printf '#!/bin/sh\ncat > "%s/sent.json"\n' "$work" > "$work/bin/curl"
chmod +x "$work/bin/gh" "$work/bin/curl"

failed=0 checked=0
expect() { # markdown line of the release body, expected Slack text
    local sent
    checked=$((checked + 1))
    jq -n --arg body "$1" '{body: $body, url: "https://github.com/owner/apps.kmp/releases/tag/mobile-v1.2.3"}' > "$work/release.json"
    PATH="$work/bin:$PATH" SLACK_WEBHOOK_URL=https://slack.invalid TAG=mobile-v1.2.3 RESULTS='Android build=success' \
        RUN_URL=https://github.com/owner/apps.kmp/actions/runs/1 GH_TOKEN=none GH_REPO=owner/apps.kmp bash "$script"
    sent=$(jq -r '.blocks[1].text | select(.verbatim) | .text' "$work/sent.json")
    if [[ $sent != "$2"$'\n\n<https://github.com/owner/apps.kmp/releases/tag/mobile-v1.2.3|Release notes>' ]]; then
        printf 'Sent:     %s\nExpected: %s\n' "${sent:-(no verbatim text)}" "$2" >&2
        failed=1
    fi
}
expect '## [1.2.3](https://github.com/owner/apps.kmp/compare/mobile-v1.2.2...mobile-v1.2.3) (2026-12-27)' \
    '*<https://github.com/owner/apps.kmp/compare/mobile-v1.2.2...mobile-v1.2.3|1.2.3> (2026-12-27)*'
expect '* **mobile:** save A & B ([#5](https://github.com/owner/apps.kmp/issues/5)) ([abc](https://github.com/owner/apps.kmp/commit/abc))' \
    '• *mobile:* save A &amp; B (<https://github.com/owner/apps.kmp/issues/5|#5>) (<https://github.com/owner/apps.kmp/commit/abc|abc>)'
for text in '[Release notes](https://example.org/)' '[x](!channel)' '[x](https://github.com/owner/other/issues/1)' \
    '[x](https://github.com/owner/apps-kmp/issues/1)' '[x](https://github.com/owner/apps.kmp/|y)' \
    '[x](https://github.com/owner/apps.kmp/../../other/page)' '[x](https://github.com/owner/apps.kmp/%2e%2e/%2e%2e/other)' \
    '[x](https://github.com/owner/apps.kmp/..\..\other)' '[x](https://github.com/owner/apps.kmp/issues/../../../other)' \
    '[x](https://github.com/owner/apps.kmp/commit/abc?x=1)'; do
    expect "$text" "$text"
done
expect '<!channel> <https://example.org/|x>' '&lt;!channel&gt; &lt;https://example.org/|x&gt;'

# Long body with characters that expand when escaped must stay within Slack's 3000-character section cap.
footer=$'\n\n<https://github.com/owner/apps.kmp/releases/tag/mobile-v1.2.3|Release notes>'
check_long() { # label, markdown body, [expected text of each kept line]
    local label=$1 body=$2 expected_line=${3:-} sent body_part line
    checked=$((checked + 1))
    jq -n --arg body "$body" '{body: $body, url: "https://github.com/owner/apps.kmp/releases/tag/mobile-v1.2.3"}' > "$work/release.json"
    rm -f "$work/sent.json"
    PATH="$work/bin:$PATH" SLACK_WEBHOOK_URL=https://slack.invalid TAG=mobile-v1.2.3 RESULTS='Android build=success' \
        RUN_URL=https://github.com/owner/apps.kmp/actions/runs/1 GH_TOKEN=none GH_REPO=owner/apps.kmp bash "$script"
    if [[ ! -f "$work/sent.json" ]]; then
        printf '%s: post was not sent\n' "$label" >&2
        failed=1
        return
    fi
    sent=$(jq -r '.blocks[1].text | select(.verbatim) | .text' "$work/sent.json")
    if (( ${#sent} > 3000 )) || [[ $sent != *"$footer" ]]; then
        printf '%s: length %d exceeds 3000 or footer missing\n' "$label" "${#sent}" >&2
        failed=1
        return
    fi
    body_part=${sent%"$footer"}
    if [[ -z $body_part ]]; then
        printf '%s: body was empty\n' "$label" >&2
        failed=1
        return
    fi
    if [[ $body_part =~ (&[a-z]*|<[^>]*)$ ]]; then
        printf '%s: truncated inside an entity or link\n' "$label" >&2
        failed=1
    fi
    if [[ -n $expected_line ]]; then
        while IFS= read -r line; do
            if [[ $line != "$expected_line" ]]; then
                printf '%s: line cut mid-line: %s\n' "$label" "$line" >&2
                failed=1
                break
            fi
        done <<< "$body_part"
    fi
}
check_long '2500 escaped chars' "$(printf '%*s' 2500 '' | tr ' ' '<')"
check_long '30000 escaped chars' "$(printf '%*s' 30000 '' | tr ' ' '&')"
check_long 'multi-line links' \
    "$(for _ in $(seq 1 40); do printf '%s\n' '* **mobile:** fix item ([#5](https://github.com/owner/apps.kmp/issues/5)) ([abc](https://github.com/owner/apps.kmp/commit/abc))'; done)" \
    '• *mobile:* fix item (<https://github.com/owner/apps.kmp/issues/5|#5>) (<https://github.com/owner/apps.kmp/commit/abc|abc>)'
check_long 'single-line links' "$(for _ in $(seq 1 80); do printf '%s' '[#5](https://github.com/owner/apps.kmp/issues/5)'; done)"
check_long 'one char over limit' "$(printf '%*s' $((3001 - ${#footer})) '' | tr ' ' 'a')"

[[ $failed -eq 0 ]] && echo "slack-release.sh: $checked release bodies checked"
exit $failed
