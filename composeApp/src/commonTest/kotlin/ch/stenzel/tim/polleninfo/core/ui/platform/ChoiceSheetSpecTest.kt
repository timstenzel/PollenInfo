package ch.stenzel.tim.polleninfo.core.ui.platform

import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.dialog.DialogTone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChoiceSheetSpecTest {

    private val languages = listOf("System default", "English", "Deutsch", "Français", "Italiano")

    private fun sheet(current: String) = choiceSheetSpec(
        title = "Language",
        options = languages,
        current = current,
        optionText = { it },
        cancelLabel = "Cancel",
    )

    @Test
    fun `exactly the current option is marked`() {
        languages.forEach { current ->
            val marked = sheet(current).actions.filter { it.label.startsWith(CURRENT_CHOICE_MARK) }
            assertEquals(listOf(AlertAction(CURRENT_CHOICE_MARK + current, AlertActionRole.Default)), marked, current)
        }
    }

    @Test
    fun `every option is a default answer in the given order`() {
        val options = sheet("Deutsch").actions.dropLast(1)
        assertEquals(languages, options.map { it.label.removePrefix(CURRENT_CHOICE_MARK) })
        assertEquals(List(languages.size) { AlertActionRole.Default }, options.map { it.role })
    }

    @Test
    fun `one cancel answer comes last`() {
        val actions = sheet("English").actions
        assertEquals(languages.size + 1, actions.size)
        assertEquals(AlertAction("Cancel", AlertActionRole.Cancel), actions.last())
        assertEquals(1, actions.count { it.role == AlertActionRole.Cancel })
    }

    @Test
    fun `the first and the last option can be the current one`() {
        assertEquals(CURRENT_CHOICE_MARK + "System default", sheet("System default").actions.first().label)
        assertEquals(CURRENT_CHOICE_MARK + "Italiano", sheet("Italiano").actions[languages.lastIndex].label)
    }

    @Test
    fun `a current value outside the options marks nothing`() {
        assertEquals(0, sheet("Rumantsch").actions.count { it.label.startsWith(CURRENT_CHOICE_MARK) })
    }

    @Test
    fun `it is a sheet with the title and no message`() {
        val spec = sheet("English")
        assertEquals(AlertStyle.Sheet, spec.style)
        assertEquals("Language", spec.title)
        assertNull(spec.message)
    }

    @Test
    fun `a confirmation is a centred alert`() {
        assertEquals(
            AlertStyle.Alert,
            confirmAlertSpec(
                tone = DialogTone.Neutral,
                confirmStyle = PillButtonStyle.Primary,
                title = "t",
                text = "m",
                confirmLabel = "c",
                dismissLabel = "d",
            ).style,
        )
    }
}
