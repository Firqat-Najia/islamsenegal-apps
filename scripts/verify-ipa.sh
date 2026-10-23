#!/usr/bin/env bash
# Checks an exported IPA before it is attached to a GitHub release: signed, with a provisioning
# profile, and carrying the expected version and build number.
# Usage: scripts/verify-ipa.sh <app.ipa> <version> <build number>
set -euo pipefail
ipa=$1 version=$2 build=$3

app=$(unzip -Z1 "$ipa" | grep -m1 -oE '^Payload/[^/]+\.app/' || true)
[[ -n $app ]] || { echo "::error::$ipa has no Payload/*.app"; exit 1; }

read -r name code < <(unzip -p "$ipa" "${app}Info.plist" | python3 -c '
import plistlib, sys
p = plistlib.loads(sys.stdin.buffer.read())
print(p["CFBundleShortVersionString"], p["CFBundleVersion"])')

failed=0
[[ $name == "$version" ]] || { echo "::error::CFBundleShortVersionString is $name, expected $version"; failed=1; }
[[ $code == "$build" ]] || { echo "::error::CFBundleVersion is $code, expected $build"; failed=1; }
for f in _CodeSignature/CodeResources embedded.mobileprovision; do
    unzip -Z1 "$ipa" | grep -qxF "$app$f" || { echo "::error::$ipa has no $app$f (not signed)"; failed=1; }
done

[[ $failed -eq 0 ]] && echo "$ipa: signed, $name ($code)"
exit $failed
