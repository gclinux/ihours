package top.godapp.mytime.ui.skilldetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.data.Session
import top.godapp.mytime.timer.TimerManager
import top.godapp.mytime.ui.components.SkillIcon
import top.godapp.mytime.ui.model.SkillWithProgress
import top.godapp.mytime.ui.viewModelWith
import top.godapp.mytime.util.TimeUtils
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.CHINA)

private val WEEK_HEADERS = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun SkillDetailScreen(navController: NavHostController, skillId: Long) {
    val vm = viewModelWith<SkillDetailViewModel> { SkillDetailViewModel(it, skillId) }
    val skill by vm.skill.collectAsStateWithLifecycle()
    val totalSec by vm.totalSec.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()

    // A focus / stopwatch session is written by TimerManager while this screen is
    // in the back stack. Refresh whenever we come back to the foreground so the
    // calendar, daily totals and day records always show the persisted data.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var showFocus by remember { mutableStateOf(false) }
    var showPw by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    if (skill == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }

    val s = skill!!
    // 每个技能有自己的每日目标；日历达标配色和专注默认时长都用它。
    val dailyGoalSec = s.dailyGoalMinutes * 60L
    val swp = SkillWithProgress(s, totalSec)
    val daysSince = maxOf(1.0, (System.currentTimeMillis() - s.createdAt) / 86_400_000.0)
    val dailyAvg = swp.totalHours / daysSince
    val remaining = maxOf(0.0, s.targetHours - swp.totalHours)
    val daysLeft = if (dailyAvg > 0) (remaining / dailyAvg) else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.name) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        vm.deleteSkill()
                        navController.popBackStack()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "删除技能")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkillIcon(s, 56.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(s.name, style = MaterialTheme.typography.titleLarge)
                            Text("🎯 目标 ${s.targetHours.toInt()} h", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator({ swp.progress }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "已投入 %.1f h · 剩余 %.0f h · %d%%".format(
                            swp.totalHours, remaining, (swp.progress * 100).toInt()
                        )
                    )
                    if (swp.totalHours >= s.targetHours) {
                        Text("🎉 太厉害了！一万小时目标达成！", style = MaterialTheme.typography.bodyMedium)
                    } else if (daysLeft != null) {
                        Text("按当前节奏，预计还需约 %d 天".format(daysLeft.toInt()))
                    }
                }
            }

            Button(
                onClick = { navController.navigate("timer/${s.id}") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text("▶ 开始计时")
            }

            Button(
                onClick = { showFocus = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DateRange, null)
                Spacer(Modifier.width(8.dp))
                Text("🧘 专注时间")
            }

            if (selectedDay == null) {
                MonthCalendar(
                    month = selectedMonth,
                    sessions = sessions,
                    dailyGoalSec = dailyGoalSec,
                    onPrevMonth = { selectedMonth = selectedMonth.minusMonths(1) },
                    onNextMonth = { selectedMonth = selectedMonth.plusMonths(1) },
                    onToday = { selectedMonth = YearMonth.now() },
                    onPickDay = { selectedDay = it }
                )
                val monthTotal = rememberMonthTotal(sessions, selectedMonth)
                Text(
                    "本月练习 %.2f h".format(monthTotal / 3600.0),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                DayRecordsView(
                    day = selectedDay!!,
                    sessions = sessions,
                    onBack = { selectedDay = null },
                    onAddRecord = {
                        if (vm.recordPasswordSet()) {
                            showPw = true
                        } else {
                            showAdd = true
                        }
                    },
                    onDelete = { vm.deleteSession(it) }
                )
            }
        }
    }

    if (showFocus) {
        FocusDialog(
            defaultMinutes = s.dailyGoalMinutes,
            onDismiss = { showFocus = false },
            onConfirm = { minutes ->
                TimerManager.startFocus(s, minutes)
                showFocus = false
                navController.navigate("timer/${s.id}")
            }
        )
    }

    if (showPw) {
        PasswordDialog(
            onDismiss = { showPw = false },
            onConfirm = { pw ->
                if (vm.verifyRecordPassword(pw)) {
                    showPw = false
                    showAdd = true
                    true
                } else {
                    false
                }
            }
        )
    }

    if (showAdd && selectedDay != null) {
        AddRecordDialog(
            day = selectedDay!!,
            onDismiss = { showAdd = false },
            onConfirm = { h, m, mins, note ->
                vm.addSessionOnDay(selectedDay!!, h, m, mins, note)
                showAdd = false
            }
        )
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    sessions: List<Session>,
    dailyGoalSec: Long,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onPickDay: (LocalDate) -> Unit
) {
    // 达标日用鲜亮薄荷绿，未达标用柔和暖灰
    val goalGreen = if (isSystemInDarkTheme()) Color(0xFF66BB6A) else Color(0xFF2E7D32)
    val notReachedGray = MaterialTheme.colorScheme.onSurfaceVariant

    val (greenDays, dayTotals) = remember(sessions, month) {
        val g = mutableSetOf<Int>()
        val t = mutableMapOf<Int, Long>()
        for (sess in sessions) {
            val d = TimeUtils.localDateOf(sess.startEpoch)
            if (d.year == month.year && d.monthValue == month.monthValue) {
                g.add(d.dayOfMonth)
                t[d.dayOfMonth] = (t[d.dayOfMonth] ?: 0L) + sess.durationSec
            }
        }
        g to t
    }
    val today = LocalDate.now()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth) { Icon(Icons.Default.ChevronLeft, "上个月") }
                Text(
                    "%d年%d月".format(month.year, month.monthValue),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                IconButton(onClick = onNextMonth) { Icon(Icons.Default.ChevronRight, "下个月") }
            }
            TextButton(onClick = onToday, modifier = Modifier.align(Alignment.End)) { Text("今天") }

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                WEEK_HEADERS.forEach {
                    Text(it, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(4.dp))

            val firstDow = month.atDay(1).dayOfWeek.value // 1=Mon..7=Sun
            val lead = firstDow - 1
            val totalCells = lead + month.lengthOfMonth()
            val rows = (totalCells + 6) / 7
            var day = 1
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        Box(
                            modifier = Modifier.weight(1f).padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (idx >= lead && day <= month.lengthOfMonth()) {
                                val d = month.atDay(day)
                                val dom = d.dayOfMonth
                                val isGreen = greenDays.contains(dom)
                                val isToday = d == today
                                val totalSec = dayTotals[dom] ?: 0L
                                val bg = when {
                                    isGreen -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> Color.Transparent
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.clickable { onPickDay(d) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "%d".format(dom),
                                            color = when {
                                                isGreen -> MaterialTheme.colorScheme.onPrimary
                                                isToday -> MaterialTheme.colorScheme.onSurface
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (totalSec > 0) {
                                        Text(
                                            formatDaily(totalSec),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (totalSec >= dailyGoalSec) goalGreen else notReachedGray,
                                            maxLines = 1
                                        )
                                    }
                                }
                                day++
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Daily total shown under the day number, e.g. "0.1h" (matches the reference design). */
private fun formatDaily(sec: Long): String {
    val hours = sec / 3600.0
    // Always keep a visible, non-zero value for short sessions (e.g. a 10-minute
    // practice would otherwise render as "0.0h").
    return "%.1fh".format(maxOf(0.1, hours))
}

@Composable
private fun rememberMonthTotal(sessions: List<Session>, month: YearMonth): Long {
    return remember(sessions, month) {
        sessions.sumOf { sess ->
            val d = TimeUtils.localDateOf(sess.startEpoch)
            if (d.year == month.year && d.monthValue == month.monthValue) sess.durationSec else 0L
        }
    }
}

@Composable
private fun DayRecordsView(
    day: LocalDate,
    sessions: List<Session>,
    onBack: () -> Unit,
    onAddRecord: () -> Unit,
    onDelete: (Session) -> Unit
) {
    val daySessions = remember(sessions, day) {
        sessions.filter { TimeUtils.localDateOf(it.startEpoch) == day }
            .sortedBy { it.startEpoch }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(2.dp))
                    Text("返回日历")
                }
                Text(dayFmt.format(day), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onAddRecord) {
                    Icon(Icons.Default.Create, null)
                    Spacer(Modifier.width(4.dp))
                    Text("补录")
                }
            }
            Spacer(Modifier.height(8.dp))
            if (daySessions.isEmpty()) {
                Text("这一天还没有练习记录哦～", style = MaterialTheme.typography.bodyMedium)
            } else {
                daySessions.forEach { sess ->
                    val mins = kotlin.math.round(sess.durationSec / 60.0).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "%s %s  %dmin".format(
                                    dayFmt.format(day),
                                    TimeUtils.localTimeText(sess.startEpoch),
                                    mins
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (sess.note.isNotBlank()) {
                                Text(sess.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = { onDelete(sess) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除记录")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusDialog(
    defaultMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var minutes by remember(defaultMinutes) { mutableStateOf(defaultMinutes.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val m = minutes.toIntOrNull()?.coerceAtLeast(1) ?: defaultMinutes
                onConfirm(m)
            }) { Text("开始专注") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("专注时间") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("设置专注时长（分钟），默认与每日目标时长相同（$defaultMinutes 分钟）。倒计时结束后将播放提醒铃声。")
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { minutes = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("专注分钟数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

@Composable
private fun PasswordDialog(onDismiss: () -> Unit, onConfirm: (String) -> Boolean) {
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                if (onConfirm(pw)) {
                    // success handled by caller (it will close)
                } else {
                    error = true
                }
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("输入补录密码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it; error = false },
                    label = { Text("密码") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    isError = error
                )
                if (error) Text("密码错误，请重试。", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    )
}

@Composable
private fun AddRecordDialog(
    day: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int, minutes: Int, note: String) -> Unit
) {
    var hour by remember { mutableStateOf("8") }
    var minute by remember { mutableStateOf("0") }
    var minutes by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val h = hour.toIntOrNull()?.coerceIn(0, 23)
                val m = minute.toIntOrNull()?.coerceIn(0, 59)
                val mins = minutes.toIntOrNull()?.coerceAtLeast(1)
                if (h == null || m == null || mins == null) {
                    error = true
                } else {
                    onConfirm(h, m, mins, note.trim())
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("补录练习 · ${dayFmt.format(day)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("开始时间（该天内的时刻）与练习时长。", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hour, onValueChange = { hour = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("时") }, modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = minute, onValueChange = { minute = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("分") }, modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                OutlinedTextField(
                    value = minutes, onValueChange = { minutes = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("练习分钟数") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(), isError = error
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("备注（可选）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) Text("请填写有效的时/分和分钟数。", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    )
}
