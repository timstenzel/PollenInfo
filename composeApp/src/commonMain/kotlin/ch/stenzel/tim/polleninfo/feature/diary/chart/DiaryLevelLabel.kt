package ch.stenzel.tim.polleninfo.feature.diary.chart

import ch.stenzel.tim.polleninfo.core.measurement.domain.model.PollenSeverity
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_high
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_low
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_moderate
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_none
import ch.stenzel.tim.polleninfo.resources.diary_chart_level_very_high
import org.jetbrains.compose.resources.StringResource

/**
 * The short word the diary chart labels [this] level with on its left axis ("Mod.", "V.high";
 * "Mäss.", "S.hoch"), so the plot keeps most of a small phone's width (issue #61). Only the chart
 * abbreviates: everywhere else a severity is its full word, `labelResource()`.
 */
fun PollenSeverity.chartLabelResource(): StringResource = when (this) {
    PollenSeverity.NONE -> Res.string.diary_chart_level_none
    PollenSeverity.LOW -> Res.string.diary_chart_level_low
    PollenSeverity.MODERATE -> Res.string.diary_chart_level_moderate
    PollenSeverity.HIGH -> Res.string.diary_chart_level_high
    PollenSeverity.VERY_HIGH -> Res.string.diary_chart_level_very_high
}
