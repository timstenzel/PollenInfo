package ch.stenzel.tim.polleninfo.store

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The store graphics as they are committed (`store/graphics`) are every image both consoles ask for,
 * each with its exact size, channels and file-size cap. [GraphicsRulesTest] shows that each rule
 * catches what it is for.
 */
class GraphicsTest {

    @Test
    fun `every store graphic exists with its exact size and no alpha where none is allowed`() {
        val problems = GraphicsRules.check(Path.of("graphics"))
        assertEquals(emptyList(), problems, problems.joinToString("\n", prefix = "\n"))
    }

    @Test
    fun `both stores show five screenshots in every locale plus the play icon and feature graphic and the app store header and search results image per locale`() =
        assertEquals(LOCALES.size * SCREENS.size * 2 + 2 + LOCALES.size * 2, GRAPHICS.size)
}
