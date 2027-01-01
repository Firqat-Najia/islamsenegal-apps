plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

// One version for Android and iOS, bumped by release-please (the annotation below); iOS carries the
// same version in iosApp/project.yml and the Xcode project. The build number on both platforms is
// major*10000 + minor*100 + patch (2.1.1 is 20101), so minor and patch stay below 100.
val appVersion = "2.16.0" // x-release-please-version
val appBuildNumber =
    appVersion.split(".").map(String::toInt).let { (major, minor, patch) ->
        require(major >= 0 && minor in 0..99 && patch in 0..99) {
            "Mobile minor and patch versions must be below 100 to keep build numbers unique"
        }
        major * 10_000 + minor * 100 + patch
    }

// androidApp reads both for versionName and versionCode.
extra["appVersion"] = appVersion
extra["appBuildNumber"] = appBuildNumber

// `./gradlew -q :composeApp:printVersion` prints "<version> <build number>" for CI.
tasks.register("printVersion") {
    val line = "$appVersion $appBuildNumber"
    doLast { println(line) }
}

composeCompiler {
    stabilityConfigurationFiles.add(project.layout.projectDirectory.file("stability-config.txt"))
}

kotlin {
    android {
        namespace = "com.islamsenegal.composeapp"
        compileSdk {
            val (major, minor) =
                libs.versions.android.compileSdk
                    .get()
                    .split(".")
                    .map(String::toInt)
            version = release(major) { minorApiLevel = minor }
        }
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
        androidResources { enable = true }
        withHostTest {}
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            export(projects.shared)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.shared)

            // Compose
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(compose.materialIconsExtended)

            // Navigation
            implementation(libs.navigation.compose)

            // Lifecycle / ViewModel
            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.runtime)

            // Koin
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Coil
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)

            // Paging
            implementation(libs.paging.common)
            implementation(libs.paging.compose)

            // Ktor (for Coil network)
            implementation(libs.ktor.client.core)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            // Logging
            implementation(libs.kermit)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kotlinx.coroutines.android)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}
