plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// Its version, the library's, is set in that build file.
evaluationDependsOn(":ds")

// The gallery on a device: `./gradlew :referenceAndroid:installDebug`. Only the activity lives here.
android {
    namespace = "ink.partwright.ds.reference.android"
    compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() } }

    defaultConfig {
        applicationId = "ink.partwright.ds.reference"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.compileSdk.get().toInt()
        versionCode = 1
        versionName = project(":ds").version.toString()
    }
}

dependencies {
    implementation(project(":reference"))
    implementation(project(":ds"))
    implementation(libs.androidx.activity.compose)
}
