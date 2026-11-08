SHELL := /bin/bash
.DEFAULT_GOAL := help
SDK ?= $(or $(ANDROID_HOME),$(ANDROID_SDK_ROOT))
ADB ?= $(SDK)/platform-tools/adb
EMULATOR ?= $(SDK)/emulator/emulator
PY ?= python3
COMPILE_SDK := $(shell sed -n 's/^android-compileSdk = "\(.*\)"/\1/p' gradle/libs.versions.toml)

setup: ## Check JDK/SDK; supply Firebase placeholder only if absent
	@java -version 2>&1 | sed -n '1p' | grep -Eq '"(1[7-9]|2[0-4])[."]' || { echo 'Use JDK 17–24 (JAVA_HOME and PATH; Gradle 8.14 runtime range).'; exit 1; }
	@test -f "$(SDK)/platforms/android-$(COMPILE_SDK)/android.jar" || { echo 'Set ANDROID_HOME to an SDK with Platform $(COMPILE_SDK).'; exit 1; }
	@test -f composeApp/google-services.json || cp ci/google-services.json composeApp/google-services.json

test: ## Run JVM unit tests
	./gradlew :shared:testDebugUnitTest

lint: ## Check versions, Kotlin style and Android lint
	scripts/check-version.sh
	./gradlew ktlintCheck :composeApp:lintDebug

fix: ## Apply Kotlin style fixes
	./gradlew ktlintFormat

ci: setup lint test ## Run Linux CI checks (Play Python dependencies required)
	./gradlew :composeApp:compileDebugKotlinAndroid :composeApp:compileKotlinIosArm64
	$(PY) scripts/check_strings.py
	$(PY) -m unittest discover -s scripts/tests -v

emulator: ## Boot and wait for an AVD (AVD=name; omit to list)
	@test -n "$(AVD)" || { "$(EMULATOR)" -list-avds; exit 1; }
	@"$(EMULATOR)" -list-avds | grep -Fx -- "$(AVD)" >/dev/null || { echo 'Unknown AVD: $(AVD)'; exit 1; }
	nohup "$(EMULATOR)" -avd "$(AVD)" >/dev/null 2>&1 &
	"$(ADB)" wait-for-device shell 'while [ "$$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'

install: ## Build and install debug (ANDROID_SERIAL selects the device)
	./gradlew :composeApp:installDebug

run: install ## Install and launch on ANDROID_SERIAL
	"$(ADB)" shell am start -W -n com.islam.senegal/com.islamsenegal.MainActivity

ios-test: ## Run iOS simulator tests (Apple Silicon macOS)
	@test "$$(uname -s)-$$(uname -m)" = Darwin-arm64 || { echo 'Requires Apple Silicon macOS and Xcode.'; exit 1; }
	./gradlew :shared:iosSimulatorArm64Test

help:
	@awk 'BEGIN {FS=":.*## "} /^[a-zA-Z0-9_-]+:.*## / {printf "  %-15s %s\n", $$1, $$2}' Makefile

.NOTPARALLEL: ci
.PHONY: setup test lint fix ci emulator install run ios-test help
