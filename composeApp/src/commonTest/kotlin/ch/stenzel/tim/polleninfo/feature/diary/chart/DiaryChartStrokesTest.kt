package ch.stenzel.tim.polleninfo.feature.diary.chart

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ch.stenzel.tim.polleninfo.core.history.domain.model.HistoryRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiaryChartStrokesTest {

    private fun DiaryChartStrokes.fields(): List<Dp> = listOf(speciesLine, feelingLine, feelingDotRadius, feelingDotRing)

    @Test
    fun `the week keeps the bold lines it had before`() {
        assertEquals(
            DiaryChartStrokes(speciesLine = 2.5.dp, feelingLine = 3.dp, feelingDotRadius = 5.5.dp, feelingDotRing = 2.dp),
            diaryChartStrokes(HistoryRange.WEEK),
        )
    }

    @Test
    fun `a month is drawn thinner than a week in every stroke`() {
        diaryChartStrokes(HistoryRange.MONTH).fields().zip(diaryChartStrokes(HistoryRange.WEEK).fields()).forEach { (month, week) ->
            assertTrue(month < week, "month $month, week $week")
        }
    }

    @Test
    fun `a year is drawn thinner than a month in every stroke`() {
        diaryChartStrokes(HistoryRange.YEAR).fields().zip(diaryChartStrokes(HistoryRange.MONTH).fields()).forEach { (year, month) ->
            assertTrue(year < month, "year $year, month $month")
        }
    }

    @Test
    fun `a feeling dot stays visible around its ring and on its line in every range`() {
        HistoryRange.entries.forEach { range ->
            val strokes = diaryChartStrokes(range)
            assertTrue(strokes.feelingDotRadius > strokes.feelingDotRing, "$range: dot within its ring")
            assertTrue(strokes.feelingDotRadius * 2 > strokes.feelingLine, "$range: dot narrower than the line")
        }
    }
}
