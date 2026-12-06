rootProject.name = "IslamSenegalKMP"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":shared")
include(":composeApp")
include(":androidApp")
include(":desktopApp")

// Build tools (AGP, SQLDelight, ktlint, Kotlin) pull in libraries with known CVEs that
// Dependabot cannot bump because they are transitive. None of them ship in the app.
// Drop an entry once the tool that brings it in requires a patched version itself.
val patchedVersions =
    mapOf(
        "io.netty:*" to "4.1.139.Final",
        "org.bouncycastle:*" to "1.86",
        "ch.qos.logback:*" to "1.5.38",
        "org.apache.commons:commons-compress" to "1.28.0",
        "org.bitbucket.b_c:jose4j" to "0.9.7",
        "org.jdom:jdom2" to "2.0.6.1",
        "com.google.protobuf:protobuf-java" to "3.25.9",
        "com.google.protobuf:protobuf-kotlin" to "3.25.9",
        "io.opentelemetry:opentelemetry-api" to "1.67.0",
        "io.opentelemetry:opentelemetry-context" to "1.67.0",
        "com.google.guava:guava" to "33.7.2",
        "org.apache.httpcomponents:httpclient" to "4.5.14",
    )

fun versionParts(version: String) = version.split(Regex("\\D+")).filter { it.isNotEmpty() }.map { it.toBigInteger() }

// Only raises versions within the same major line, so unrelated artifacts in the
// same group (e.g. netty-tcnative 2.x) are left alone.
fun needsPatch(
    current: String,
    patched: String,
): Boolean {
    val a = versionParts(current)
    val b = versionParts(patched)
    if (a.firstOrNull() != b.firstOrNull()) return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val diff = a.getOrElse(i) { java.math.BigInteger.ZERO }.compareTo(b.getOrElse(i) { java.math.BigInteger.ZERO })
        if (diff != 0) return diff < 0
    }
    return false
}

fun Configuration.usePatchedVersions() =
    resolutionStrategy.eachDependency {
        val patched =
            patchedVersions["${requested.group}:${requested.name}"]
                ?: patchedVersions["${requested.group}:*"]
        val current = requested.version
        if (patched != null && current != null && needsPatch(current, patched)) {
            // Guava ships each release as -jre and -android; keep the requested variant.
            useVersion(patched + Regex("-(jre|android)$").find(current)?.value.orEmpty())
            because("patched release for a known vulnerability")
        }
    }

gradle.allprojects {
    buildscript.configurations.configureEach { usePatchedVersions() }
    configurations.configureEach { usePatchedVersions() }
}
