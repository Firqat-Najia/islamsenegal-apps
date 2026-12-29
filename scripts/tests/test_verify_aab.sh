#!/usr/bin/env bash
# verify-aab.sh against bundles signed here with throwaway keys. Runs outside the Python image of
# `make ci` because it needs jarsigner and keytool from the JDK.
set -euo pipefail
source=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"

mkdir bin scripts files
# bundletool stand-in: answers the three manifest queries.
cat > bin/java <<'JAVA'
#!/bin/sh
case "$*" in
    *versionName) echo 1.2.3 ;;
    *versionCode) echo 10203 ;;
    *) echo com.islam.senegal ;;
esac
JAVA
chmod +x bin/java
cp "$source/verify-aab.sh" scripts/

for key in upload other; do
    keytool -genkeypair -keystore keys.p12 -storepass password -alias "$key" -keyalg RSA \
        -dname "CN=$key" -validity 10000 2>/dev/null
done
keytool -list -v -keystore keys.p12 -storepass password -alias upload |
    sed -n 's/^[[:space:]]*SHA256: //p' > scripts/android-upload-certificate.sha256
sign() { jarsigner -keystore keys.p12 -storepass password "$1" "$2" > /dev/null 2>&1; }

echo code > files/classes.dex
echo more > files/added.dex
jar cf unsigned.aab -C files classes.dex
for name in good other; do cp unsigned.aab "$name.aab"; done
sign good.aab upload
sign other.aab other
cp good.aab added.aab
jar uf added.aab -C files added.dex
cp added.aab two-signers.aab
sign two-signers.aab other
cp good.aab changed.aab
echo changed > files/classes.dex
jar uf changed.aab -C files classes.dex

failed=0
expect() { # bundle, exit code, message
    local status=0 output
    output=$(PATH="$work/bin:$PATH" scripts/verify-aab.sh bundletool.jar "$1.aab" 1.2.3 10203 2>&1) || status=$?
    if [[ $status != "$2" || $output != *"$3"* ]]; then
        printf '%s: exit %s, expected %s and "%s":\n%s\n' "$1" "$status" "$2" "$3" "$output" >&2
        failed=1
    fi
}
expect good 0 'signed with the upload key, 1.2.3 (10203)'
expect unsigned 1 'is not signed'
expect changed 1 'is not signed'
expect other 1 'expected only the upload certificate'
expect added 1 'entries that are not signed'
expect two-signers 1 'expected only the upload certificate'

[[ $failed -eq 0 ]] && echo 'verify-aab.sh: 6 bundles checked'
exit $failed
