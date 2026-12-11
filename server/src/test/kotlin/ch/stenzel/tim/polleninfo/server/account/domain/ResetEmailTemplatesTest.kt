package ch.stenzel.tim.polleninfo.server.account.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ResetEmailTemplatesTest {

    private val templates = ResetEmailTemplates()
    private val code = "048213"

    @Test
    fun `each language renders the code in subject and body with 15 minutes and no link or placeholder`() {
        listOf("en", "de", "fr", "it").forEach { language ->
            val message = templates.render(language, code)

            assertTrue(code in message.subject, language)
            assertTrue(code in message.body, language)
            assertTrue("15" in message.body, language)
            listOf(message.subject, message.body).forEach { text ->
                listOf("http", "www", "://", "{", "}").forEach { forbidden ->
                    assertFalse(forbidden in text, "$language contains $forbidden")
                }
            }
        }
    }

    @Test
    fun `the four languages are four different texts`() {
        val bodies = listOf("en", "de", "fr", "it").map { templates.render(it, code).body }

        assertEquals(4, bodies.toSet().size)
    }

    @Test
    fun `each text says it can be ignored in its language`() {
        mapOf("en" to "ignore", "de" to "ignorieren", "fr" to "ignorez", "it" to "ignorare").forEach { (language, word) ->
            assertTrue(word in templates.render(language, code).body, language)
        }
    }

    @Test
    fun `a missing blank or unknown language renders English`() {
        val english = templates.render("en", code)

        listOf(null, "", "  ", "es", "pt-BR", "english").forEach { language ->
            assertEquals(english, templates.render(language, code), "$language")
        }
    }

    @Test
    fun `the language is matched ignoring case and surrounding space`() {
        assertEquals(templates.render("de", code), templates.render(" DE ", code))
        assertNotEquals(templates.render("en", code), templates.render("De", code))
    }

    @Test
    fun `German never uses sharp s and French puts a narrow no-break space before a colon`() {
        val german = templates.render("de", code)
        assertFalse("ß" in german.subject + german.body)
        val french = templates.render("fr", code)
        assertFalse(" :" in french.subject + french.body)
        assertTrue("\u202F:" in french.subject)
    }
}
