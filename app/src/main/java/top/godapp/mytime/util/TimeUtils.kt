package top.godapp.mytime.util

import java.time.LocalDate
import java.util.Calendar

object TimeUtils {

    /**
     * Convert epoch millis to a local calendar date.
     *
     * Deliberately uses java.util.Calendar instead of
     * `LocalDate.ofInstant(Instant, ZoneId)`: that factory is a hidden platform
     * API on Android 12/13 (it exists in core-oj.jar but is not exposed to apps).
     * It compiles against compileSdk 35 but throws NoSuchMethodError at runtime,
     * which silently broke every date-based view. Calendar uses the same default
     * timezone and is available on every supported API level.
     */
    fun localDateOf(epochMillis: Long): LocalDate {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return LocalDate.of(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Local wall-clock time as "HH:mm", in the device's default timezone. */
    fun localTimeText(epochMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return String.format(
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    /** Format seconds as H:MM:SS (or MM:SS when under an hour). */
    fun formatHMS(sec: Long): String {
        val s = sec.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val secs = s % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, secs)
        else String.format("%02d:%02d", m, secs)
    }

    /** Human readable hours, e.g. "12.5 h" or "30 min". */
    fun formatHours(sec: Long): String {
        val hours = sec / 3600.0
        return if (hours >= 1.0) String.format("%.1f h", hours)
        else String.format("%d min", (sec / 60))
    }

    /** Local midnight epoch for the given epoch millis. */
    fun localDayStart(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun todayStart(): Long = localDayStart(System.currentTimeMillis())
}
