import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// The version lives in composeApp (shared with iOS and bumped there by release-please).
evaluationDependsOn(":composeApp")
val appVersion = project(":composeApp").extra["appVersion"] as String
val appBuildNumber = project(":composeApp").extra["appBuildNumber"] as Int

android {
    namespace = "com.islamsenegal.app"
    compileSdk {
        val (major, minor) =
            libs.versions.android.compileSdk
                .get()
                .split(".")
                .map(String::toInt)
        version = release(major) { minorApiLevel = minor }
    }

    defaultConfig {
        applicationId = "com.islam.senegal"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = appBuildNumber
        versionName = appVersion
        testInstrumentationRunner = "com.islamsenegal.screenshots.StoreScreenshots"
        buildConfigField("String", "API_BASE_URL", "\"\"")
        manifestPlaceholders["usesCleartextTraffic"] = "false"
    }

    // Keystore is not committed; skip release signing when it's absent (fresh clones, CI).
    val keystorePropsFile = rootProject.file("keystore/keystore.properties")

    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                val keystoreProps = Properties()
                keystoreProps.load(keystorePropsFile.inputStream())
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        // Fixture API for screenshots: ./gradlew :androidApp:installDebug -PapiBaseUrl=http://127.0.0.1:18764/api/
        debug {
            buildConfigField("String", "API_BASE_URL", "\"${providers.gradleProperty("apiBaseUrl").getOrElse("")}\"")
            manifestPlaceholders["usesCleartextTraffic"] = "true"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    // composeApp and shared are libraries now: lint them through the app.
    lint {
        checkDependencies = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(projects.composeApp)

    implementation(libs.install.referrer)
    implementation(libs.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)

    implementation(libs.koin.core)
    implementation(libs.kermit)
    implementation(libs.compose.resources)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // The screenshot runner (androidTest) drives the app's own singletons.
    androidTestImplementation(libs.coil.compose)
    androidTestImplementation(libs.coil.network.ktor)
    androidTestImplementation(libs.sqldelight.runtime)
    androidTestImplementation(libs.kotlinx.serialization.json)
}
