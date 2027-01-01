#!/usr/bin/env bash
# Verify a release IPA: bundle ID, version, build number and signing files everywhere, and the
# signature itself, by our Apple team, where codesign exists (macOS). The last line says which.
# Usage: scripts/verify-ipa.sh <app.ipa> <version> <build number>
set -euo pipefail
python3 - "$@" <<'PY'
import plistlib
import re
import sys
import zipfile

ipa, version, build = sys.argv[1:]
try:
    with zipfile.ZipFile(ipa) as archive:
        names = archive.namelist()
        roots = [n for n in names if re.fullmatch(r"Payload/[^/]+\.app/Info.plist", n)]
        if len(roots) != 1:
            raise ValueError("Expected exactly one top-level app")
        info = plistlib.loads(archive.read(roots[0]))
        if (info.get("CFBundleIdentifier"), info.get("CFBundleShortVersionString"),
                str(info.get("CFBundleVersion"))) != ("islam.senegal", version, build):
            raise ValueError("IPA bundle, version or build does not match the release")
        root = roots[0].removesuffix("Info.plist")
        for name in ("embedded.mobileprovision", "_CodeSignature/CodeResources"):
            if root + name not in names:
                raise ValueError("IPA is missing signing or provisioning files")
except (OSError, KeyError, ValueError, plistlib.InvalidFileException, zipfile.BadZipFile):
    print("::error::Invalid IPA: expected islam.senegal, release version/build and signing files")
    sys.exit(1)
PY

ipa=$1 release="$2 ($3)" team=FD4Q5PUHPM
if ! command -v codesign > /dev/null; then
    echo "$ipa: $release, signing files present; signature NOT checked (codesign needs macOS)"
    exit 0
fi
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
unzip -q "$ipa" -d "$work"
codesign --verify --deep --strict \
    -R "=anchor apple generic and certificate leaf[subject.OU] = \"$team\"" "$work"/Payload/*.app || {
    echo "::error::$ipa has no valid signature of Apple team $team"
    exit 1
}
echo "$ipa: $release, signature of Apple team $team verified"
