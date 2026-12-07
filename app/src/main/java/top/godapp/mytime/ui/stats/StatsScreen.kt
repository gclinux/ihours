package top.godapp.mytime.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.ui.components.BarChart
import top.godapp.mytime.ui.components.SkillIcon
import top.godapp.mytime.ui.components.StatCard
import top.godapp.mytime.ui.viewModelWith
import top.godapp.mytime.util.StatsUtils
import top.godapp.mytime.util.TimeUtils
import java.text.SimpleDateFormat
import java.util.Locale

private val labelFmt = SimpleDateFormat("MM/dd", Locale.CHINA)

@Composable
fun StatsScreen(navController: NavHostController?) {
    val vm = viewModelWith<StatsViewModel> { StatsViewModel(it) }
    val summary by vm.summary.collectAsStateWithLifecycle()
    val dailyTotals by vm.dailyTotals.collectAsStateWithLifecycle()
    var range by remember { mutableIntStateOf(30) }

    val series = remember(dailyTotals, range) {
        StatsUtils.buildSeries(dailyTotals, range)
            .map { (day, sec) -> labelFmt.format(day) to (sec / 3600f) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("📊 统计", style = MaterialTheme.typography.headlineSmall)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("⏰ 累计投入", TimeUtils.formatHours(summary.totalSec), Modifier.weight(1f))
            StatCard("📅 今日", TimeUtils.formatHours(summary.todaySec), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("🔥 连续天数", "${summary.streakDays}", Modifier.weight(1f))
            StatCard("✅ 累计打卡", "${summary.activeDays} 天", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("💰 本月金币", "${summary.monthCoins}", Modifier.weight(1f))
            StatCard("🏆 当前金币", "${summary.coins}", Modifier.weight(1f))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📈 每日投入（小时）", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            SegmentedToggle(range) { range = it }
        }

        BarChart(data = series)

        Text("🎯 技能分布", style = MaterialTheme.typography.titleMedium)
        if (summary.breakdown.isEmpty()) {
            Text("暂无数据，快去练习吧～")
        } else {
            summary.breakdown.forEach { swp ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkillIcon(swp.skill, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(swp.skill.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "%.1f h · %d%%".format(swp.totalHours, (swp.progress * 100).toInt()),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedToggle(selected: Int, onSelect: (Int) -> Unit) {
    val options = listOf(7, 30)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        options.forEach { opt ->
            val isSel = opt == selected
            Text(
                text = if (opt == 7) "近7天" else "近30天",
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
