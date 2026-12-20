package ch.stenzel.tim.polleninfo.core.ui.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyle
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertActionStyleDestructive
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyle
import platform.UIKit.UIAlertControllerStyleActionSheet
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIColor
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.popoverPresentationController
import platform.UIKit.UIViewController

/** A native alert on screen: [dismissIfShown] takes it away unless an answer already did. */
internal class PresentedAlert(private val controller: UIAlertController) {
    /** Set once an answer is tapped; later taps and the dismissal on leaving are ignored. */
    var answered = false

    fun dismissIfShown() {
        if (!answered && controller.presentingViewController != null) {
            controller.dismissViewControllerAnimated(true, completion = null)
        }
        answered = true
    }
}

/**
 * Presents [spec] as a `UIAlertController` — an alert, or an action sheet for [AlertStyle.Sheet] —
 * from the top-most view controller presented over [host]. On an iPad, where a sheet is a
 * popover, it points at the centre of that view controller's view, without an arrow; an iPhone shows
 * it from the bottom edge with its Cancel answer. Answers get their [AlertActionRole]'s UIKit style; the alert's view is tinted [tint], which
 * colours the non-destructive answers up to iOS 18 (iOS 26's glass alerts draw them in the label
 * colour whatever the tint; the destructive one stays system red on all). [onAction] gets the
 * tapped answer's index, at most once.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun presentAlert(host: UIViewController, spec: AlertSpec, tint: UIColor, onAction: (Int) -> Unit): PresentedAlert {
    val controller = UIAlertController.alertControllerWithTitle(
        title = spec.title,
        message = spec.message,
        preferredStyle = spec.style.uiStyle(),
    )
    val presented = PresentedAlert(controller)
    spec.actions.forEachIndexed { index, action ->
        controller.addAction(
            UIAlertAction.actionWithTitle(action.label, style = action.role.uiStyle()) { _ ->
                if (!presented.answered) {
                    presented.answered = true
                    onAction(index)
                }
            },
        )
    }
    controller.view.tintColor = tint
    val presenter = topViewController(host)
    // iPad only: there a sheet must be a popover with an anchor. An iPhone given one shows the sheet
    // as a popover at the anchor too (iOS 26), without its Cancel answer.
    val popover = controller.popoverPresentationController
    if (popover != null && UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
        val view = presenter.view
        popover.sourceView = view
        popover.sourceRect = view.bounds.useContents {
            CGRectMake(origin.x + size.width / 2, origin.y + size.height / 2, 0.0, 0.0)
        }
        popover.permittedArrowDirections = 0u
    }
    presenter.presentViewController(controller, animated = true, completion = null)
    return presented
}

/** The view controller on top of [root]: the last one presented over it that is not leaving. */
private fun topViewController(root: UIViewController): UIViewController {
    var top = root
    while (true) {
        val next = top.presentedViewController ?: break
        if (next.isBeingDismissed()) break
        top = next
    }
    return top
}

private fun AlertStyle.uiStyle(): UIAlertControllerStyle = when (this) {
    AlertStyle.Alert -> UIAlertControllerStyleAlert
    AlertStyle.Sheet -> UIAlertControllerStyleActionSheet
}

private fun AlertActionRole.uiStyle(): UIAlertActionStyle = when (this) {
    AlertActionRole.Default -> UIAlertActionStyleDefault
    AlertActionRole.Destructive -> UIAlertActionStyleDestructive
    AlertActionRole.Cancel -> UIAlertActionStyleCancel
}
