#!/usr/bin/env bash
# Checks a release App Bundle before it is attached to a GitHub release and before it goes to Play:
# every entry signed with the upload key, and the expected package, version name and version code.
# android-upload-certificate.sha256 holds the fingerprint of the upload certificate, which is public;
# change it together with the upload key (keytool -printcert -jarfile <app.aab> prints it).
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

expected=$(<"$(dirname "$0")/android-upload-certificate.sha256")
status=0
signature=$(jarsigner -verify -strict "$aab" 2>&1) || status=$?
# Expects a single self-signed upload certificate: a certificate with a chain prints the issuer's
# fingerprint too and fails the match below. Revisit this check if the upload key changes.
signers=$(keytool -printcert -jarfile "$aab" 2>/dev/null | sed -n 's/^[[:space:]]*SHA256: //p' | sort -u || true)
if ! grep -q '^jar verified' <<<"$signature"; then
    echo "::error::$aab is not signed"
    failed=1
elif (( status & 16 )); then # the other -strict bits only say that the certificate is self-signed
    echo "::error::$aab has entries that are not signed"
    failed=1
elif [[ $signers != "$expected" ]]; then
    echo "::error::$aab is signed with ${signers//$'\n'/ and }, expected only the upload certificate $expected"
    failed=1
fi

[[ $failed -eq 0 ]] && echo "$aab: signed with the upload key, $name ($code)"
exit $failed
