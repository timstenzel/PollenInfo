package ch.stenzel.tim.polleninfo.core.ui.palette

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import ch.stenzel.tim.polleninfo.core.measurement.domain.model.PollenSeverity
import ch.stenzel.tim.polleninfo.core.ui.severity.severityColor
import ch.stenzel.tim.polleninfo.core.ui.species.speciesColor
import ch.stenzel.tim.polleninfo.feature.alarms.presentation.PAUSED_ALPHA
import ch.stenzel.tim.polleninfo.feature.alarms.presentation.selectedTile
import ch.stenzel.tim.polleninfo.feature.settings.presentation.LEAD_ALPHA
import ch.stenzel.tim.polleninfo.feature.settings.presentation.TINT_ALPHA
import ch.stenzel.tim.polleninfo.theme.MeadowColors
import ch.stenzel.tim.polleninfo.theme.MeadowDarkColorScheme
import ch.stenzel.tim.polleninfo.theme.MeadowDarkColors
import ch.stenzel.tim.polleninfo.theme.MeadowLightColorScheme
import ch.stenzel.tim.polleninfo.theme.MeadowLightColors
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Every pairing of the Meadow palette that has to stay readable, in both schemes. A failure names
 * every pair below its minimum with the ratio it reached, so a colour change is judged by numbers
 * rather than by eye. Add each new foreground/background pairing a screen introduces here.
 */
class PaletteContrastTest {

    private class Scheme(val name: String, val colors: ColorScheme, val meadow: MeadowColors, val dark: Boolean)

    private val schemes = listOf(
        Scheme("light", MeadowLightColorScheme, MeadowLightColors, dark = false),
        Scheme("dark", MeadowDarkColorScheme, MeadowDarkColors, dark = true),
    )

    private class Pair(val foreground: String, val background: String, val fg: Color, val bg: Color, val minimum: Double)

    private fun Scheme.severityBackgrounds() = listOf(
        "surface" to colors.surface,
        "raised" to colors.surfaceContainerLowest,
        "sunken" to colors.surfaceContainerHighest,
        "background" to colors.background,
        "wash" to meadow.wash,
        "mapLand" to meadow.mapLand,
    )

    private fun Scheme.severityPairs() = PollenSeverity.entries.flatMap { severity ->
        severityBackgrounds().map { (bgName, bg) ->
            Pair("severity $severity", bgName, severityColor(severity, dark), bg, GRAPHICS)
        }
    }

    // The diary chart card is `surface`; on `surfaceContainerLowest` dark Ash would fall to 3.11:1.
    private fun Scheme.speciesPairs() = SPECIES_IDS.map { id ->
        val color = speciesColor(id, dark) ?: fail("no colour for $id")
        Pair("species $id", "chart card (surface)", color, colors.surface, SPECIES_LINE)
    }

    private fun Scheme.textPairs(): List<Pair> {
        val textBackgrounds = listOf(
            "background" to colors.background,
            "surface" to colors.surface,
            "raised" to colors.surfaceContainerLowest,
        )
        val bodyText = listOf("onSurface" to colors.onSurface, "onSurfaceVariant" to colors.onSurfaceVariant)
        return bodyText.flatMap { (fgName, fg) ->
            textBackgrounds.map { (bgName, bg) -> Pair(fgName, bgName, fg, bg, TEXT) }
        } + listOf(
            Pair("onPrimary", "primary", colors.onPrimary, colors.primary, TEXT),
            Pair("onAccent", "accent", meadow.onAccent, meadow.accent, TEXT),
            Pair("onWarningContainer", "warningContainer", meadow.onWarningContainer, meadow.warningContainer, TEXT),
        )
    }

    // The pill buttons and dialogs: Text/Outline labels in `primary` and Danger labels in `error`, on
    // a screen (`background`) and in a dialog (raised); Tonal labels; the dialog's icon badges; the
    // back arrow on the glass circle, the glass composited over the screen it floats on.
    private fun Scheme.componentPairs(): List<Pair> {
        val glass = meadow.glass.compositeOver(colors.background)
        return listOf(
            Pair("primary label", "background", colors.primary, colors.background, TEXT),
            Pair("primary label", "raised", colors.primary, colors.surfaceContainerLowest, TEXT),
            Pair("error label", "background", colors.error, colors.background, TEXT),
            Pair("error label", "raised", colors.error, colors.surfaceContainerLowest, TEXT),
            Pair("onPrimaryContainer", "primaryContainer", colors.onPrimaryContainer, colors.primaryContainer, TEXT),
            Pair("error icon", "warningContainer", colors.error, meadow.warningContainer, GRAPHICS),
            Pair("back arrow (onSurface)", "glass over background", colors.onSurface, glass, GRAPHICS),
        )
    }

