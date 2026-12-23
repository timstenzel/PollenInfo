package ch.stenzel.tim.polleninfo.core.console

import platform.Foundation.NSLog

/**
 * Writes [message] to the device console through `NSLog`, as its format with no arguments.
 *
 * Never pass a Kotlin value to `NSLog`'s variadic arguments: a Kotlin `String` is not an
 * Objective-C object, so `%@` reads garbage and the app crashes (`EXC_BAD_ACCESS`, issue #71). Build
 * the text in Kotlin instead; every `%` in it is doubled so `NSLog` prints it as it is.
 */
internal fun writeToConsole(message: String) {
    NSLog(message.replace("%", "%%"))
}
