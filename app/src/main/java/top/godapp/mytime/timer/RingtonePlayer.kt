package top.godapp.mytime.timer

import android.annotation.SuppressLint
import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper

/**
 * Plays the system alarm/notification sound once (looping briefly) so the user is
 * alerted when a focus countdown finishes. Stops itself after a few seconds.
 */
object RingtonePlayer {

    private var ringtone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())

    @SuppressLint("MissingPermission")
    fun play(context: Context) {
        stop()
        val uri = pickUri(context) ?: return
        ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
            isLooping = true
            play()
        }
        // Auto-stop after 10s so it never rings forever.
        handler.postDelayed({ stop() }, 10_000)
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        ringtone = null
    }

    private fun pickUri(context: Context): Uri? {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getActualDefaultRingtoneUri(
                context, RingtoneManager.TYPE_ALARM
            )
    }
}
