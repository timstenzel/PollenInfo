package ch.stenzel.tim.polleninfo.store

import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.io.path.fileSize
import kotlin.io.path.inputStream
import kotlin.io.path.isRegularFile

/** The five screens every store shows, in their order on the listing (`store/README.md`). */
val SCREENS = listOf("01-home", "02-all-stations", "03-diary", "04-alarms", "05-alarm-editor")

/**
 * One image the consoles ask for: its file relative to `store/graphics`, its exact pixel size,
 * whether it must be opaque (no alpha channel at all) and the largest file the console accepts.
 */
data class Graphic(val path: String, val width: Int, val height: Int, val opaque: Boolean, val maxBytes: Long)

private const val MEGABYTE = 1024L * 1024L

/**
 * Every image of both listings: Google Play's icon (32-bit PNG, alpha allowed, ≤ 1 MB) and feature
 * graphic (1024 × 500 without alpha), and five screenshots per locale and store — Play's 9:16 at
 * 1080 × 1920, the App Store's 6.3-inch iPhone size 1206 × 2622 without alpha (the size its
 * "iPhone with Dynamic Island (medium display)" slot takes). Screenshots stay under 8 MB, the
 * smaller of the two stores' caps. Each App Store locale also has its product page's header
 * (3840 × 1646) and search-results image (1920 × 1280), opaque like its screenshots.
 */
val GRAPHICS: List<Graphic> = listOf(
    Graphic("play/icon-512.png", 512, 512, opaque = false, maxBytes = MEGABYTE),
    Graphic("play/feature-graphic.png", 1024, 500, opaque = true, maxBytes = 15 * MEGABYTE),
) + LOCALES.flatMap { locale ->
    SCREENS.flatMap { screen ->
        listOf(
            Graphic("play/$locale/$screen.png", 1080, 1920, opaque = false, maxBytes = 8 * MEGABYTE),
            Graphic("apple/$locale/$screen.png", 1206, 2622, opaque = true, maxBytes = 8 * MEGABYTE),
        )
    } + listOf(
        Graphic("apple/$locale/header.png", 3840, 1646, opaque = true, maxBytes = 8 * MEGABYTE),
        Graphic("apple/$locale/search-results.png", 1920, 1280, opaque = true, maxBytes = 8 * MEGABYTE),
    )
}

/**
 * The rules of the store graphics in `store/graphics`. Like [ListingRules], each returns every
 * problem it finds, one line each; an empty list means kept.
 */
object GraphicsRules {

    /**
     * Each of [graphics] exists as a PNG with exactly its pixel size, no alpha channel where it must
     * be opaque, and within its file-size cap.
     */
    fun check(root: Path, graphics: List<Graphic> = GRAPHICS): List<String> = graphics.flatMap { graphic ->
        val file = root.resolve(graphic.path)
        if (!file.isRegularFile()) return@flatMap listOf("${graphic.path}: missing")
        val image = inspect(file) ?: return@flatMap listOf("${graphic.path}: not an image")
        listOfNotNull(
            "${graphic.path}: ${image.format}, expected png".takeIf { image.format != "png" },
            "${graphic.path}: ${image.width}×${image.height}, expected ${graphic.width}×${graphic.height}"
                .takeIf { image.width != graphic.width || image.height != graphic.height },
            "${graphic.path}: has an alpha channel".takeIf { graphic.opaque && image.hasAlpha },
            "${graphic.path}: ${file.fileSize()} bytes, limit ${graphic.maxBytes}".takeIf { file.fileSize() > graphic.maxBytes },
        )
    }

    private class Image(val format: String, val width: Int, val height: Int, val hasAlpha: Boolean)

    /** The format, size and alpha channel of the image in [file], read from its header; null if none. */
    private fun inspect(file: Path): Image? = file.inputStream().use { input ->
        ImageIO.createImageInputStream(input).use { stream ->
            val reader = ImageIO.getImageReaders(stream).asSequence().firstOrNull() ?: return null
            try {
                reader.input = stream
                Image(
                    format = reader.formatName.lowercase(),
                    width = reader.getWidth(0),
                    height = reader.getHeight(0),
                    hasAlpha = reader.getImageTypes(0).next().colorModel.hasAlpha(),
                )
            } finally {
                reader.dispose()
            }
        }
    }
}
