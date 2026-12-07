package top.godapp.mytime.timer

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import top.godapp.mytime.R
import top.godapp.mytime.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the timing notification alive while the app is
 * in the background. Elapsed time is derived from [TimerManager] state, so the
 * notification is always accurate even after a process restart.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ticker: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TimerManager.ACTION_STOP) {
            TimerManager.stop()
            stopSelf()
            return START_NOT_STICKY
        }
        ServiceCompat.startForeground(
            this,
            TimerManager.NOTIF_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
        )
        startTicker()
        return START_STICKY
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                delay(1000)
                TimerManager.maybeComplete()
                updateNotification()
            }
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(TimerManager.NOTIF_ID, buildNotification())
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, TimerManager.CHANNEL_ID).apply {
            val st = TimerManager.state.value
            val text = if (st.isFocus) {
                "剩余 ${TimeUtils.formatHMS(st.remainingSec())}"
            } else {
                "已投入 ${TimeUtils.formatHMS(st.elapsedSec())}"
            }
            setContentTitle("${st.skillName} · 专注中")
            setContentText(text)
            setSmallIcon(R.drawable.ic_launcher_foreground)
            setOngoing(true)
            setContentIntent(openAppIntent())
            val stopIntent = Intent(this@TimerService, TimerService::class.java).apply {
                action = TimerManager.ACTION_STOP
            }
            val stopPi = PendingIntent.getService(
                this@TimerService, 0, stopIntent,
                PendingIntent.FLAG_IMMUTABLE
            )
            addAction(android.R.drawable.ic_media_pause, "停止", stopPi)
        }.build()

    private fun openAppIntent(): PendingIntent? {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        return PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE)
    }

    override fun onDestroy() {
        ticker?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
