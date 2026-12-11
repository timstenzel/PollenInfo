package ch.stenzel.tim.polleninfo.core.language

/**
 * The language the app's text is shown in, as one of [AppLanguage]'s tags (`en`, `de`, `fr`, `it`)
 * — what the backend writes an email in. Unlike [LanguageRepository.current], never "system".
 */
interface DisplayLanguage {
    val tag: String
}

/**
 * The device's own language (BCP 47 tag or its primary subtag), whatever the app is set to.
 * Platform-bound (`platformModule`), logic-free and checked by hand; tests pass a lambda.
 */
fun interface DeviceLanguage {
    fun tag(): String?
}

/**
 * [languages]' choice, or for [AppLanguage.SYSTEM] the device's language when the app has it —
 * German, French or Italian — else English, exactly as resource fallback picks the app's text.
 */
class AppDisplayLanguage(
    private val languages: LanguageRepository,
    private val deviceLanguage: DeviceLanguage,
) : DisplayLanguage {

    override val tag: String
        get() = languages.current.tag
            ?: AppLanguage.fromTag(deviceLanguage.tag()).tag
            ?: FALLBACK

    private companion object {
        /** The language of `values/`, the resources' default. */
        val FALLBACK = checkNotNull(AppLanguage.EN.tag)
    }
}
