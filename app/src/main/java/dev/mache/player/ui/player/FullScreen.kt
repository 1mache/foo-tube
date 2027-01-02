package dev.mache.player.ui.player

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Whether the player fills the screen, and how to change that.
 *
 * @property isActive true while the phone is in landscape: full screen is nothing more than that.
 * @property toggle enters or leaves full screen.
 */
class FullScreen(val isActive: Boolean, val toggle: () -> Unit)

/**
 * Full screen for the screen that calls this. Turning the phone enters and leaves it; [FullScreen.toggle]
 * asks Android to turn the screen instead, which also works with rotation lock on. Back leaves full
 * screen first. Hides the status and navigation bars meanwhile.
 *
 * When the calling screen closes, the app turns with the phone again and the bars come back.
 *
 * Large screens (600 dp and wider: tablets, unfolded foldables) ignore the request, so the button does
 * nothing there. Turning the device still works.
 *
 * ponytail: after leaving with the button or back, the screen stays in portrait, also when the phone
 * is turned, until the button is pressed or the screen closes. Letting go earlier would flip it
 * straight back, because the phone is still held sideways. Listening for the phone being held upright
 * (OrientationEventListener) fixes that if it gets annoying.
 */
// Lint warns about apps stuck in portrait. This one isn't: closing the screen lets go again.
@SuppressLint("SourceLockedOrientationActivity")
@Composable
fun rememberFullScreen(): FullScreen {
    val activity = LocalActivity.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // True from asking to leave until the screen has turned. Android may refuse to turn it (tablets,
    // split screen). Back must then close the watch screen instead of asking again forever.
    var askedToLeave by remember(isLandscape) { mutableStateOf(false) }

    fun leave() {
        askedToLeave = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    BackHandler(enabled = isLandscape && !askedToLeave, onBack = ::leave)

    DisposableEffect(activity) {
        onDispose {
            // Android also restarts the activity by itself, e.g. when the dark theme switches on. The
            // watch screen comes right back then, and should come back the same way up.
            if (activity?.isChangingConfigurations == false) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    DisposableEffect(activity, isLandscape) {
        val bars = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (isLandscape) {
            // Swiping from the edge shows the bars for a moment, over the player.
            bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { if (isLandscape) bars?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    return FullScreen(
        isActive = isLandscape,
        toggle = {
            // SENSOR: landscape either way up, whichever way the phone is held.
            if (isLandscape) leave() else activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        },
    )
}
