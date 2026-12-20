package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import platform.UIKit.UIColor

/**
 * The UIKit colour of a Compose colour, for tinting a native control (a time picker, an alert's
 * answers) with a Meadow colour. Taken in sRGB, the space of every theme colour.
 */
internal fun Color.toUIColor(): UIColor {
    val srgb = convert(ColorSpaces.Srgb)
    return UIColor.colorWithRed(
        red = srgb.red.toDouble(),
        green = srgb.green.toDouble(),
        blue = srgb.blue.toDouble(),
        alpha = srgb.alpha.toDouble(),
    )
}
