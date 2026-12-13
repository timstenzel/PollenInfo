// The website at polleninfo.ch: hand-written pages in src/site, served as they are by the production
// stack's Caddy (deploy/caddy/Caddyfile) and copied there by deploy/deploy.sh. No main code — the
// module is the content plus the tests that check it (web/CLAUDE.md). Later it becomes the browser
// host of the app's web target, as :androidApp and iosApp are hosts today.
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
    testImplementation(libs.jsoup)
}

tasks.test {
    // The tests read the site and :theme's fonts from disk, so both are inputs: a changed page or
    // font reruns them instead of reporting the last result as up to date.
    inputs.dir(layout.projectDirectory.dir("src/site"))
        .withPropertyName("site")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootProject.layout.projectDirectory.dir("theme/src/commonMain/composeResources/font"))
        .withPropertyName("themeFonts")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
