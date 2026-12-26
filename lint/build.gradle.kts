plugins {
    alias(libs.plugins.kotlin.jvm)
}

// The consumer lint: detekt rules an app adds with detektPlugins(project(":lint")) through includeBuild.
group = "ink.partwright"
version = "0.10.0"

dependencies {
    compileOnly(libs.detekt.api)
    testImplementation(libs.detekt.api)
    testImplementation(libs.detekt.test)
    testImplementation(libs.kotlin.test)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
    val root = rootProject.layout.projectDirectory
    systemProperty("ds.sources", listOf("ds/src", "reference/src").joinToString(File.pathSeparator) { root.dir(it).asFile.path })
}
