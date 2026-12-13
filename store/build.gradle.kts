// The texts, questionnaire answers and graphics for Google Play and the App Store, ready to paste
// into the consoles by hand (store/README.md says which file goes where). No main code — the module
// is the content plus the tests that check it against the stores' limits.
plugins {
    alias(libs.plugins.kotlinJvm)
}

kotlin {
    jvmToolchain(21)

    // Any Kotlin compiler warning fails the build, locally and in CI.
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    // The tests read the texts, forms and graphics from disk, so all of the module's content is an
    // input: a changed text reruns them instead of reporting the last result as up to date.
    inputs.files(fileTree(layout.projectDirectory) { exclude("build/**", "src/**") })
        .withPropertyName("content")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