    // Home's feeling card (green `primary`): its dimmed "Not today" and the faces on their tinted
    // circles, alphas as in `FeelingPrompt`. Home's other pairs are above — the reading-time pill
    // (onPrimaryContainer), the stale pill and banner (warning), the gauge word (onSurface on raised);
    // the gauge's unfilled segments are decorative.
    private fun Scheme.homePairs(): List<Pair> {
        val faceCircle = colors.onPrimary.copy(alpha = 0.14f).compositeOver(colors.primary)
        return listOf(
            Pair("Not today (onPrimary 75 %)", "primary", colors.onPrimary.copy(alpha = 0.75f).compositeOver(colors.primary), colors.primary, TEXT),
            Pair("face (onPrimary)", "face circle", colors.onPrimary, faceCircle, GRAPHICS),
        )
    }

    // All stations: the selected row is `primaryContainer`, so its severity dot and its text sit on
    // it; the outdated-reading icon sits on a row of either kind; the map's selected tag is
    // onPrimary on primary (above). The grey "no level" dot and the map's border and halo are
    // decorative — the row's words carry them.
    private fun Scheme.allStationsPairs(): List<Pair> {
        val selectedRow = colors.primaryContainer
        return PollenSeverity.entries.map { severity ->
            Pair("severity $severity", "selected row (primaryContainer)", severityColor(severity, dark), selectedRow, GRAPHICS)
        } + listOf(
            Pair("onSurface", "selected row (primaryContainer)", colors.onSurface, selectedRow, TEXT),
            Pair("onSurfaceVariant", "selected row (primaryContainer)", colors.onSurfaceVariant, selectedRow, TEXT),
            Pair("stale icon (onWarningContainer)", "raised", meadow.onWarningContainer, colors.surfaceContainerLowest, GRAPHICS),
            Pair("stale icon (onWarningContainer)", "selected row (primaryContainer)", meadow.onWarningContainer, selectedRow, GRAPHICS),
        )
    }

    // The Diary: a checked chip is raised with its edge, box and the box's raised tick in the species
    // colour; an unchecked chip's box edge sits on the screen. The dashed feeling line is `primary`
    // on the chart card, held to the species lines' 3.5:1. The no-answers hint and the range toggle's
    // unselected words sit on the sunken colour. The gate's check badges are onPrimaryContainer on
    // primaryContainer (above); the chart's dotted grid is decorative.
    private fun Scheme.diaryPairs(): List<Pair> = SPECIES_IDS.flatMap { id ->
        val color = speciesColor(id, dark) ?: fail("no colour for $id")
        listOf(
            Pair("species $id", "checked chip (raised)", color, colors.surfaceContainerLowest, GRAPHICS),
            Pair("species $id", "background", color, colors.background, GRAPHICS),
        )
    } + listOf(
        Pair("feeling line (primary)", "chart card (surface)", colors.primary, colors.surface, SPECIES_LINE),
        Pair("onSurface", "sunken", colors.onSurface, colors.surfaceContainerHighest, TEXT),
    )

    // Alarms: the minimum's tag is onSurfaceVariant on the sunken pill (the types' tag is onSurface,
    // above); a paused card's chosen days are onSurface on the hairline grey; the snackbar is
    // inverse. A paused card's fill is raised at PAUSED_ALPHA over the screen, its text undimmed.
    // The count chip, type tiles, gold button and green day circles are covered above; the empty
    // days' edge is decorative — the days are spoken as words.
    private fun Scheme.alarmsPairs(): List<Pair> {
        val pausedCard = colors.surfaceContainerLowest.copy(alpha = PAUSED_ALPHA).compositeOver(colors.background)
        return listOf(
            Pair("onSurfaceVariant", "sunken", colors.onSurfaceVariant, colors.surfaceContainerHighest, TEXT),
            Pair("onSurface", "paused day (outlineVariant)", colors.onSurface, colors.outlineVariant, TEXT),
            Pair("inverseOnSurface", "snackbar (inverseSurface)", colors.inverseOnSurface, colors.inverseSurface, TEXT),
            Pair("onSurfaceVariant", "paused card", colors.onSurfaceVariant, pausedCard, TEXT),
        )
    }

    // The iPhone's switch (`PlatformSwitch`, alarm card and Settings, both on raised): the state is
    // told by the track, `primary` when on and `surfaceContainerHighest` when off, so the on track
    // must stand out from the card and from the off track. The white thumb is iOS's own and carries
    // no state but its end; Android's Material switch has its own edge and thumb colours.
    private fun Scheme.switchPairs() = listOf(
        Pair("switch on (primary)", "raised", colors.primary, colors.surfaceContainerLowest, GRAPHICS),
        Pair("switch on (primary)", "switch off (sunken)", colors.primary, colors.surfaceContainerHighest, GRAPHICS),
    )

    // Alarm editor: the chosen type card's icon on its faint tile over the green; the save error in
    // the glass action bar; the time picker's selected hour or minute box and the dial's hand-picked
    // number. Chips, fields, day circles and the window error (error on raised) are covered above;
    // the locked type card is disabled and need not reach a minimum.
    private fun Scheme.alarmEditorPairs(): List<Pair> {
        val glass = meadow.glass.compositeOver(colors.background)
        return listOf(
            Pair("selected type icon (onPrimary)", "selected type tile", colors.onPrimary, selectedTile(colors.onPrimary, colors.primary), GRAPHICS),
            Pair("save error (error)", "glass over background", colors.error, glass, TEXT),
            Pair("time selector (onSurface)", "sunken", colors.onSurface, colors.surfaceContainerHighest, TEXT),
            Pair("dial selector (primary)", "dial (sunken)", colors.primary, colors.surfaceContainerHighest, GRAPHICS),
        )
    }

