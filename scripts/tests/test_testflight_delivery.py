"""Run the real entry point, verifier and command adapter against one fake asc on PATH."""

import json
import os
import plistlib
import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parents[1]


class DeliveryTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.source = self.root / "source"
        self.source.mkdir()
        (self.source / ".release-please-manifest.json").write_text(
            json.dumps({".": "2.1.3"})
        )
        for name, content in {
            "composeApp/build.gradle.kts": 'val appVersion = "2.1.3" // x-release-please-version',
            "iosApp/project.yml": 'MARKETING_VERSION: "2.1.3" # x-release-please-version',
            "iosApp/iosApp.xcodeproj/project.pbxproj": "MARKETING_VERSION = 2.1.3;",
        }.items():
            target = self.source / name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(content)
        self.ipa = self.root / "release.ipa"
        self.write_ipa()
        self.state_file = self.root / "state.json"
        self.summary = self.root / "summary.md"
        fake = self.root / "asc"
        fixture = Path(__file__).with_name("fixtures") / "fake_asc.py"
        fake.write_text(f"#!{sys.executable}\n" + fixture.read_text())
        fake.chmod(0o700)
        self.env = {
            **os.environ,
            "PATH": f"{self.root}{os.pathsep}{os.environ['PATH']}",
            "FAKE_ASC_STATE": str(self.state_file),
            "GITHUB_STEP_SUMMARY": str(self.summary),
        }
        self.state_file.write_text("{}")

    def write_ipa(self, missing=None, **changes):
        info = {
            "CFBundleIdentifier": "islam.senegal",
            "CFBundleVersion": "20103",
            "CFBundleShortVersionString": "2.1.3",
        }
        info.update(changes)
        with zipfile.ZipFile(self.ipa, "w") as archive:
            archive.writestr("Payload/App.app/Info.plist", plistlib.dumps(info))
            for name in ("embedded.mobileprovision", "_CodeSignature/CodeResources"):
                if name != missing:
                    archive.writestr("Payload/App.app/" + name, b"fixture")

    def configure(self, **state):
        self.state_file.write_text(json.dumps(state))

    def state(self):
        return json.loads(self.state_file.read_text())

    def run_delivery(self, *extra, expected=0):
        result = subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "testflight_delivery.py"),
                "--tag",
                "mobile-v2.1.3",
                "--source",
                str(self.source),
                "--ipa",
                str(self.ipa),
                "--group",
                "team",
                *extra,
            ],
            check=False,
            capture_output=True,
            text=True,
            env=self.env,
            timeout=15,
        )
        self.assertEqual(result.returncode, expected, result.stdout + result.stderr)
        self.assertNotIn("SECRET", result.stdout + result.stderr)
        if self.summary.exists():
            self.assertNotIn("SECRET", self.summary.read_text())
        self.assertFalse(
            any(
                "--submit" in c or "appstore" in c
                for c in self.state().get("calls", [])
            )
        )
        return result.stdout

    def test_new_upload_and_same_tag_retry_use_exact_build_id(self):
        self.assertIn("uploaded", self.run_delivery())
        self.assertIn("available:", self.run_delivery())
        self.assertEqual(self.state()["upload_count"], 1)
        self.assertEqual(self.state()["assign_count"], 1)

    def test_existing_build_assigns_without_upload(self):
        self.configure(build=True, latest="20103")
        self.assertIn("available:", self.run_delivery())
        self.assertNotIn("upload_count", self.state())
        self.assertEqual(self.state()["assign_count"], 1)

    def test_existing_upload_waits_without_upload(self):
        self.configure(upload=True, latest="20103")
        output = self.run_delivery()
        self.assertIn("available:", output)
        self.assertIn("uploads [('upload-1', 'COMPLETE', None)]", output)
        self.assertNotIn("upload_count", self.state())

    def test_export_reservation_alone_uploads_once(self):
        self.configure(upload=True, upload_state="AWAITING_UPLOAD", latest="20103")
        self.assertIn("not uploaded", self.run_delivery("--status"))
        self.assertNotIn("upload_count", self.state())
        self.assertIn("uploaded", self.run_delivery())
        self.assertIn("available:", self.run_delivery())
        self.assertEqual(self.state()["upload_count"], 1)

    def test_already_assigned_and_all_build_access_skip_group_write(self):
        for membership in ("member", "all_builds"):
            with self.subTest(membership=membership):
                self.configure(build=True, latest="20103", **{membership: True})
                self.assertIn("available:", self.run_delivery())
                self.assertNotIn("assign_count", self.state())

    def test_lost_upload_response_retry_never_uploads_twice(self):
        self.configure(
            failure={
                "command": ["builds", "upload"],
                "code": 60,
                "after_write": True,
                "once": True,
            }
        )
        self.assertIn("Store operation failed", self.run_delivery(expected=1))
        self.assertIn("available:", self.run_delivery())
        self.assertEqual(self.state()["upload_count"], 1)

    def test_lost_assignment_response_retry_reads_membership(self):
        self.configure(
            build=True,
            failure={
                "command": ["publish", "testflight"],
                "code": 60,
                "after_write": True,
                "once": True,
            },
        )
        self.run_delivery(expected=1)
        self.assertIn("available:", self.run_delivery())
        self.assertEqual(self.state()["assign_count"], 1)

    def test_assignment_permission_failure_then_retry(self):
        self.configure(
            build=True,
            failure={"command": ["publish", "testflight"], "code": 3, "once": True},
        )
        self.assertIn("permission denied", self.run_delivery(expected=1))
        self.assertIn("available:", self.run_delivery())
        self.assertNotIn("upload_count", self.state())

    def test_processing_and_discovery_timeouts_fail_delivery(self):
        for phase in ("discovery", "processing"):
            self.configure(upload=True, pending=True, phase=phase)
            output = self.run_delivery(expected=1)
            self.assertIn(f"{phase} pending", output)
            self.assertNotIn("(20103): available:", output)
            self.assertNotIn("upload_count", self.state())
            self.assertNotIn("assign_count", self.state())

    def test_rejected_existing_upload_build_and_late_rejection(self):
        for state in (
            {"upload": True, "upload_state": "FAILED"},
            {"build": True, "processing": "INVALID"},
            {"upload": True, "wait_error": True},
        ):
            self.configure(**state)
            self.assertIn("rejected", self.run_delivery(expected=1))
            self.assertNotIn("upload_count", self.state())
            self.assertNotIn("assign_count", self.state())

    def test_auth_permission_not_found_and_conflict_exit_codes(self):
        for code, text in (
            (3, "Authentication or permission"),
            (4, "not found"),
            (5, "conflict"),
            (60, "Raw output suppressed"),
        ):
            self.configure(failure={"command": ["apps", "list"], "code": code})
            self.assertIn(text, self.run_delivery(expected=1))

    def test_higher_global_history_blocks_even_existing_release(self):
        for state in ({}, {"build": True}, {"upload": True}):
            self.configure(latest="20104", **state)
            output = self.run_delivery(expected=1)
            self.assertIn("20103 is older", output)
            self.assertIn("20104", output)
            self.assertEqual(len(self.state()["calls"]), 4)

    def test_higher_failed_upload_reservation_is_also_guarded(self):
        self.configure(latest="20102", failed_history="20104")
        output = self.run_delivery(expected=1)
        self.assertIn("20103 is older", output)
        self.assertIn("20104", output)
        self.assertNotIn("upload_count", self.state())

    def test_same_number_wrong_version_ambiguous_and_equivalent_number(self):
        for state in (
            {"build": True, "version": "2.1.2"},
            {"upload": True, "upload_version": "2.1.2"},
            {"build": True, "count": 2},
            {"latest": "20103.0"},
        ):
            self.configure(**state)
            self.assertIn("identity", self.run_delivery(expected=1))
            self.assertNotIn("assign_count", self.state())

    def test_processed_identity_and_platform_revalidated(self):
        for state in (
            {"processed_version": "2.1.2"},
            {"platform": "MAC_OS"},
            {"build_number": "20102"},
        ):
            self.configure(build=True, **state)
            self.run_delivery(expected=1)
            self.assertNotIn("assign_count", self.state())

    def test_missing_and_external_group_block_all_store_writes(self):
        for field in ("missing_group", "external"):
            self.configure(**{field: True})
            self.assertIn(
                "missing, inaccessible or external", self.run_delivery(expected=1)
            )
            self.assertEqual(len(self.state()["calls"]), 2)

    def test_expired_unknown_compliance_and_membership_not_available(self):
        for state in (
            {"expired": True},
            {"expired": None},
            {"internal": "MISSING_EXPORT_COMPLIANCE"},
            {"internal": "PROCESSING_EXCEPTION"},
            {"complete": False},
        ):
            self.configure(build=True, **state)
            self.run_delivery(expected=1)
            self.assertNotIn("assign_count", self.state())
        for state in (
            {"internal": "UNKNOWN", "member": True},
            {"delayed_membership": True},
        ):
            self.configure(build=True, **state)
            self.assertIn("processed/unavailable", self.run_delivery(expected=1))
            self.assertIn("processed/unavailable", self.run_delivery("--status"))

    def test_status_never_uploads_or_assigns(self):
        for state in (
            {},
            {"upload": True, "pending": True},
            {"build": True},
            {"build": True, "member": True},
        ):
            self.configure(**state)
            self.run_delivery("--status")
            self.assertNotIn("upload_count", self.state())
            self.assertNotIn("assign_count", self.state())
            for call in self.state().get("calls", []):
                if call[:2] == ["builds", "wait"]:
                    self.assertEqual(call[call.index("--timeout") + 1], "1s")

    def test_ipa_identity_and_signing_verification_before_store_access(self):
        for changes in (
            {"CFBundleIdentifier": "wrong.app"},
            {"CFBundleVersion": "20102"},
            {"CFBundleShortVersionString": "2.1.2"},
            {"missing": "embedded.mobileprovision"},
            {"missing": "_CodeSignature/CodeResources"},
        ):
            self.configure()
            self.write_ipa(**changes)
            self.assertIn("IPA bundle/version/build", self.run_delivery(expected=1))
            self.assertEqual(self.state().get("calls", []), [])

    def test_ipa_signature_is_verified_or_reported_as_unchecked(self):
        verify = ["bash", str(SCRIPTS / "verify-ipa.sh"), str(self.ipa), "2.1.3", "20103"]
        if not shutil.which("codesign"):
            result = subprocess.run(verify, capture_output=True, text=True, env=self.env)
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn("signature NOT checked", result.stdout)
            self.assertIn("signature NOT checked", self.run_delivery("--status"))
        for name in ("codesign", "unzip"):
            (self.root / name).write_text(f'#!/bin/sh\n[ {name} = unzip ] || echo "$@" && exit $FAKE_{name}\n')
            (self.root / name).chmod(0o700)
        for code in (0, 1):
            env = {**self.env, "FAKE_codesign": str(code), "FAKE_unzip": "0"}
            result = subprocess.run(verify, capture_output=True, text=True, env=env)
            self.assertEqual(result.returncode, code, result.stderr)
            self.assertIn('certificate leaf[subject.OU] = "FD4Q5PUHPM"', result.stdout)
            self.assertEqual("signature of Apple team FD4Q5PUHPM verified" in result.stdout, code == 0)

    def test_invalid_tag_version_and_collision_guard_before_store_access(self):
        for tag in (
            "main",
            "web-v2.1.3",
            "mobile-v2.1.2",
            "mobile-v2.1.100",
            "mobile-v2.01.3",
        ):
            self.configure()
            self.run_delivery("--tag", tag, expected=1)
            self.assertEqual(self.state().get("calls", []), [])


if __name__ == "__main__":
    unittest.main()
