package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import ch.stenzel.tim.polleninfo.core.ui.format.formatTime
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import kotlinx.datetime.LocalTime
import platform.CoreGraphics.CGRectZero
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSDate
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneForSecondsFromGMT
import platform.UIKit.UIAction
import platform.UIKit.UIContentSizeCategoryAccessibilityMedium
import platform.UIKit.UIControlContentHorizontalAlignmentLeading
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UIDatePicker
import platform.UIKit.UIDatePickerMode
import platform.UIKit.UIDatePickerStyle
import platform.UIKit.UIView
import platform.UIKit.UIAccessibilityTraitButton
import platform.UIKit.UIAccessibilityTraitNotEnabled
import platform.UIKit.accessibilityLabel
import platform.UIKit.accessibilityTraits
import platform.UIKit.accessibilityValue
import platform.UIKit.isAccessibilityElement

/**
 * The Meadow frame and [label] around the native compact time pill, which opens the iOS wheel. The
 * picker is fixed to a 24-hour locale and to UTC, so a time of day goes in and comes out unshifted
 * ([toPickerSeconds], [timeOfDayFromPickerSeconds]). VoiceOver reaches the pill as one button, read
 * as [label] and the time ("Report time, 08:00"); the Compose label is hidden from it so it is not
 * read twice.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
@Composable
internal actual fun PlatformTimeField(
    label: String,
    time: LocalTime,
    enabled: Boolean,
    onTimeSelected: (LocalTime) -> Unit,
    modifier: Modifier,
    isError: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val currentOnTimeSelected by rememberUpdatedState(onTimeSelected)
    val fontScale = LocalDensity.current.fontScale
    val picker = remember {
        UIDatePicker().apply {
            datePickerMode = UIDatePickerMode.UIDatePickerModeTime
            preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleCompact
            locale = NSLocale(localeIdentifier = TWENTY_FOUR_HOUR_LOCALE)
            timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)
            // The pill grows with the text size, but no further than half a phone's width allows:
            // the window's two fields stand side by side.
            maximumContentSizeCategory = UIContentSizeCategoryAccessibilityMedium
            // Under the label, as the Android field's value; the pill otherwise sits at the end.
            contentHorizontalAlignment = UIControlContentHorizontalAlignmentLeading
            addAction(
                UIAction.actionWithHandler { _ ->
                    currentOnTimeSelected(timeOfDayFromPickerSeconds(date.timeIntervalSince1970))
                },
                forControlEvents = UIControlEventValueChanged,
            )
        }
    }
    // The pill's own size, which grows with the text size; measured again when that changes.
    val (width, height) = remember(picker, fontScale) {
        picker.sizeThatFits(CGSizeMake(0.0, 0.0)).useContents { width to height }
    }
    // The view VoiceOver sees: one element in the app's language over the pill, whose own button
    // the system reads as "Time Picker". A double tap lands on the pill and opens the wheel. Its
    // background is the field's: UIKit views sit behind Compose's canvas, in a cut-out that would
    // otherwise show the window's own colour around the pill.
    val holder = remember(picker) { PickerHolder(picker) }
    val tint = colors.primary.toUIColor()
    val background = colors.surfaceContainerLowest.toUIColor()

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isError) 1.5.dp else 1.dp,
            color = if (isError) colors.error else colors.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) colors.error else colors.onSurfaceVariant,
                // The pill carries the label for VoiceOver.
                modifier = Modifier.clearAndSetSemantics {},
            )
            UIKitView(
                factory = { holder },
                modifier = Modifier.size(width.dp, height.dp),
                update = {
                    it.backgroundColor = background
                    val seconds = time.toPickerSeconds()
                    if (picker.date.timeIntervalSince1970 != seconds) {
                        picker.date = NSDate.dateWithTimeIntervalSince1970(seconds)
                    }
                    picker.enabled = enabled
                    picker.tintColor = tint
                    it.accessibilityLabel = label
                    it.accessibilityValue = formatTime(time)
                    it.accessibilityTraits = if (enabled) {
                        UIAccessibilityTraitButton
                    } else {
                        UIAccessibilityTraitButton or UIAccessibilityTraitNotEnabled
                    }
                },
                properties = UIKitInteropProperties(isNativeAccessibilityEnabled = true),
            )
        }
    }
}

/** The view Compose places: [picker] filling it, and itself the one element VoiceOver sees. */
@OptIn(ExperimentalForeignApi::class)
private class PickerHolder(private val picker: UIDatePicker) : UIView(frame = CGRectZero.readValue()) {
    init {
        addSubview(picker)
        isAccessibilityElement = true
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        picker.setFrame(bounds)
    }
}

/** A locale whose times are always 24-hour, whatever the phone's own setting. */
private const val TWENTY_FOUR_HOUR_LOCALE = "de_CH"
