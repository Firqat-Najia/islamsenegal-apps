SHELL := /bin/bash
.DEFAULT_GOAL := help
SDK ?= $(or $(ANDROID_HOME),$(ANDROID_SDK_ROOT))
ADB ?= $(SDK)/platform-tools/adb
EMULATOR ?= $(SDK)/emulator/emulator
PY_IMAGE := islamsenegal-mobile-python
# The script checks run in Docker so the Play client their tests import needs no local install; CI passes PY=python.
PY ?= docker run --rm --user "$$(id -u):$$(id -g)" -e HOME=/tmp -e PYTHONDONTWRITEBYTECODE=1 -v "$(CURDIR)":/app -w /app $(PY_IMAGE) python
FIXTURE_PORT ?= 18764

setup: ## Check JDK/SDK; supply Firebase placeholder only if absent
	@java -version 2>&1 | sed -n '1p' | grep -Eq '"(1[7-9]|2[0-5])[."]' || { echo 'Use JDK 17–25 (JAVA_HOME and PATH; Gradle 9 runtime range).'; exit 1; }
	@test -d "$(SDK)/platforms" || { echo 'Set ANDROID_HOME to an Android SDK (AGP downloads the missing platform).'; exit 1; }
	@test -f androidApp/google-services.json || cp ci/google-services.json androidApp/google-services.json

test: ## Run JVM unit tests
	./gradlew :shared:testAndroidHostTest :composeApp:testAndroidHostTest

android-release: setup ## Build the unsigned release App Bundle (R8 and resource shrinking, as a release)
	./gradlew :androidApp:bundleRelease

lint: ## Check versions, Kotlin style and Android lint
	scripts/check-version.sh
	./gradlew ktlintCheck :androidApp:lintDebug

fix: ## Apply Kotlin style fixes
	./gradlew ktlintFormat

ci: setup lint test desktop-test $(if $(filter file,$(origin PY)),python-image) ## Run Linux CI checks
	./gradlew :androidApp:compileDebugKotlin :composeApp:compileKotlinIosArm64
	./scripts/tests/test_slack_release.sh
	$(PY) scripts/check_strings.py
	./scripts/check-desktop-patterns.sh
	./scripts/tests/test_verify_aab.sh
	$(PY) -m unittest discover -s scripts/tests -v

python-image: ## Build the Docker image that runs the script checks
	docker build -q -t $(PY_IMAGE) -f scripts/Dockerfile scripts >/dev/null

emulator: ## Boot and wait for an AVD (AVD=name; omit to list)
	@test -n "$(AVD)" || { "$(EMULATOR)" -list-avds; exit 1; }
	@"$(EMULATOR)" -list-avds | grep -Fx -- "$(AVD)" >/dev/null || { echo 'Unknown AVD: $(AVD)'; exit 1; }
	nohup "$(EMULATOR)" -avd "$(AVD)" >/dev/null 2>&1 &
	"$(ADB)" wait-for-device shell 'while [ "$$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'

install: ## Build and install debug (ANDROID_SERIAL selects the device; API=<base URL> for the fixture API)
	./gradlew :androidApp:installDebug $(if $(API),-PapiBaseUrl=$(API))

run: install ## Install and launch on ANDROID_SERIAL
	"$(ADB)" shell am start -W -n com.islam.senegal/com.islamsenegal.MainActivity

desktop-test: ## Run desktop JVM unit tests
	./gradlew :desktopApp:test :shared:desktopTest

desktop-run-headless: ## Run the desktop app on a hidden display with sandboxed data (Linux; then scripts/desktop-drive.sh)
	./scripts/desktop-drive.sh start $(SIZE)

desktop-stop: ## Stop the headless desktop app
	./scripts/desktop-drive.sh stop

