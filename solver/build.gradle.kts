plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation(libs.junit)
}

/** The table is a build artifact, but it ships as a plain app asset. */
val evTableFile = rootProject.file("app/src/main/assets/yatzy_ev.bin")

/**
 * Precomputes the optimal-play expected-value table. Takes a few seconds, and Gradle
 * skips it entirely once the output is up to date.
 */
tasks.register<JavaExec>("generateTable") {
    group = "yatzy"
    description = "Precomputes the state EV table shipped with the app"
    mainClass.set("com.example.yatzy.solver.GenerateTableKt")
    classpath = sourceSets["main"].runtimeClasspath
    maxHeapSize = "3g"
    args(evTableFile.absolutePath)
    outputs.file(evTableFile)
    outputs.cacheIf { true }
}
