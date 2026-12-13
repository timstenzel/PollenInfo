import java.awt.Color
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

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

// Figma exports every PNG with an alpha channel, even an opaque frame; the App Store screenshots and
// Play's feature graphic must have none. This rewrites those files as RGB, keeping every pixel
// (over white, where a pixel is not opaque). Run it after each export (store/README.md, "Store graphics").
tasks.register("flattenGraphics") {
    description = "Removes the alpha channel from the store graphics that must not have one."
    val graphics = layout.projectDirectory.dir("graphics")
    val opaque = fileTree(graphics) { include("apple/**/*.png", "play/feature-graphic.png") }
    doLast {
        opaque.files.sorted().forEach { file ->
            val image = ImageIO.read(file)
            if (image.colorModel.hasAlpha()) {
                val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
                rgb.createGraphics().apply {
                    color = Color.WHITE
                    fillRect(0, 0, image.width, image.height)
                    drawImage(image, 0, 0, null)
                    dispose()
                }
                ImageIO.write(rgb, "png", file)
                println("Flattened ${file.relativeTo(graphics.asFile)}")
            }
        }
    }
}
