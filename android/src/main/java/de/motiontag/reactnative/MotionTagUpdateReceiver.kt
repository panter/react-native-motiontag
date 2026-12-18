package de.motiontag.reactnative

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import de.motiontag.tracker.MotionTag

/**
 * Restarts tracking after an app update. The SDK registers its wake-up geofence again when the
 * updated app starts, but Google Play services can remove the app's geofences a moment later,
 * when it handles the package change. A stationary phone then never wakes the SDK, while
 * [MotionTag.isTrackingActive] still says true. Stopping and starting again records at once and
 * lets the SDK set up a fresh geofence when it next goes to standby.
 */
class MotionTagUpdateReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
    val result = goAsync()
    // ponytail: a fixed wait for Play services to finish its cleanup (well under a second in tests);
    // Android lets this broadcast start a foreground service for about 20 s, so the wait stays far below.
    Handler(Looper.getMainLooper()).postDelayed({
      try {
        val motionTag = MotionTag.getInstance()
        if (motionTag.isTrackingActive) {
          motionTag.stop()
          motionTag.start()
        }
      } finally {
        result.finish()
      }
    }, RESTART_DELAY_MS)
  }

  private companion object {
    const val RESTART_DELAY_MS = 5_000L
  }
}
