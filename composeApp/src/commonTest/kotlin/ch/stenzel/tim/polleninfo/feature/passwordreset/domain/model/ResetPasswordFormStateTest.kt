package ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ResetPasswordFormStateTest {

    @Test
    fun `starts on the email step with no address`() {
        val form = ResetPasswordFormState()

        assertEquals(ResetStep.EMAIL, form.step)
        assertEquals("", form.email)
        assertFalse(form.canSendCode)
    }

    @Test
    fun `a code can be sent for a plausible address only`() {
        listOf("tim@example.com", "  tim@example.com ", "a@b").forEach {
            assertTrue(ResetPasswordFormState(email = it).canSendCode, it)
        }
        listOf("", "tim", "tim@", "@example.com", "a@b@c", "a".repeat(243) + "@example.com").forEach {
            assertFalse(ResetPasswordFormState(email = it).canSendCode, it)
        }
    }

    @Test
    fun `an address of 254 characters is plausible and one of 255 is not`() {
        val domain = "@example.com"
        assertTrue(ResetPasswordFormState(email = "a".repeat(254 - domain.length) + domain).canSendCode)
        assertFalse(ResetPasswordFormState(email = "a".repeat(255 - domain.length) + domain).canSendCode)
    }

    @Test
    fun `once sent the form is on the code step and cannot send again from there`() {
        val sent = ResetPasswordFormState(email = "tim@example.com").codeSent()

        assertEquals(ResetStep.CODE, sent.step)
        assertEquals("tim@example.com", sent.email)
        assertFalse(sent.canSendCode)
    }

    @Test
    fun `toString prints the step and not the email`() {
        val text = ResetPasswordFormState(email = "tim@example.com").toString()

        assertTrue("EMAIL" in text)
        assertFalse("tim" in text)
    }
}
