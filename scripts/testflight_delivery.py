"""TestFlight release policy; asc owns upload, history, waiting and distribution."""

import argparse
import json
import os
import re
import subprocess
from pathlib import Path

from release_identity import DeliveryError, release_identity


def asc(command, *, accept_wait=False, process_timeout=90, **options):
    args = ["asc", *command.split()]
    for name, value in options.items():
        args.append("--" + name.replace("_", "-"))
        if value is not True:
            args.append(str(value))
    try:
        result = subprocess.run(
            [*args, "--output", "json"],
            check=False,
            capture_output=True,
            text=True,
            timeout=process_timeout,
        )
    except subprocess.TimeoutExpired:
        raise DeliveryError(
            "Store command timed out; run status before retrying."
        ) from None
    # Exit codes are the pinned CLI's contract. Never replay raw output containing credentials.
    if result.returncode not in ((0, 1, 7) if accept_wait else (0,)):
        messages = {
            3: "Authentication or permission denied; check API key, app access and role.",
            4: "Store resource not found; check app, build and internal group setup.",
            5: "Store conflict; run status before retrying.",
        }
        raise DeliveryError(
            messages.get(
                result.returncode,
                "Store operation failed; inspect App Store Connect and retry. Raw output suppressed.",
            )
        )
    return result.returncode, json.loads(result.stdout) if result.stdout.strip() else {}


def read(command, **options):
    return asc(command, **options)[1]


def identity(tag, source):
    version, build = release_identity(tag, source)
    project = (source / "iosApp/project.yml").read_text()
    xcode = (source / "iosApp/iosApp.xcodeproj/project.pbxproj").read_text()
    if set(re.findall(r'MARKETING_VERSION:\s*["\x27]?([0-9.]+)', project)) != {
        version
    } or set(re.findall(r"MARKETING_VERSION = ([^;]+);", xcode)) != {version}:
        raise DeliveryError("Tag and tagged iOS versions do not match.")
    return version, str(build)


def number(value):
    if not re.fullmatch(r"\d+(?:\.\d+){0,2}", value):
        raise DeliveryError(
            "Unrecognized store build number; cannot safely compare history."
        )
    parts = [int(p) for p in value.split(".")]
    return tuple(parts + [0] * (3 - len(parts)))


def matching(app, version, build):
    builds = read(
        "builds list",
        app=app,
        platform="IOS",
        build_number=build,
        processing_state="all",
        include="preReleaseVersion",
        paginate=True,
    )
    uploads = read(
        "builds uploads list",
        app=app,
        platform="IOS",
        cf_bundle_version=build,
        paginate=True,
    )["data"]
    versions = {
        r["id"]: r["attributes"]["version"]
        for r in builds.get("included", [])
        if r["type"] == "preReleaseVersions"
    }
    if (
        len(builds["data"]) > 1
        or any(
            b["attributes"]["version"] != build
            or versions[b["relationships"]["preReleaseVersion"]["data"]["id"]]
            != version
            for b in builds["data"]
        )
        or any(
            u["attributes"]["cfBundleVersion"] != build
            or u["attributes"]["cfBundleShortVersionString"] != version
            for u in uploads
        )
    ):
        raise DeliveryError(
            "Store build number belongs to a different or ambiguous release identity."
        )
    if any(
        (u["attributes"].get("state") or {}).get("state") in ("FAILED", "INVALID")
        for u in uploads
    ) or any(
        b["attributes"].get("processingState") in ("FAILED", "INVALID")
        for b in builds["data"]
    ):
        raise DeliveryError(f"Build {build} rejected by Apple upload/processing.")
    return builds["data"], uploads


def availability(build_id, group):
    state = read("builds build-beta-detail view", build_id=build_id)["data"][
        "attributes"
    ].get("internalBuildState")
    groups = read("testflight groups list", build_id=build_id, internal=True)
    if groups.get("complete") is not True:
        raise DeliveryError("Internal group membership could not be fully verified.")
    if state in (
        "FAILED",
        "INVALID_BINARY",
        "REJECTED",
        "PROCESSING_EXCEPTION",
        "EXPIRED",
        "MISSING_EXPORT_COMPLIANCE",
        "IN_EXPORT_COMPLIANCE_REVIEW",
    ):
        raise DeliveryError(
            f"Build unavailable ({state}); resolve the blocker in App Store Connect."
        )
    return state in ("IN_BETA_TESTING", "READY_FOR_BETA_TESTING"), any(
        g["id"] == group for g in groups["groups"]
    )


