package ch.stenzel.tim.polleninfo.feature.allstations.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

/** Offsets as the lazy list gives them: 0 is below its top padding, the gap to the map card. */
class RevealDistanceTest {

    @Test
    fun `an item that is fully visible does not scroll`() {
        assertEquals(0, revealDistance(itemOffset = 0, itemSize = 500, visibleEnd = 500))
    }

    @Test
    fun `an item in the gap below the map scrolls back out of it`() {
        assertEquals(-1, revealDistance(itemOffset = -1, itemSize = 100, visibleEnd = 500))
    }

    @Test
    fun `an item cut off at the end scrolls just as far as needed`() {
        assertEquals(1, revealDistance(itemOffset = 401, itemSize = 100, visibleEnd = 500))
    }

    @Test
    fun `an item taller than the list stops below the gap to the map`() {
        assertEquals(300, revealDistance(itemOffset = 300, itemSize = 900, visibleEnd = 500))
    }
}
