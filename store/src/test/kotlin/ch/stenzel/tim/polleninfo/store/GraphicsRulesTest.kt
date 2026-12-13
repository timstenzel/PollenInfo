package ch.stenzel.tim.polleninfo.store

import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeBytes
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [GraphicsRules] against small images written to a temporary folder: the right size, format and
 * channels keep the rules, one pixel off, an alpha channel where none is allowed, another format or
 * a file over its cap break them — each boundary from both sides.
 */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class GraphicsRulesTest {

    private val dirs = mutableListOf<Path>()

    @AfterTest
    fun cleanUp() = dirs.forEach { it.deleteRecursively() }

    private val root: Path = Files.createTempDirectory("graphics").also { dirs.add(it) }

    private val opaque = Graphic("apple/en-US/01-home.png", 20, 40, opaque = true, maxBytes = 1_000_000)
    private val withAlpha = Graphic("play/icon-512.png", 16, 16, opaque = false, maxBytes = 1_000_000)

    private fun write(path: String, width: Int, height: Int, type: Int, format: String = "png") {
        val file = root.resolve(path)
        file.parent.createDirectories()
        ImageIO.write(BufferedImage(width, height, type), format, file.toFile())
    }

    @Test
    fun `an image of exactly its size and channels keeps every rule`() {
        write(opaque.path, 20, 40, BufferedImage.TYPE_INT_RGB)
        write(withAlpha.path, 16, 16, BufferedImage.TYPE_INT_ARGB)
        assertEquals(emptyList(), GraphicsRules.check(root, listOf(opaque, withAlpha)))
    }

    @Test
    fun `an image one pixel off in either direction is reported`() {
        write(opaque.path, 21, 40, BufferedImage.TYPE_INT_RGB)
        write(withAlpha.path, 16, 15, BufferedImage.TYPE_INT_ARGB)
        assertEquals(
            listOf(
                "apple/en-US/01-home.png: 21×40, expected 20×40",
                "play/icon-512.png: 16×15, expected 16×16",
            ),
            GraphicsRules.check(root, listOf(opaque, withAlpha)),
        )
    }

    @Test
    fun `an alpha channel is reported only where the image must be opaque`() {
        write(opaque.path, 20, 40, BufferedImage.TYPE_INT_ARGB)
        write(withAlpha.path, 16, 16, BufferedImage.TYPE_INT_ARGB)
        assertEquals(
            listOf("apple/en-US/01-home.png: has an alpha channel"),
            GraphicsRules.check(root, listOf(opaque, withAlpha)),
        )
    }

    @Test
    fun `a missing image and one in another format are reported`() {
        write(opaque.path, 20, 40, BufferedImage.TYPE_INT_RGB, format = "jpg")
        assertEquals(
            listOf("apple/en-US/01-home.png: jpeg, expected png", "play/icon-512.png: missing"),
            GraphicsRules.check(root, listOf(opaque, withAlpha)),
        )
    }

    @Test
    fun `a file that is not an image is reported`() {
        root.resolve("play").createDirectories()
        root.resolve(withAlpha.path).writeBytes("not a picture".toByteArray())
        assertEquals(listOf("play/icon-512.png: not an image"), GraphicsRules.check(root, listOf(withAlpha)))
    }

    @Test
    fun `a file exactly at its size cap passes and one byte over is reported`() {
        write(opaque.path, 20, 40, BufferedImage.TYPE_INT_RGB)
        val size = Files.size(root.resolve(opaque.path))
        assertEquals(emptyList(), GraphicsRules.check(root, listOf(opaque.copy(maxBytes = size))))
        assertEquals(
            listOf("apple/en-US/01-home.png: $size bytes, limit ${size - 1}"),
            GraphicsRules.check(root, listOf(opaque.copy(maxBytes = size - 1))),
        )
    }
}
