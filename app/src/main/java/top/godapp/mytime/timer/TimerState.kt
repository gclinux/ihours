package top.godapp.mytime.timer

enum class TimerStatus { IDLE, RUNNING, PAUSED, COMPLETED }

data class TimerState(
    val status: TimerStatus = TimerStatus.IDLE,
    val skillId: Long = 0,
    val skillName: String = "",
    /** Seconds accumulated before the current running segment (from previous pauses). */
    val accumulatedSec: Long = 0,
    /** Epoch millis when the current running segment began; 0 when not running. */
    val segmentStart: Long = 0,
    /**
     * When non-null the timer is in "专注" (focus countdown) mode and counts down
     * from this many seconds. When null it is an open-ended elapsed timer.
     */
    val focusTargetSec: Long? = null
) {
    val isFocus: Boolean get() = focusTargetSec != null

    /** Total invested seconds at this moment (live). */
    fun elapsedSec(now: Long = System.currentTimeMillis()): Long =
        if (status == TimerStatus.RUNNING) {
            accumulatedSec + (now - segmentStart) / 1000
        } else {
            accumulatedSec
        }

    /** Seconds remaining in focus mode (0 when not focus or already finished). */
    fun remainingSec(now: Long = System.currentTimeMillis()): Long {
        val target = focusTargetSec ?: return 0
        return (target - elapsedSec(now)).coerceAtLeast(0)
    }
}
