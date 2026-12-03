import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    kotlin("jvm")
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val desktopVersion =
    Properties()
        .apply {
            file("src/main/resources/desktop.properties").inputStream().use { load(it) }
        }.getProperty("version")

val operatingSystem = System.getProperty("os.name").lowercase()
val arm64 = System.getProperty("os.arch") in listOf("arm64", "aarch64")
val javafxPlatform =
    when {
        operatingSystem.startsWith("mac") -> if (arm64) "mac-aarch64" else "mac"
        operatingSystem.startsWith("windows") -> "win"
        else -> if (arm64) "linux-aarch64" else "linux"
    }

dependencies {
    implementation(projects.shared)
    implementation(compose.desktop.currentOs)
    implementation(compose.components.resources)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor)
    implementation(libs.ktor.client.core)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.sqldelight.sqlite)
    testImplementation(kotlin("test"))

    // The classified jars contain both the JavaFX classes and the corresponding native libraries.
    listOf("base", "graphics", "media", "swing").forEach { module ->
        implementation("org.openjfx:javafx-$module:21.0.10:$javafxPlatform") {
            isTransitive = false
        }
    }
}

compose.resources {
    packageOfResClass = "com.islamsenegal.desktop.resources"
}

compose.desktop {
    application {
        mainClass = "com.islamsenegal.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Islam Senegal"
            packageVersion = desktopVersion
            vendor = "Islam Senegal"
            includeAllModules = true

            macOS {
                bundleID = "com.islamsenegal.desktop"
            }
            linux {
                packageName = "islam-senegal"
                shortcut = true
            }
            windows {
                menu = true
                menuGroup = "Islam Senegal"
                upgradeUuid = "ecec1538-18cb-4fd9-824f-3b015676a449"
            }
        }
    }
}

tasks.withType<AbstractJPackageTask>().configureEach {
    if (targetFormat == TargetFormat.Deb) {
        // xdg-desktop-menu uses both applications and desktop-directories on a minimal Ubuntu install.
        // JavaFX loads GTK and FFmpeg at runtime.
        freeArgs.addAll("--linux-package-deps", "desktop-file-utils,gnome-menus,libgtk-3-0t64,libavcodec60,libavformat60")
    }
}
