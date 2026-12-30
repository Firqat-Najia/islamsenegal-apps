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

[[ $failed -eq 0 ]] && echo "slack-release.sh: $checked release bodies checked"
exit $failed
