package top.godapp.mytime.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import top.godapp.mytime.data.AppRepository
import top.godapp.mytime.data.CoinState

class CoinSettingsViewModel(private val repo: AppRepository) : ViewModel() {

    val coinState: StateFlow<CoinState> = repo.coinState

    /** 是否设置了补录密码（决定是否展示密码门）。 */
    fun hasPassword(): Boolean = repo.getRecordPassword() != null

    fun verifyPassword(input: String): Boolean = repo.verifyRecordPassword(input)

    /** 保存达标奖励金币数；每日目标时长是各技能自己的属性，在技能编辑页设置。 */
    fun setDailyGoalReward(reward: Int) = viewModelScope.launch {
        repo.setDailyGoalReward(reward)
    }

    /** 使用金币；余额不足返回 false。 */
    fun useCoins(amount: Int): Boolean = repo.useCoins(amount)

    /** 一键奖励，返回实际增加的金币数。 */
    fun rewardCoins(): Int = repo.rewardCoins()
}
