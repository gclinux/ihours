package top.godapp.mytime.ui.home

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

data class HomeUiState(
    val skills: List<SkillWithProgress> = emptyList(),
    val totalSec: Long = 0,
    val todaySec: Long = 0,
    val streakDays: Int = 0,
    val activeDays: Int = 0,
    /** 本月获得金币（整数）。 */
    val monthCoins: Int = 0,
    /** 目前金币余额（整数）。 */
    val coins: Int = 0,
    /** 今日每个技能已投入的秒数，用于技能卡片显示剩余目标时间。 */
    val todaySecBySkill: Map<Long, Long> = emptyMap(),
    val isLoading: Boolean = true
)

class HomeViewModel(private val repo: AppRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repo.skills(),
        repo.totalsPerSkill(),
        repo.dailyTotals(),
        repo.coinState,
        repo.todayTotalsPerSkill()
    ) { skills, totals, daily, coins, todayBySkill ->
        val map = totals.associate { it.skillId to it.totalSec }
        val todayMap = todayBySkill.associate { it.skillId to it.totalSec }
        val list = skills.map {
            SkillWithProgress(it, map[it.id] ?: 0L, todayMap[it.id] ?: 0L)
        }
        val totalSec = totals.sumOf { it.totalSec }
        val todayKey = TimeUtils.todayStart()
        val todaySec = daily.firstOrNull { TimeUtils.localDayStart(it.dayStart) == todayKey }?.totalSec ?: 0L
        val streak = StatsUtils.streakDays(daily)
        val activeDays = daily.count { it.totalSec > 0 }
        HomeUiState(
            skills = list,
            totalSec = totalSec,
            todaySec = todaySec,
            streakDays = streak,
            activeDays = activeDays,
            monthCoins = coins.monthEarned,
            coins = coins.coins,
            todaySecBySkill = todayMap,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
