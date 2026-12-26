plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

// Every public widget in every theme and scheme: the desktop window, the goldens' source, and the
// gallery :referenceAndroid puts in an activity.
kotlin {
    android {
        namespace = "ink.partwright.ds.reference"
        compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() } }
        minSdk = libs.versions.minSdk.get().toInt()
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":ds"))
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.ui.test)
            implementation(libs.navigationevent.compose)
        }
    }
}

compose.desktop {
    application {
        mainClass = "ds.reference.MainKt"
    }
}

// The goldens: `-Pgoldens=record` rewrites screenshots/, the default compares with them.
tasks.named<Test>("jvmTest") {
    // By class, and no more: a fork takes up to 2 GB, and the longest class sets the time.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() - 2).coerceIn(1, FORKS)
    systemProperty("ds.screenshots", rootProject.layout.projectDirectory.dir("screenshots").asFile.path)
    systemProperty("ds.goldens", providers.gradleProperty("goldens").getOrElse("compare"))
    systemProperty("ds.widgets", rootProject.layout.projectDirectory.dir("ds/src/commonMain/kotlin/ds/widgets").asFile.path)
}

private val FORKS = 4
