#!/usr/bin/env bash
# Checks that Android, iOS and the release-please manifest carry the same app version, and prints
# "<version> <build number>". release-please bumps every annotated line (x-release-please-version);
# this catches a line that lost its annotation, for example after regenerating the Xcode project.
set -euo pipefail
cd "$(dirname "$0")/.."

read -r version build < <(./gradlew -q :composeApp:printVersion)
manifest=$(jq -r '."apps/mobile"' ../../.release-please-manifest.json)

failed=0
expect() { # description, actual count, expected count
    if [[ $2 -ne $3 ]]; then
        echo "::error::$1: found $2, expected $3 (version $version)"
        failed=1
    fi
}

[[ $version == "$manifest" ]] || { echo "::error::Gradle has $version, the manifest $manifest"; failed=1; }
expect 'iosApp/project.yml MARKETING_VERSION' \
    "$(grep -c "MARKETING_VERSION: \"$version\" # x-release-please-version" iosApp/project.yml)" 1
expect 'project.pbxproj MARKETING_VERSION (Debug and Release)' \
    "$(grep -c "MARKETING_VERSION = $version; /\* x-release-please-version \*/" iosApp/iosApp.xcodeproj/project.pbxproj)" 2

[[ $failed -eq 0 ]] && echo "$version $build"
exit $failed
