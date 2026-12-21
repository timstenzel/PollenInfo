package ch.stenzel.tim.polleninfo.feature.diary.chart

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ch.stenzel.tim.polleninfo.core.history.domain.model.HistoryRange

/**
 * How thick the diary chart draws its lines: [speciesLine] for each pollen type, [feelingLine] for
 * the user's feeling, and each answered day's dot of [feelingDotRadius], ringed by [feelingDotRing]
 * in the card's colour.
 */
data class DiaryChartStrokes(
    val speciesLine: Dp,
    val feelingLine: Dp,
    val feelingDotRadius: Dp,
    val feelingDotRing: Dp,
)

/**
 * The strokes for [range]: the week's seven days stay bold; a month's thirty and a year's 365 are
 * drawn thinner and thinner, so the lines stay apart instead of running together into a band
 * (issue #61, decided with the maintainer). The dot always outgrows the feeling line, so a single
 * answer between two gaps is still seen.
 */
fun diaryChartStrokes(range: HistoryRange): DiaryChartStrokes = when (range) {
    HistoryRange.WEEK -> DiaryChartStrokes(speciesLine = 2.5.dp, feelingLine = 3.dp, feelingDotRadius = 5.5.dp, feelingDotRing = 2.dp)
    HistoryRange.MONTH -> DiaryChartStrokes(speciesLine = 2.dp, feelingLine = 2.5.dp, feelingDotRadius = 4.5.dp, feelingDotRing = 1.5.dp)
    HistoryRange.YEAR -> DiaryChartStrokes(speciesLine = 1.5.dp, feelingLine = 2.dp, feelingDotRadius = 3.5.dp, feelingDotRing = 1.dp)
}
