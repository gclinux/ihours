package top.godapp.mytime.timer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import top.godapp.mytime.data.AppRepository
import top.godapp.mytime.data.Session
import top.godapp.mytime.data.Skill
import top.godapp.mytime.timer.RingtonePlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Application-scoped singleton that owns the current timing session.
 *
 * State survives process death because the active segment's start timestamp is
 * persisted to SharedPreferences; elapsed time is always derived from it, so a
 * killed foreground service loses nothing but the live notification.
 */
object TimerManager {

    const val CHANNEL_ID = "ihours_timer"
    const val NOTIF_ID = 1001
    const val ACTION_STOP = "top.godapp.mytime.timer.STOP"

    private lateinit var appContext: Context
    private lateinit var repo: AppRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state

    private var serviceStarted = false

    fun init(context: Context, repository: AppRepository) {
        appContext = context.applicationContext
        repo = repository
        createChannel()
        restore()
    }

    private fun prefs() = appContext.getSharedPreferences("ihours_timer", Context.MODE_PRIVATE)

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "计时通知",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "iHours 专注计时进行中" }
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun restore() {
        val p = prefs()
        val statusOrdinal = p.getInt("status", TimerStatus.IDLE.ordinal)
        val status = TimerStatus.entries.getOrElse(statusOrdinal) { TimerStatus.IDLE }
        if (status == TimerStatus.IDLE) return
        _state.value = TimerState(
            status = status,
            skillId = p.getLong("skillId", 0),
            skillName = p.getString("skillName", "") ?: "",
            accumulatedSec = p.getLong("accumulatedSec", 0),
            segmentStart = p.getLong("segmentStart", 0)
        )
        // Do NOT auto-start the service here (app may be in background at launch).
        // The Timer screen will call ensureService() once the app is foreground.
    }

    private fun persist() {
        val s = _state.value
        prefs().edit().apply {
            putInt("status", s.status.ordinal)
            putLong("skillId", s.skillId)
            putString("skillName", s.skillName)
            putLong("accumulatedSec", s.accumulatedSec)
            putLong("segmentStart", s.segmentStart)
            apply()
        }
    }

    fun ensureService() {
        if (_state.value.status != TimerStatus.IDLE && !serviceStarted) {
            serviceStarted = true
            appContext.startForegroundService(Intent(appContext, TimerService::class.java))
        }
    }

    fun start(skill: Skill) {
        _state.value = TimerState(
            status = TimerStatus.RUNNING,
            skillId = skill.id,
            skillName = skill.name,
            accumulatedSec = 0,
            segmentStart = System.currentTimeMillis(),
            focusTargetSec = null
        )
        persist()
        ensureService()
    }

    /** Start a focus (countdown) timer for the given skill, targeting [minutes] minutes. */
    fun startFocus(skill: Skill, minutes: Int) {
        val target = (minutes.coerceAtLeast(1) * 60).toLong()
        _state.value = TimerState(
            status = TimerStatus.RUNNING,
            skillId = skill.id,
            skillName = skill.name,
            accumulatedSec = 0,
            segmentStart = System.currentTimeMillis(),
            focusTargetSec = target
        )
        persist()
        ensureService()
    }

    fun pause() {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return
        val acc = s.accumulatedSec + (System.currentTimeMillis() - s.segmentStart) / 1000
        _state.value = s.copy(status = TimerStatus.PAUSED, accumulatedSec = acc, segmentStart = 0)
        persist()
    }

    fun resume() {
        val s = _state.value
        if (s.status != TimerStatus.PAUSED) return
        _state.value = s.copy(status = TimerStatus.RUNNING, segmentStart = System.currentTimeMillis())
        persist()
    }

    /** Stop the timer, persist the session, and tear down the service. Returns nothing. */
    fun stop() {
        val s = _state.value
        if (s.status == TimerStatus.IDLE || s.status == TimerStatus.COMPLETED) return
        val session = buildSession(s)
        if (session != null) {
            scope.launch(Dispatchers.IO) { repo.addSession(session) }
        }
        _state.value = TimerState()
        prefs().edit().clear().apply()
        stopService()
    }

    /**
     * If a running focus timer has reached its target, finish it: save the session
     * (duration = the full focus target), play the system ringtone, and move to the
     * COMPLETED state so the UI can show the result. Called every second by the service.
     */
    fun maybeComplete() {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING || s.focusTargetSec == null) return
        if (s.elapsedSec() >= s.focusTargetSec) {
            complete()
        }
    }

    private fun complete() {
        val s = _state.value
        val target = s.focusTargetSec ?: return
        val now = System.currentTimeMillis()
        val session = Session(
            skillId = s.skillId,
            startEpoch = s.segmentStart,
            endEpoch = now,
            durationSec = target
        )
        scope.launch(Dispatchers.IO) {
            repo.addSession(session)
        }
        // Show COMPLETED in memory (so the screen can display it), but don't persist it:
        // a fresh launch should start clean.
        _state.value = TimerState(
            status = TimerStatus.COMPLETED,
            skillId = s.skillId,
            skillName = s.skillName,
            focusTargetSec = target
        )
        prefs().edit().clear().apply()
        RingtonePlayer.play(appContext)
        stopService()
    }

    /** Dismiss the COMPLETED screen state and return to idle. */
    fun reset() {
        RingtonePlayer.stop()
        _state.value = TimerState()
        prefs().edit().clear().apply()
        stopService()
    }

    private fun buildSession(s: TimerState): Session? {
        val now = System.currentTimeMillis()
        val totalSec = s.elapsedSec(now)
        if (totalSec <= 0) return null
        val startEpoch = if (s.status == TimerStatus.RUNNING) s.segmentStart else now - totalSec * 1000
        return Session(
            skillId = s.skillId,
            startEpoch = startEpoch,
            endEpoch = now,
            durationSec = totalSec
        )
    }

    private fun stopService() {
        if (serviceStarted) {
            serviceStarted = false
            appContext.stopService(Intent(appContext, TimerService::class.java))
        }
    }
}
