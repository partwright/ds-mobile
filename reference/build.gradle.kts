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

val shots = rootProject.layout.projectDirectory.dir("screenshots")
val widgets = rootProject.layout.projectDirectory.dir("ds/src/commonMain/kotlin/ds/widgets")

tasks.named<Test>("jvmTest") {
    // By class, and no more: a fork takes up to 2 GB, and the longest class sets the time.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() - 2).coerceIn(1, FORKS)
    systemProperty("ds.widgets", widgets.asFile.path)
    filter { excludeTestsMatching(GOLDENS) }
}

// Apart from jvmTest: scripts/goldens.sh runs it on Linux. `-Pgoldens=record` rewrites screenshots/.
tasks.register<Test>("goldens") {
    // A process per shard of GoldensTest.kt, as far as the cores go.
    maxParallelForks = Runtime.getRuntime().availableProcessors().coerceAtMost(SHARDS)
    val jvm = tasks.named<Test>("jvmTest").get()
    testClassesDirs = jvm.testClassesDirs
    classpath = jvm.classpath
    val mode = providers.gradleProperty("goldens").getOrElse("compare")
    systemProperty("ds.screenshots", shots.asFile.path)
    systemProperty("ds.goldens", mode)
    if (mode == "record") outputs.upToDateWhen { false } else inputs.dir(shots).withPathSensitivity(PathSensitivity.RELATIVE)
    filter { includeTestsMatching(GOLDENS) }
}

private val FORKS = 4
private val SHARDS = 6
private val GOLDENS = "ds.reference.Goldens*Test"
