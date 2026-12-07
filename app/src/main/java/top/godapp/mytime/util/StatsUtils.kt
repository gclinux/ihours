package top.godapp.mytime.util

import top.godapp.mytime.data.DailyTotal
import java.util.Calendar

object StatsUtils {

    /** The last [n] local-day-start epochs, oldest first, ending today. */
    fun lastNDays(n: Int): List<Long> {
        val today = TimeUtils.todayStart()
        return (0 until n).map { today - it * 86_400_000L }.reversed()
    }

    /**
     * Map UTC-midnight daily totals into local-day buckets and return a series
     * of [n] (dayStart, totalSec) pairs for the last [n] days.
     */
    fun buildSeries(totals: List<DailyTotal>, n: Int): List<Pair<Long, Long>> {
        val map = totals.associateBy(
            keySelector = { TimeUtils.localDayStart(it.dayStart) },
            valueTransform = { it.totalSec }
        )
        return lastNDays(n).map { day -> day to (map[day] ?: 0L) }
    }

    /** Consecutive days (ending today or yesterday) that have any investment. */
    fun streakDays(totals: List<DailyTotal>): Int {
        val days = totals.map { TimeUtils.localDayStart(it.dayStart) }.toSet()
        var cursor = TimeUtils.todayStart()
        if (cursor !in days) cursor -= 86_400_000L // allow starting from yesterday
        var streak = 0
        while (cursor in days) {
            streak++
            cursor -= 86_400_000L
        }
        return streak
    }
}
