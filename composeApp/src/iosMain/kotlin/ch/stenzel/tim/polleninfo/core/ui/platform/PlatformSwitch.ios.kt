package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** UISwitch's measures: a 51×31 pt track and a 27 pt thumb, 2 pt from the track's edge. */
private val TrackWidth = 51.dp
private val TrackHeight = 31.dp
private val ThumbInset = 2.dp
private val ThumbSize = TrackHeight - ThumbInset * 2
private val ThumbTravel = TrackWidth - ThumbSize - ThumbInset * 2
private val ThumbElevation = 3.dp

/** iOS draws the thumb white in light and dark mode alike. */
private val ThumbColor = Color.White

@Composable
internal actual fun PlatformSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val track by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surfaceContainerHighest,
        label = "switch track",
    )
    // `offset` follows the layout direction, so the thumb's "on" end mirrors in a right-to-left layout.
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) ThumbTravel else 0.dp,
        label = "switch thumb",
    )
    val toggle = if (onCheckedChange != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                // No ripple: an iOS switch answers with its thumb alone.
                interactionSource = null,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
    } else {
        Modifier
    }
    Box(modifier.then(toggle), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(TrackWidth, TrackHeight)
                .background(track, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .padding(start = ThumbInset)
                    .offset(x = thumbOffset)
                    .size(ThumbSize)
                    .shadow(ThumbElevation, CircleShape)
                    .background(ThumbColor, CircleShape),
            )
        }
    }
}