def deliver(version, build, ipa, group, status=False):
    apps = read("apps list", bundle_id="islam.senegal", paginate=True)["data"]
    if len(apps) != 1 or apps[0]["attributes"]["bundleId"] != "islam.senegal":
        raise DeliveryError("Expected exactly one accessible islam.senegal app.")
    app = apps[0]["id"]
    groups = read("testflight groups list", app=app, paginate=True)["data"]
    if not any(
        g["id"] == group and g["attributes"].get("isInternalGroup") is True
        for g in groups
    ):
        raise DeliveryError(
            "Configured TestFlight group is missing, inaccessible or external."
        )
    latest = read(
        "builds next-build-number", app=app, platform="IOS", processing_state="all"
    )["latestObservedBuildNumber"]
    # next-build-number omits FAILED upload reservations; preserve our conservative guard.
    failed = read(
        "builds uploads list", app=app, platform="IOS", state="FAILED", paginate=True
    )["data"]
    for observed in [latest, *(u["attributes"]["cfBundleVersion"] for u in failed)]:
        if observed is not None and number(observed) > number(build):
            raise DeliveryError(
                f"Release build {build} is older than App Store Connect build {observed}."
            )
    builds, uploads = matching(app, version, build)
    # IDs and states only: shows why an upload was skipped or which record is pending.
    print(
        f"Store records for {version} ({build}): latest build {latest}; "
        f"builds {[(b['id'], b['attributes'].get('processingState')) for b in builds]}; "
        f"uploads {[(u['id'], (u['attributes'].get('state') or {}).get('state'), u['attributes'].get('createdDate')) for u in uploads]}",
        flush=True,
    )
    # Xcode's App Store Connect export reserves an upload (AWAITING_UPLOAD) without sending the
    # file, and next-build-number counts that reservation, so it must not suppress the upload.
    reserved = bool(uploads) and all(
        (u["attributes"].get("state") or {}).get("state") == "AWAITING_UPLOAD"
        for u in uploads
    )
    if not builds and (not uploads or reserved):
        if not reserved and latest is not None and number(latest) == number(build):
            raise DeliveryError(
                "Equivalent store build number has a different release identity."
            )
        if status:
            return "not uploaded: no matching build or upload record; delivery retry required"
        asc("builds upload", app=app, ipa=ipa, process_timeout=600)
        print(f"Build {build}: uploaded; availability is not yet confirmed.")
    code, result = asc(
        "builds wait",
        app=app,
        build_number=build,
        version=version,
        platform="IOS",
        timeout="1s" if status else "10m",
        process_timeout=660,
        accept_wait=True,
        report_pending=True,
        fail_on_invalid=True,
    )
    if code == 7:
        if result.get("status") != "pending" or result.get("phase") not in (
            "discovery",
            "processing",
        ):
            raise DeliveryError(
                "Unexpected pending response; no availability confirmed."
            )
        return f"processing/unavailable: {result['phase']} pending; run iOS status/retry for this tag"
    if code:
        matching(
            app, version, build
        )  # Surface a known rejection without parsing stderr.
        raise DeliveryError(
            "Processing wait failed; availability unconfirmed. Inspect App Store Connect and retry."
        )
    current = result["data"]
    prerelease = read("builds pre-release-version view", build_id=current["id"])[
        "data"
    ]["attributes"]
    if (
        current["attributes"]["version"] != build
        or result["version"] != version
        or prerelease["version"] != version
        or prerelease["platform"] != "IOS"
    ):
        raise DeliveryError(
            "Processed build identity does not match this release/platform."
        )
    if (
        current["attributes"].get("processingState") != "VALID"
        or current["attributes"].get("expired") is not False
    ):
        raise DeliveryError("Build rejected, expired or unverifiable; never available.")
    ready, member = availability(current["id"], group)
    if not member and not status:
        # Pass the verified ID, not publish's newest-by-number selector. No review flags.
        asc(
            "publish testflight",
            app=app,
            build_id=current["id"],
            group=group,
            wait=True,
            timeout="2m",
            process_timeout=150,
        )
        ready, member = availability(current["id"], group)
    if ready and member:
        return "available: processed build is assigned to the internal group; confirm installation on an iPhone"
    return "processed/unavailable: internal readiness or group assignment pending; run iOS status/retry"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--tag", required=True)
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--identity-only", action="store_true")
    parser.add_argument("--ipa", type=Path)
    parser.add_argument("--group")
    parser.add_argument("--status", action="store_true")
    args = parser.parse_args()
    try:
        version, build = identity(args.tag, args.source)
        if args.identity_only:
            print(version, build)
            return
        if not args.ipa or not args.group:
            raise DeliveryError(
                "Verified release IPA and internal group ID are required."
            )
        verifier = Path(__file__).with_name("verify-ipa.sh")
        verified = subprocess.run(
            ["bash", str(verifier), str(args.ipa), version, build],
            check=False,
            capture_output=True,
            text=True,
            timeout=60,
        )
        if verified.returncode:
            raise DeliveryError(
                "IPA bundle/version/build or signing files do not match the release."
            )
        print(verified.stdout.strip())
        if args.status:
            os.environ["ASC_READ_ONLY"] = "1"
        result = deliver(version, build, args.ipa, args.group, args.status)
        message = f"{args.tag} ({build}): {result}"
        if not args.status and not result.startswith("available:"):
            raise DeliveryError(f"{message}; delivery did not reach the internal group")
    except (
        DeliveryError,
        KeyError,
        AttributeError,
        TypeError,
        ValueError,
        OSError,
        subprocess.TimeoutExpired,
    ) as error:
        message = (
            str(error)
            if isinstance(error, DeliveryError)
            else "Invalid release/store response or local configuration; no availability confirmed."
        )
        message = f"Delivery failed: {message}"
        print(f"::error::{message}")
        code = 1
    else:
        print(message)
        code = 0
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as summary:
            summary.write(message + "\n")
    raise SystemExit(code)


if __name__ == "__main__":
    main()
