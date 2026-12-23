pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "ds-mobile"
include(":ds", ":lint")
// An app's copy holds the library and its lint alone (scripts/vendor-ds-mobile.sh --copy).
listOf("reference", "referenceAndroid").filter { file(it).isDirectory }.forEach { include(":$it") }

// In an app's vendor/: the Android plugin looks for the SDK beside this file and in ANDROID_HOME, never
// in the app's own local.properties, the one place Android Studio writes it.
settingsDir.parentFile.takeIf { it.name == "vendor" }?.resolveSibling("local.properties")?.takeIf { it.isFile }
    ?.copyTo(settingsDir.resolve("local.properties"), overwrite = true)
