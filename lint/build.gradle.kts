plugins {
    alias(libs.plugins.kotlin.jvm)
}

// The consumer lint: detekt rules an app adds with detektPlugins(project(":lint")) through includeBuild.
group = "ink.partwright"
version = "0.10.2"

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
    val sources = listOf("ds/src", "reference/src").map { rootProject.layout.projectDirectory.dir(it) }
    systemProperty("ds.sources", sources.joinToString(File.pathSeparator) { it.asFile.path })
    // Read by path at run time: undeclared, a change there left the last green result standing.
    inputs.files(sources).withPropertyName("linted").withPathSensitivity(PathSensitivity.RELATIVE)
}
