package ch.stenzel.tim.polleninfo.feature.diary.chart

import ch.stenzel.tim.polleninfo.core.measurement.domain.model.PollenSeverity
import ch.stenzel.tim.polleninfo.core.ui.severity.labelResource
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_high
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_low
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_moderate
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_none
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_very_high
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class DiaryLevelLabelTest {

    @Test
    fun `each level has its own short word on the chart`() {
        assertEquals(
            listOf(
                Res.string.diary_chart_level_none,
                Res.string.diary_chart_level_low,
                Res.string.diary_chart_level_moderate,
                Res.string.diary_chart_level_high,
                Res.string.diary_chart_level_very_high,
            ),
            PollenSeverity.entries.map { it.chartLabelResource() },
        )
    }

    @Test
    fun `the chart never shows the full severity word`() {
        PollenSeverity.entries.forEach { level ->
            assertNotEquals(level.labelResource(), level.chartLabelResource(), "$level")
        }
    }
}
