#!/usr/bin/env bash
# Checks a release App Bundle before it is attached to a GitHub release: signed with the upload key
# (not unsigned, not the debug key) and carrying the expected version name and code.
# Usage: scripts/verify-aab.sh <bundletool.jar> <app.aab> <version> <build number>
set -euo pipefail
jar=$1 aab=$2 version=$3 build=$4

manifest() { java -jar "$jar" dump manifest --bundle "$aab" --xpath "/manifest/@android:$1"; }
name=$(manifest versionName)
code=$(manifest versionCode)
package=$(java -jar "$jar" dump manifest --bundle "$aab" --xpath '/manifest/@package')

failed=0
[[ $package == com.islam.senegal ]] || { echo "::error::Package is $package, expected com.islam.senegal"; failed=1; }
[[ $name == "$version" ]] || { echo "::error::versionName is $name, expected $version"; failed=1; }
[[ $code == "$build" ]] || { echo "::error::versionCode is $code, expected $build"; failed=1; }

signature=$(jarsigner -verify -verbose -certs "$aab" 2>&1 || true)
if ! grep -q '^jar verified' <<<"$signature"; then
    echo "::error::$aab is not signed"
    failed=1
elif grep -q 'CN=Android Debug' <<<"$signature"; then
    echo "::error::$aab is signed with the debug key"
    failed=1
fi

[[ $failed -eq 0 ]] && echo "$aab: signed, $name ($code)"
exit $failed