desktop-package: export DESKTOP_PACKAGE_PLATFORM = $(PLATFORM)
desktop-package: ## Build a desktop installer (PLATFORM=linux|macos|windows)
	@set -e; \
	case "$$DESKTOP_PACKAGE_PLATFORM" in \
		linux) task=packageDeb ;; \
		macos) task=packageDmg ;; \
		windows) task=packageMsi ;; \
		*) printf '%s\n' 'Set PLATFORM to linux, macos, or windows.' >&2; exit 2 ;; \
	esac; \
	host=$$(uname -s); \
	case "$$host" in \
		Linux) host=linux ;; \
		Darwin) host=macos ;; \
		MINGW*|MSYS*|CYGWIN*) host=windows ;; \
	esac; \
	if [[ "$$host" != "$$DESKTOP_PACKAGE_PLATFORM" ]]; then \
		printf 'PLATFORM=%s requires a matching build host (detected %s).\n' "$$DESKTOP_PACKAGE_PLATFORM" "$$host" >&2; \
		exit 2; \
	fi; \
	./gradlew ":desktopApp:$$task"

fixture-api: ## Serve fixture data to the emulator (FIXTURE_EMPTY=1 for empty states)
	"$(ADB)" reverse tcp:$(FIXTURE_PORT) tcp:$(FIXTURE_PORT)
	FIXTURE_PORT=$(FIXTURE_PORT) python3 tools/fixture-api/server.py

fixture-refresh: ## Refresh frozen production catalogue and JPEG covers (GET only; curl, jq, ffmpeg)
	tools/fixture-api/refresh-snapshot.sh

screenshot: ## Save a scaled-down emulator screenshot (OUT=path.png, WIDTH=432)
	@test -n "$(OUT)" || { echo 'Set OUT=path.png'; exit 1; }
	ADB="$(ADB)" scripts/screenshot.sh "$(OUT)" $(WIDTH)

store-screenshots-build: setup ## Build the fixture debug app and scenario APK
	./gradlew :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest -PapiBaseUrl=http://127.0.0.1:18764/api/

store-screenshots: ## Install and capture 20 committed store JPEGs (ANDROID_SERIAL=emulator-N)
	@test -n "$(ANDROID_SERIAL)"
	@[[ "$(ANDROID_SERIAL)" == emulator-* ]] || { echo 'Use a dedicated emulator'; exit 1; }
	"$(ADB)" -s "$(ANDROID_SERIAL)" install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
	"$(ADB)" -s "$(ANDROID_SERIAL)" install -r androidApp/build/outputs/apk/androidTest/debug/androidApp-debug-androidTest.apk
	ADB="$(ADB)" scripts/capture-play-screenshots.sh

ios-test: ## Run iOS tests and build the simulator app (Apple Silicon macOS)
	@test "$$(uname -s)-$$(uname -m)" = Darwin-arm64 || { echo 'Requires Apple Silicon macOS and Xcode.'; exit 1; }
	./gradlew :shared:iosSimulatorArm64Test
	@set -e; \
	if [ ! -f iosApp/iosApp/GoogleService-Info.plist ]; then \
		trap 'rm -f iosApp/iosApp/GoogleService-Info.plist' EXIT; \
		cp ci/GoogleService-Info.plist.example iosApp/iosApp/GoogleService-Info.plist; \
	fi; \
	xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
		-destination 'generic/platform=iOS Simulator' ARCHS=arm64 ONLY_ACTIVE_ARCH=YES CODE_SIGNING_ALLOWED=NO build

ios-release: ## Build the unsigned Release app for devices, as an archive would (Apple Silicon macOS)
	@test "$$(uname -s)-$$(uname -m)" = Darwin-arm64 || { echo 'Requires Apple Silicon macOS and Xcode.'; exit 1; }
	@set -e; \
	if [ ! -f iosApp/iosApp/GoogleService-Info.plist ]; then \
		trap 'rm -f iosApp/iosApp/GoogleService-Info.plist' EXIT; \
		cp ci/GoogleService-Info.plist.example iosApp/iosApp/GoogleService-Info.plist; \
	fi; \
	xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release \
		-destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO build

help:
	@awk 'BEGIN {FS=":.*## "} /^[a-zA-Z0-9_-]+:.*## / {printf "  %-15s %s\n", $$1, $$2}' Makefile

.NOTPARALLEL: ci
.PHONY: setup test lint fix ci python-image emulator install run desktop-test desktop-run-headless desktop-stop desktop-package fixture-api fixture-refresh screenshot store-screenshots-build store-screenshots ios-test help
