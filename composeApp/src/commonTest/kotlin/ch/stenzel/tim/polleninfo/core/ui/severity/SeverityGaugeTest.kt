package ch.stenzel.tim.polleninfo.core.ui.severity

import androidx.compose.ui.unit.dp
import ch.stenzel.tim.polleninfo.core.measurement.domain.model.PollenSeverity
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SeverityGaugeTest {

    @Test
    fun `each severity fills its number of segments`() {
        assertEquals(
            listOf(0, 1, 2, 3, 4),
            PollenSeverity.entries.map(::gaugeFilledSegments),
        )
    }

    @Test
    fun `no reading fills no segment`() {
        assertEquals(0, gaugeFilledSegments(null))
    }

    @Test
    fun `the worst severity fills the whole gauge and nothing fills more`() {
        assertEquals(GAUGE_SEGMENTS, gaugeFilledSegments(PollenSeverity.VERY_HIGH))
        assertTrue(PollenSeverity.entries.all { gaugeFilledSegments(it) in 0..GAUGE_SEGMENTS })
    }

    @Test
    fun `the filling never decreases as the severity rises`() {
        val filled = listOf(gaugeFilledSegments(null)) + PollenSeverity.entries.map(::gaugeFilledSegments)

        assertEquals(filled.sorted(), filled)
    }

    @Test
    fun `every severity above None fills one segment more than the one below`() {
        // Pins the other side of the None boundary: Low is the first severity that fills anything.
        PollenSeverity.entries.zipWithNext().forEach { (lower, higher) ->
            assertEquals(gaugeFilledSegments(lower) + 1, gaugeFilledSegments(higher), "$lower to $higher")
        }
    }

    @Test
    fun `a word on the baseline may be as wide as the inside of the arc`() {
        assertEquals(GAUGE_WIDTH.value * INNER_RADIUS_RATIO, gaugeWordMaxWidth(GAUGE_WIDTH, 0.dp).value, 0.01f)
    }

    @Test
    fun `the display line leaves room for the words up to about 182 dp`() {
        // The inner edge is 109.2 dp from the centre; 60 dp up (displayLarge's line) it is
        // 2 × √(109.2² − 60²) ≈ 182.5 dp wide. "Very high" at 56 sp is about 227 dp: it must shrink.
        val width = gaugeWordMaxWidth(GAUGE_WIDTH, 60.dp).value
        assertTrue(abs(width - 182.5f) < 0.5f, "width $width")
    }

    @Test
    fun `the room shrinks as the line grows taller`() {
        val widths = (0..120 step 10).map { gaugeWordMaxWidth(GAUGE_WIDTH, it.dp).value }

        assertEquals(widths.sortedDescending(), widths)
    }

    @Test
    fun `a line reaching the inner edge leaves no room`() {
        val inner = GAUGE_WIDTH / 2 * INNER_RADIUS_RATIO
        // Both sides of the edge: just below it some room is left, at and above it none.
        assertTrue(gaugeWordMaxWidth(GAUGE_WIDTH, inner - 1.dp).value > 0f)
        assertEquals(0f, gaugeWordMaxWidth(GAUGE_WIDTH, inner).value)
        assertEquals(0f, gaugeWordMaxWidth(GAUGE_WIDTH, inner + 10.dp).value)
    }

    @Test
    fun `a negative height counts as the baseline`() {
        assertEquals(gaugeWordMaxWidth(GAUGE_WIDTH, 0.dp), gaugeWordMaxWidth(GAUGE_WIDTH, (-5).dp))
    }
}
