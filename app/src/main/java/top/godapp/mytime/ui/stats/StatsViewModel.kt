package top.godapp.mytime.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import top.godapp.mytime.data.AppRepository
import top.godapp.mytime.ui.model.SkillWithProgress
import top.godapp.mytime.util.StatsUtils
import top.godapp.mytime.util.TimeUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsSummary(
    val totalSec: Long = 0,
    val streakDays: Int = 0,
    val activeDays: Int = 0,
    val todaySec: Long = 0,
    val monthCoins: Int = 0,
    val coins: Int = 0,
    val breakdown: List<SkillWithProgress> = emptyList()
)

class StatsViewModel(private val repo: AppRepository) : ViewModel() {

    val summary: StateFlow<StatsSummary> = combine(
        repo.dailyTotals(),
        repo.totalsPerSkill(),
        repo.skills(),
        repo.coinState
    ) { daily, totals, skills, coins ->
        val totalSec = totals.sumOf { it.totalSec }
        val streak = StatsUtils.streakDays(daily)
        val activeDays = daily.count { it.totalSec > 0 }
        val todayKey = TimeUtils.todayStart()
        val todaySec = daily.firstOrNull { TimeUtils.localDayStart(it.dayStart) == todayKey }?.totalSec ?: 0L
        val map = totals.associate { it.skillId to it.totalSec }
        val breakdown = skills.map { SkillWithProgress(it, map[it.id] ?: 0L) }
            .sortedByDescending { it.totalSec }
        StatsSummary(
            totalSec = totalSec,
            streakDays = streak,
            activeDays = activeDays,
            todaySec = todaySec,
            monthCoins = coins.monthEarned,
            coins = coins.coins,
            breakdown = breakdown
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsSummary())

    val dailyTotals = repo.dailyTotals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
