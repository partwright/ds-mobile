plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

// The coordinates an app's includeBuild substitutes.
group = "ink.partwright"
version = "0.10.1"

// The web half's emitter, from the checkout scripts/vendor-ds.sh put at vendor/design-system: the
// only code naming a token. Reruns when the web half's themes or schema change. An app's copy has no
// web half: it brings the sources written already, so its build needs no node.
val written = layout.projectDirectory.dir("src/tokens/kotlin").asFile
val web = rootProject.layout.projectDirectory.dir("vendor/design-system")
val generateTokens = tasks.register<Exec>("generateTokens") {
    val out = layout.buildDirectory.dir("generated/tokens/kotlin")
    inputs.dir(web.dir("themes"))
    inputs.dir(web.dir("src/tokens"))
    outputs.dir(out)
    val cli = web.file("bin/ds.js").asFile
    commandLine("node", cli.path, "tokens", "--kotlin", "--out", out.get().asFile.path)
    doFirst {
        check(cli.exists()) { "no vendor/design-system: run scripts/vendor-ds.sh" }
    }
}

kotlin {
    android {
        namespace = "ink.partwright.ds"
        // androidx.compose 1.13, under Compose Multiplatform 1.13, wants 37.1; an app compiles against it too.
        compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() } }
        minSdk = libs.versions.minSdk.get().toInt()
        androidResources.enable = true
    }
    jvm()

    sourceSets {
        commonMain {
            kotlin.srcDir(if (written.isDirectory) written else generateTokens)
            dependencies {
                api(libs.compose.runtime)
                api(libs.compose.foundation)
                api(libs.compose.ui)
                implementation(libs.compose.resources)
                implementation(libs.compose.ui.backhandler)
            }
        }
        // Compose Multiplatform asks for androidx.compose 1.13.0; its patch release replaces it.
        androidMain.dependencies {
            api(libs.androidx.compose.runtime)
            api(libs.androidx.compose.foundation)
            api(libs.androidx.compose.ui)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.ui.test)
        }
    }
}

compose.resources {
    packageOfResClass = "ds.resources"
}
