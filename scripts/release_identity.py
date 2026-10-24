"""Shared release-tag, manifest and build-number policy for both mobile stores."""

import json
import re


class DeliveryError(Exception):
    """An actionable release-policy failure suitable for CI logs."""


def release_identity(tag, source):
    match = re.fullmatch(r"mobile-v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)", tag)
    if not match:
        raise DeliveryError("Expected an existing mobile-vX.Y.Z release tag.")
    major, minor, patch = map(int, match.groups())
    if minor >= 100 or patch >= 100:
        raise DeliveryError(
            "Minor and patch must be below 100 to keep build numbers unique."
        )
    build = major * 10000 + minor * 100 + patch
    if not 1 <= build <= 2100000000:
        raise DeliveryError("Derived version code must be between 1 and 2100000000.")
    version = tag.removeprefix("mobile-v")
    gradle = (source / "apps/mobile/composeApp/build.gradle.kts").read_text()
    versions = re.findall(
        r'^val appVersion = "([^"]+)" // x-release-please-version$',
        gradle,
        re.MULTILINE,
    )
    manifest = json.loads((source / ".release-please-manifest.json").read_text())
    if versions != [version] or manifest.get("apps/mobile") != version:
        raise DeliveryError(
            "Tag, tagged appVersion and release manifest must have the same version."
        )
    return version, build
