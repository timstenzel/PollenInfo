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

    /** On the code step with a valid code and a matching valid password — each test changes one thing. */
    private val ready = ResetPasswordFormState(email = "tim@example.com").codeSent()
        .withCode("123456").withPassword("12345678").withConfirmation("12345678")

    @Test
    fun `a complete code and a valid matching password can be reset`() {
        assertTrue(ready.canReset)
    }

    @Test
    fun `nothing can be reset from the email step`() {
        assertFalse(ready.copy(step = ResetStep.EMAIL).canReset)
    }

    @Test
    fun `a code of six digits is complete and five or seven digits are not`() {
        assertTrue(ready.withCode("000000").isCodeComplete)
        assertFalse(ready.withCode("12345").canReset)
        assertFalse(ready.withCode("1234567").canReset)
        assertFalse(ready.withCode("").canReset)
    }

    @Test
    fun `a code with anything but ASCII digits is not complete`() {
        listOf("12345a", "12 345", " 12345", "١٢٣٤٥٦", "12345.").forEach {
            assertFalse(ready.withCode(it).isCodeComplete, it)
            assertFalse(ready.withCode(it).canReset, it)
        }
    }

    @Test
    fun `a password of 8 characters is long enough and one of 7 is not`() {
        assertTrue(ready.withPassword("1234567").withConfirmation("1234567").passwordTooShort)
        assertFalse(ready.withPassword("1234567").withConfirmation("1234567").canReset)
        assertFalse(ready.passwordTooShort)
    }

    @Test
    fun `a password of 128 characters is short enough and one of 129 is not`() {
        val max = "x".repeat(128)
        val over = "x".repeat(129)
        assertTrue(ready.withPassword(max).withConfirmation(max).canReset)
        assertTrue(ready.withPassword(over).withConfirmation(over).passwordTooLong)
        assertFalse(ready.withPassword(over).withConfirmation(over).canReset)
    }

    @Test
    fun `an emoji counts as one character of the password`() {
        val sevenAndEmoji = "1234567\uD83C\uDF3C"
        assertFalse(ready.withPassword(sevenAndEmoji).passwordTooShort)
        assertTrue(ready.withPassword("123456\uD83C\uDF3C").passwordTooShort)
    }

    @Test
    fun `a different confirmation is a mismatch and an empty one is not shown as one`() {
        assertTrue(ready.withConfirmation("12345679").passwordsMismatch)
        assertFalse(ready.withConfirmation("12345679").canReset)
        assertFalse(ready.withConfirmation("").passwordsMismatch)
        assertFalse(ready.withConfirmation("").canReset)
    }

    @Test
    fun `toString prints neither the code nor a password`() {
        val text = ready.toString()

        assertFalse("123456" in text)
        assertFalse("12345678" in text)
    }
}
