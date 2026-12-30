#!/usr/bin/env bash
# Posts one release outcome to Slack through an incoming webhook (the channel is fixed by the webhook).
# Everything arrives through the environment, never interpolated into a script: the changelog is
# built from untrusted commit titles.
#   SLACK_WEBHOOK_URL  secrets.SLACK_RELEASES_WEBHOOK; empty skips the post
#   TAG                release tag, <app>-vX.Y.Z
#   RESULTS            one "label=result" per line, result as in `needs.<job>.result`
#   RUN_URL            link to the workflow run, shown when something did not succeed
#   GH_TOKEN, GH_REPO  read the release body and URL
set -euo pipefail

[ -n "${SLACK_WEBHOOK_URL:-}" ] || { echo "::warning::SLACK_RELEASES_WEBHOOK not set, skipping"; exit 0; }

app=${TAG%-v*}
version=${TAG##*-v}
name="islamsenegal ${app} ${version}"

ok=true
while IFS='=' read -r label result; do
  [ -z "$label" ] || [ "$result" = success ] || ok=false
done <<< "$RESULTS"

if $ok; then
  header=":white_check_mark: *${name}* released"
else
  header=":x: *${name}* release incomplete (<${RUN_URL}|run>)"
fi

# Several results, or any failure, get a line each; a lone success needs none.
lines=""
if ! $ok || [ "$(printf '%s\n' "$RESULTS" | grep -c .)" -gt 1 ]; then
  lines=$(printf '%s\n' "$RESULTS" | sed -E '/^$/d; s/^([^=]+)=success$/• \1: :white_check_mark:/; s/^([^=]+)=(.+)$/• \1: *\2*/')
fi

# The outcome is posted even when the release or its notes cannot be fetched.
release=$(gh release view "$TAG" --json body,url 2>/dev/null || echo '{}')
url=$(jq -r --arg fallback "https://github.com/${GH_REPO}/releases/tag/${TAG}" '.url // $fallback' <<< "$release")

# Cut the raw body first so the escaped text stays within one command argument, then escape &, <
# and > and convert GitHub markdown -> mrkdwn before truncating in jq so the final section stays
# within Slack's 3000-character limit without cutting inside an entity or a link.
# Only the links release-please writes, to a comparison, commit, issue or pull request of this
# repository, become Slack links. Any other link from a commit title stays plain text, and
# `verbatim` below keeps Slack from turning plain text into links or mentions.
# Link in text, not a button: a button click posts an interaction event and the webhook app has no interactivity URL.
repo=${GH_REPO//./\\.}
notes=$(jq -r '(.body // "")[0:20000]' <<< "$release" \
  | sed -E 's/&/\&amp;/g; s/</\&lt;/g; s/>/\&gt;/g' \
  | sed -E 's/^#+ +(.*)$/*\1*/; s/^[*-] +/• /; s/\*\*/*/g' \
  | sed -E "s#\[([^]]+)\]\((https://github\.com/$repo/(compare|commit|issues|pull)/[A-Za-z0-9._-]+)\)#<\2|\1>#g")

jq -n --arg header "$header" --arg lines "$lines" --arg notes "$notes" --arg url "$url" '
  def fit($s; $max):
    if $max <= 0 then ""
    elif ($s | length) <= $max then $s
    else
      ($s | split("\n") | reduce .[] as $line (
        {out: "", full: false, any: false};
        if .full then .
        else
          (if .any then .out + "\n" + $line else $line end) as $next |
          if ($next | length) <= $max then .out = $next | .any = true else .full = true end
        end
      )) as $fitted |
      if $fitted.any then $fitted.out
      else ($s[0:$max] | sub("(<[^>]*|&[a-z]*)$"; ""))
      end
    end;
  ("\n\n<" + $url + "|Release notes>") as $footer |
  {
    text: $header,
    blocks: [
      {type: "section", text: {type: "mrkdwn", text: ($header + (if $lines == "" then "" else "\n" + $lines end))}},
      {type: "section", text: {type: "mrkdwn", text: (fit($notes; 3000 - ($footer | length)) + $footer), verbatim: true}}
    ]
  }' | curl -fsS -X POST -H 'Content-type: application/json' --data @- "$SLACK_WEBHOOK_URL"
