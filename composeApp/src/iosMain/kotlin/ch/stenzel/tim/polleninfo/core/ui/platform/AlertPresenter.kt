package ch.stenzel.tim.polleninfo.core.ui.platform

import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyle
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertActionStyleDestructive
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIColor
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
 * Presents [spec] as a `UIAlertController` alert from the top-most view controller presented over
 * [host]. Answers get their [AlertActionRole]'s UIKit style; the alert's view is tinted [tint], which
 * colours the non-destructive answers up to iOS 18 (iOS 26's glass alerts draw them in the label
 * colour whatever the tint; the destructive one stays system red on all). [onAction] gets the
 * tapped answer's index, at most once.
 */
internal fun presentAlert(host: UIViewController, spec: AlertSpec, tint: UIColor, onAction: (Int) -> Unit): PresentedAlert {
    val controller = UIAlertController.alertControllerWithTitle(
        title = spec.title,
        message = spec.message,
        preferredStyle = UIAlertControllerStyleAlert,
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
    topViewController(host).presentViewController(controller, animated = true, completion = null)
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

private fun AlertActionRole.uiStyle(): UIAlertActionStyle = when (this) {
    AlertActionRole.Default -> UIAlertActionStyleDefault
    AlertActionRole.Destructive -> UIAlertActionStyleDestructive
    AlertActionRole.Cancel -> UIAlertActionStyleCancel
}
