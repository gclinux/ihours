package top.godapp.mytime.ui.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.IHoursApplication
import top.godapp.mytime.data.Skill
import top.godapp.mytime.timer.TimerManager
import top.godapp.mytime.timer.TimerStatus
import top.godapp.mytime.ui.components.rememberTick
import top.godapp.mytime.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TimerScreen(navController: NavHostController, skillId: Long) {
    val timerState by TimerManager.state.collectAsStateWithLifecycle()
    val tick = rememberTick()

    var skill by remember { mutableStateOf<Skill?>(null) }
    LaunchedEffect(skillId) {
        val app = navController.context.applicationContext as IHoursApplication
        skill = withContext(Dispatchers.IO) { app.repository.getSkill(skillId) }
    }
    LaunchedEffect(Unit) {
        if (timerState.status != TimerStatus.IDLE) TimerManager.ensureService()
    }

    val runningForOther = timerState.status != TimerStatus.IDLE &&
        timerState.status != TimerStatus.COMPLETED && timerState.skillId != skillId
    val st = timerState
    tick

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (runningForOther) {
                Text("⏱️ 正在为「${st.skillName}」计时中", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                Button(onClick = {
                    navController.navigate("timer/${st.skillId}") {
                        popUpTo("timer/$skillId") { inclusive = true }
                    }
                }) { Text("去看看") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { TimerManager.stop() }) { Text("停止当前计时") }
            } else if (st.status == TimerStatus.COMPLETED) {
                // Focus countdown finished.
                Text("🎉 专注完成！", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                Text(
                    "「${st.skillName}」已记录 ${(st.focusTargetSec ?: 0) / 60} 分钟，太棒了！",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(32.dp))
                Button(onClick = {
                    TimerManager.reset()
                    navController.popBackStack()
                }) { Text("返回") }
            } else {
                Text(skill?.name ?: "", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Text(
                    if (st.isFocus) "🧘 专注倒计时" else "⏰ 已投入时间",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                val display = if (st.isFocus) st.remainingSec() else st.elapsedSec()
                Text(
                    TimeUtils.formatHMS(display),
                    style = MaterialTheme.typography.displayLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(32.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    when (st.status) {
                        TimerStatus.IDLE -> {
                            Button(onClick = { skill?.let { TimerManager.start(it) } }) {
                                Icon(Icons.Default.PlayArrow, null)
                                Spacer(Modifier.width(8.dp))
                                Text("▶ 开始")
                            }
                        }
                        TimerStatus.RUNNING -> {
                            OutlinedButton(onClick = { TimerManager.pause() }) {
                                Icon(Icons.Default.Pause, null)
                                Spacer(Modifier.width(8.dp))
                                Text("⏸ 暂停")
                            }
                            Button(onClick = {
                                TimerManager.stop()
                                navController.popBackStack()
                            }) {
                                Icon(Icons.Default.Stop, null)
                                Spacer(Modifier.width(8.dp))
                                Text("⏹ 结束")
                            }
                        }
                        TimerStatus.PAUSED -> {
                            Button(onClick = { TimerManager.resume() }) {
                                Icon(Icons.Default.PlayArrow, null)
                                Spacer(Modifier.width(8.dp))
                                Text("▶ 继续")
                            }
                            OutlinedButton(onClick = {
                                TimerManager.stop()
                                navController.popBackStack()
                            }) {
                                Icon(Icons.Default.Stop, null)
                                Spacer(Modifier.width(8.dp))
                                Text("⏹ 结束")
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}