    // Account and Settings: the account card's dimmed "Logged in as" and its button's label on the
    // tinted pill over the green; the red icon of "Delete account" on its sunken tile. The fields,
    // the checkbox (primary, onSurfaceVariant edge), the consent card, the banners, the red row title
    // (error on raised) and the snackbar are covered above.
    private fun Scheme.settingsPairs(): List<Pair> {
        val pill = colors.onPrimary.copy(alpha = TINT_ALPHA).compositeOver(colors.primary)
        return listOf(
            Pair("Logged in as (onPrimary ${(LEAD_ALPHA * 100).toInt()} %)", "primary", colors.onPrimary.copy(alpha = LEAD_ALPHA).compositeOver(colors.primary), colors.primary, TEXT),
            Pair("Log out (onPrimary)", "account card pill", colors.onPrimary, pill, TEXT),
            Pair("delete icon (error)", "sunken", colors.error, colors.surfaceContainerHighest, GRAPHICS),
        )
    }

    private fun assertAllMeet(pairs: Scheme.() -> List<Pair>) {
        val failures = schemes.flatMap { scheme ->
            scheme.pairs().mapNotNull { pair ->
                val ratio = contrastRatio(pair.fg, pair.bg)
                if (ratio >= pair.minimum) {
                    null
                } else {
                    "${scheme.name}: ${pair.foreground} on ${pair.background} is ${ratio.rounded()}:1, needs ${pair.minimum}:1"
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun `every severity colour reaches 3 to 1 on every background it is drawn on`() {
        assertAllMeet { severityPairs() }
    }

    @Test
    fun `every species colour reaches 3_5 to 1 on the chart card`() {
        assertAllMeet { speciesPairs() }
    }

    @Test
    fun `body text and text on primary accent and warning reach 4_5 to 1`() {
        assertAllMeet { textPairs() }
    }

    @Test
    fun `button labels dialog badges and the back arrow are readable`() {
        assertAllMeet { componentPairs() }
    }

    @Test
    fun `the feeling card on Home is readable`() {
        assertAllMeet { homePairs() }
    }

    @Test
    fun `the station rows on All stations are readable`() {
        assertAllMeet { allStationsPairs() }
    }

    @Test
    fun `the chips chart and controls of the Diary are readable`() {
        assertAllMeet { diaryPairs() }
    }

    @Test
    fun `the alarm cards and the snackbar are readable`() {
        assertAllMeet { alarmsPairs() }
    }

    @Test
    fun `the iPhone switch tells on from off`() {
        assertAllMeet { switchPairs() }
    }

    @Test
    fun `the alarm editor and its time picker are readable`() {
        assertAllMeet { alarmEditorPairs() }
    }

    @Test
    fun `the account card and the Settings rows are readable`() {
        assertAllMeet { settingsPairs() }
    }

    @Test
    fun `every pair list covers both schemes and all seven species and five severities`() {
        // Guards the tables themselves: an empty list would pass every check above.
        schemes.forEach { scheme ->
            assertTrue(scheme.severityPairs().size == PollenSeverity.entries.size * 6, scheme.name)
            assertTrue(scheme.speciesPairs().size == 7, scheme.name)
            assertTrue(scheme.textPairs().size == 9, scheme.name)
            assertTrue(scheme.componentPairs().size == 7, scheme.name)
            assertTrue(scheme.homePairs().size == 2, scheme.name)
            assertTrue(scheme.allStationsPairs().size == PollenSeverity.entries.size + 4, scheme.name)
            assertTrue(scheme.diaryPairs().size == 7 * 2 + 2, scheme.name)
            assertTrue(scheme.alarmsPairs().size == 4, scheme.name)
            assertTrue(scheme.switchPairs().size == 2, scheme.name)
            assertTrue(scheme.alarmEditorPairs().size == 4, scheme.name)
            assertTrue(scheme.settingsPairs().size == 3, scheme.name)
        }
    }

    @Test
    fun `the old light Moderate would fail on the sunken track`() {
        // Pins the boundary from the other side: the value this feature replaced (#B08000) drops below
        // 3:1 on the new track, the very reason it was darkened.
        val ratio = contrastRatio(Color(0xFFB08000), MeadowLightColorScheme.surfaceContainerHighest)

        assertTrue(ratio < GRAPHICS, "was ${ratio.rounded()}:1")
    }

    private fun Double.rounded(): String = ((this * 100).toInt() / 100.0).toString()

    private companion object {
        const val GRAPHICS = 3.0
        const val SPECIES_LINE = 3.5
        const val TEXT = 4.5
        val SPECIES_IDS = listOf("ALDER", "BIRCH", "HAZEL", "BEECH", "ASH", "OAK", "GRASSES")
    }
}
