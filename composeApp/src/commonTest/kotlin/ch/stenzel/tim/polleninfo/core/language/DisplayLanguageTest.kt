package ch.stenzel.tim.polleninfo.core.language

import kotlin.test.Test
import kotlin.test.assertEquals

class DisplayLanguageTest {

    private val languages = FakeLanguageRepository()

    private fun tagWith(device: String?) = AppDisplayLanguage(languages) { device }.tag

    @Test
    fun `a chosen language is shown whatever the device language`() {
        mapOf(AppLanguage.EN to "en", AppLanguage.DE to "de", AppLanguage.FR to "fr", AppLanguage.IT to "it")
            .forEach { (language, tag) ->
                languages.current = language
                assertEquals(tag, tagWith("it"), language.name)
                assertEquals(tag, tagWith("es"), language.name)
            }
    }

    @Test
    fun `the system setting shows the device language when the app has it`() {
        languages.current = AppLanguage.SYSTEM

        assertEquals("de", tagWith("de"))
        assertEquals("fr", tagWith("fr"))
        assertEquals("it", tagWith("it"))
        assertEquals("en", tagWith("en"))
        assertEquals("de", tagWith("de-CH"))
    }

    @Test
    fun `the system setting shows English for any other device language`() {
        languages.current = AppLanguage.SYSTEM

        listOf("es", "pt-BR", "rm", "", null).forEach { assertEquals("en", tagWith(it), "$it") }
    }
}
