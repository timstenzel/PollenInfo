package ch.stenzel.tim.polleninfo.core.ui.platform

import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.dialog.DialogTone
import kotlin.test.Test
import kotlin.test.assertEquals

class AlertSpecTest {

    private fun spec(tone: DialogTone, style: PillButtonStyle) = confirmAlertSpec(
        tone = tone,
        confirmStyle = style,
        title = "Log out?",
        text = "Your diary stays in the account.",
        confirmLabel = "Log out",
        dismissLabel = "Cancel",
    )

    @Test
    fun `a neutral question confirms with a default answer and one cancel`() {
        assertEquals(
            listOf(
                AlertAction("Log out", AlertActionRole.Default),
                AlertAction("Cancel", AlertActionRole.Cancel),
            ),
            spec(DialogTone.Neutral, PillButtonStyle.Primary).actions,
        )
    }

    @Test
    fun `a destructive question confirms with a destructive answer and one cancel`() {
        assertEquals(
            listOf(
                AlertAction("Log out", AlertActionRole.Destructive),
                AlertAction("Cancel", AlertActionRole.Cancel),
            ),
            spec(DialogTone.Destructive, PillButtonStyle.Danger).actions,
        )
    }

    @Test
    fun `a neutral question with a danger button confirms destructively`() {
        // Discarding alarm changes: a sage badge, but the changes are lost.
        assertEquals(AlertActionRole.Destructive, spec(DialogTone.Neutral, PillButtonStyle.Danger).actions[0].role)
    }

    @Test
    fun `a destructive tone confirms destructively whatever the button style`() {
        assertEquals(AlertActionRole.Destructive, spec(DialogTone.Destructive, PillButtonStyle.Primary).actions[0].role)
    }

    @Test
    fun `no style other than danger makes a neutral answer destructive`() {
        PillButtonStyle.entries.filter { it != PillButtonStyle.Danger }.forEach { style ->
            assertEquals(AlertActionRole.Default, spec(DialogTone.Neutral, style).actions[0].role, style.name)
        }
    }

    @Test
    fun `title message and labels are passed through`() {
        val alert = spec(DialogTone.Neutral, PillButtonStyle.Primary)
        assertEquals("Log out?", alert.title)
        assertEquals("Your diary stays in the account.", alert.message)
        assertEquals("Log out", alert.actions[CONFIRM_ACTION_INDEX].label)
        assertEquals("Cancel", alert.actions[DISMISS_ACTION_INDEX].label)
    }

    @Test
    fun `exactly one answer is the cancel and it is the dismiss answer`() {
        DialogTone.entries.forEach { tone ->
            val actions = spec(tone, PillButtonStyle.Danger).actions
            assertEquals(2, actions.size)
            assertEquals(listOf(DISMISS_ACTION_INDEX), actions.indices.filter { actions[it].role == AlertActionRole.Cancel })
        }
    }
}
