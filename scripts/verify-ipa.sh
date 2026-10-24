#!/usr/bin/env bash
# Verify release IPA identity and signing files on Linux/macOS. The macOS release job also
# performs cryptographic signature verification with codesign before attaching the IPA.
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
print(f"{ipa}: signed, {version} ({build})")
PY
