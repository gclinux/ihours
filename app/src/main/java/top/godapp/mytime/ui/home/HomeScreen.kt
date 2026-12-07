package top.godapp.mytime.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.timer.TimerManager
import top.godapp.mytime.timer.TimerStatus
import top.godapp.mytime.ui.components.SkillCard
import top.godapp.mytime.ui.components.StatCard
import top.godapp.mytime.ui.components.rememberTick
import top.godapp.mytime.ui.viewModelWith
import top.godapp.mytime.util.TimeUtils

@Composable
fun HomeScreen(navController: NavHostController) {
    val vm = viewModelWith<HomeViewModel> { HomeViewModel(it) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val timerState by TimerManager.state.collectAsStateWithLifecycle()
    val tick = rememberTick()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🌈 时间投资计划", style = MaterialTheme.typography.headlineSmall)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("⏰ 累计投入", TimeUtils.formatHours(state.totalSec), Modifier.weight(1f))
            StatCard("📅 今日", TimeUtils.formatHours(state.todaySec), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("🔥 连续天数", "${state.streakDays}", Modifier.weight(1f))
            StatCard("✅ 累计打卡", "${state.activeDays} 天", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("💰 本月金币", "${state.monthCoins}", Modifier.weight(1f))
            StatCard("🏆 当前金币", "${state.coins}", Modifier.weight(1f))
        }

        if (timerState.status != TimerStatus.IDLE) {
            val elapsed = timerState.elapsedSec()
            tick
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                onClick = { navController.navigate("timer/${timerState.skillId}") }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("⏱️ 正在为「${timerState.skillName}」计时", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(TimeUtils.formatHMS(elapsed), style = MaterialTheme.typography.bodyLarge)
                    }
                    Text("继续 →", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Text("🎨 我的技能", style = MaterialTheme.typography.titleMedium)

        if (state.skills.isEmpty()) {
            Text("还没有技能哦～去「技能」页添加你的第一个目标吧！🎯")
        } else {
            state.skills.forEach { swp ->
                SkillCard(
                    skill = swp.skill,
                    totalSec = swp.totalSec,
                    todaySec = state.todaySecBySkill[swp.skill.id] ?: swp.todaySec,
                    onClick = { navController.navigate("skill/${swp.skill.id}") }
                )
            }
        }
    }
}
