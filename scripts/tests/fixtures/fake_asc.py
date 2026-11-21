"""A fake asc executable: persistent store state, JSON receipts and CLI exit codes."""

import json
import os
import sys
from pathlib import Path

path = Path(os.environ["FAKE_ASC_STATE"])
state = json.loads(path.read_text())
args = sys.argv[1:]
state.setdefault("calls", []).append(args)


def save():
    path.write_text(json.dumps(state))


def finish(payload=None, code=0):
    save()
    if payload is not None:
        print(json.dumps(payload))
    if code:
        print("private-key=SECRET signed-url=SECRET", file=sys.stderr)
    sys.exit(code)


def matches(*parts):
    return args[: len(parts)] == list(parts)


def option(flag):
    return args[args.index(flag) + 1]


def resource():
    return {
        "type": "builds",
        "id": "build-1",
        "attributes": {
            "version": state.get("build_number", "20103"),
            "processingState": state.get("processing", "VALID"),
            "expired": state.get("expired", False),
        },
        "relationships": {
            "preReleaseVersion": {
                "data": {"id": "version-1", "type": "preReleaseVersions"}
            }
        },
    }


assert args[-2:] == ["--output", "json"]
assert "--submit" not in args and "appstore" not in args and "--latest" not in args
if "--timeout" in args and option("--timeout") == "1s":
    assert os.environ.get("ASC_READ_ONLY") == "1"
if matches("builds", "upload") or matches("publish", "testflight"):
    assert os.environ.get("ASC_READ_ONLY") != "1", "store write during read-only status"
failure = state.get("failure", {})
is_failure = args[: len(failure.get("command", []))] == failure.get("command")
if is_failure and not failure.get("after_write"):
    code = failure["code"]
    if failure.get("once"):
        state.pop("failure")
    finish(code=code)

if matches("apps", "list"):
    assert option("--bundle-id") == "islam.senegal" and "--paginate" in args
    finish({"data": [{"id": "app-1", "attributes": {"bundleId": "islam.senegal"}}]})
if matches("testflight", "groups", "list"):
    if "--build-id" in args:
        assert option("--build-id") == "build-1" and "--internal" in args
        finish(
            {
                "complete": state.get("complete", True),
                "groups": [{"id": "team"}]
                if state.get("member") or state.get("all_builds")
                else [],
            }
        )
    assert option("--app") == "app-1" and "--paginate" in args
    finish(
        {
            "data": []
            if state.get("missing_group")
            else [
                {
                    "id": "team",
                    "attributes": {"isInternalGroup": not state.get("external", False)},
                }
            ]
        }
    )
if matches("builds", "next-build-number"):
    assert (
        "--version" not in args
        and option("--platform") == "IOS"
        and option("--processing-state") == "all"
    )
    finish({"latestObservedBuildNumber": state.get("latest")})
if matches("builds", "list"):
    assert option("--build-number") == "20103" and option("--platform") == "IOS"
    assert (
        option("--include") == "preReleaseVersion"
        and "--paginate" in args
        and option("--processing-state") == "all"
    )
    finish(
        {
            "data": [resource()] * state.get("count", 1) if state.get("build") else [],
            "included": [
                {
                    "id": "version-1",
                    "type": "preReleaseVersions",
                    "attributes": {"version": state.get("version", "2.1.3")},
                }
            ],
        }
    )
if matches("builds", "uploads", "list"):
    if "--state" in args:
        assert (
            option("--state") == "FAILED"
            and "--paginate" in args
            and option("--platform") == "IOS"
        )
        finish(
            {
                "data": [{"attributes": {"cfBundleVersion": state["failed_history"]}}]
                if state.get("failed_history")
                else []
            }
        )
    assert (
        option("--cf-bundle-version") == "20103"
        and option("--platform") == "IOS"
        and "--paginate" in args
    )
    finish(
        {
            "data": [
                {
                    "id": "upload-1",
                    "attributes": {
                        "cfBundleVersion": "20103",
                        "cfBundleShortVersionString": state.get(
                            "upload_version", "2.1.3"
                        ),
                        "state": {"state": state.get("upload_state", "COMPLETE")},
                    },
                }
            ]
            if state.get("upload")
            else []
        }
    )
if matches("builds", "upload"):
    assert option("--app") == "app-1" and Path(option("--ipa")).is_file()
    reserved = state.get("upload_state") == "AWAITING_UPLOAD"
    assert not state.get("build") and (reserved or not state.get("upload")), "duplicate upload"
    state["upload"] = True
    state["upload_state"] = "COMPLETE"
    state["upload_count"] = state.get("upload_count", 0) + 1
    payload = {"uploadId": "upload-1", "uploaded": True}
elif matches("builds", "wait"):
    assert (
        option("--app") == "app-1"
        and option("--version") == "2.1.3"
        and option("--build-number") == "20103"
        and option("--platform") == "IOS"
    )
    assert (
        "--report-pending" in args
        and "--fail-on-invalid" in args
        and option("--timeout") in ("1s", "10m")
    )
    if state.get("wait_error"):
        state["processing"] = "INVALID"
        state["build"] = True
        finish(code=1)
    if state.get("pending"):
        finish({"status": "pending", "phase": state.get("phase", "processing")}, 7)
    state["build"] = True
    finish({"data": resource(), "version": "2.1.3", "buildId": "build-1"})
elif matches("builds", "pre-release-version", "view"):
    assert option("--build-id") == "build-1"
    finish(
        {
            "data": {
                "attributes": {
                    "version": state.get("processed_version", "2.1.3"),
                    "platform": state.get("platform", "IOS"),
                }
            }
        }
    )
elif matches("builds", "build-beta-detail", "view"):
    assert option("--build-id") == "build-1"
    finish(
        {
            "data": {
                "attributes": {
                    "internalBuildState": state.get(
                        "internal", "READY_FOR_BETA_TESTING"
                    )
                }
            }
        }
    )
elif matches("publish", "testflight"):
    assert (
        option("--app") == "app-1"
        and option("--build-id") == "build-1"
        and option("--group") == "team"
    )
    assert (
        "--build-number" not in args
        and "--ipa" not in args
        and "--wait" in args
        and option("--timeout") == "2m"
    )
    assert not state.get("member") and not state.get("all_builds"), (
        "duplicate assignment"
    )
    state["assign_count"] = state.get("assign_count", 0) + 1
    state["member"] = not state.get("delayed_membership", False)
    payload = {"buildId": "build-1", "uploaded": False}
else:
    raise AssertionError(f"Unexpected asc command: {args}")
if is_failure and failure.get("after_write"):
    code = failure["code"]
    if failure.get("once"):
        state.pop("failure")
    finish(code=code)
finish(payload)
