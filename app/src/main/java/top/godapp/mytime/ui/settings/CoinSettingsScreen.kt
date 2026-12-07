package top.godapp.mytime.ui.settings

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.ui.viewModelWith

/**
 * 金币奖励设置。若已设置补录密码，进入本页前必须先输入密码；密码门放在本页内部，
 * 这样旋转屏幕或从后台恢复时不会绕过校验。
 */
@Composable
fun CoinSettingsScreen(navController: NavHostController) {
    val vm = viewModelWith<CoinSettingsViewModel> { CoinSettingsViewModel(it) }
    val coin by vm.coinState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var unlocked by remember { mutableStateOf(!vm.hasPassword()) }
    var showGoal by remember { mutableStateOf(false) }
    var showUse by remember { mutableStateOf(false) }
    var showInsufficient by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("金币奖励设置") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (!unlocked) {
            PasswordGate(
                modifier = Modifier.fillMaxSize().padding(padding),
                onUnlock = { vm.verifyPassword(it) },
                onUnlocked = { unlocked = true }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("目前金币", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${coin.coins}",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "本月获得金币：${coin.monthEarned} · 达标奖励：${coin.dailyGoalReward} 金币",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Text(
                    "每个技能的「每日目标时长（分钟）」在新建 / 编辑技能页单独设置。某技能当天累计练习（计时、专注、补录都算）达到它自己的目标，即可自动奖励金币；每个技能每天最多一次，调低目标会补发已达标的历史日期。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SettingRow(
                    icon = Icons.Default.Edit,
                    title = "完成每日目标奖励金币数",
                    subtitle = "当前每完成一个技能的日目标奖励 ${coin.dailyGoalReward} 金币",
                    onClick = { showGoal = true }
                )
                SettingRow(
                    icon = Icons.Default.ShoppingCart,
                    title = "使用金币",
                    subtitle = "输入数量，从目前金币中扣除",
                    onClick = { showUse = true }
                )
                SettingRow(
                    icon = Icons.Default.Add,
                    title = "奖励金币",
                    subtitle = "点击直接奖励 ${coin.dailyGoalReward} 金币（可在上方修改）",
                    onClick = {
                        val added = vm.rewardCoins()
                        Toast.makeText(
                            context,
                            if (added > 0) "已奖励 $added 金币" else "请先设置完成每日目标奖励金币数",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    if (showGoal) {
        RewardDialog(
            initialReward = coin.dailyGoalReward,
            onDismiss = { showGoal = false },
            onConfirm = { reward ->
                vm.setDailyGoalReward(reward)
                showGoal = false
            }
        )
    }

    if (showUse) {
        UseCoinsDialog(
            coins = coin.coins,
            onDismiss = { showUse = false },
            onConfirm = { amount ->
                if (vm.useCoins(amount)) {
                    showUse = false
                    Toast.makeText(context, "已使用 $amount 金币", Toast.LENGTH_SHORT).show()
                    true
                } else {
                    false
                }
            },
            onInsufficient = {
                showUse = false
                showInsufficient = true
            }
        )
    }

    if (showInsufficient) {
        AlertDialog(
            onDismissRequest = { showInsufficient = false },
            confirmButton = {
                TextButton(onClick = { showInsufficient = false }) { Text("知道了") }
            },
            title = { Text("金币不足") },
            text = { Text("目前金币数只有 ${coin.coins}，不足以完成本次使用。") }
        )
    }
}

@Composable
private fun PasswordGate(
    modifier: Modifier = Modifier,
    onUnlock: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text("此页面受补录密码保护", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text("请输入补录密码后进入金币奖励设置。", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = pw,
            onValueChange = { pw = it; error = false },
            label = { Text("补录密码") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            isError = error,
            modifier = Modifier.fillMaxWidth()
        )
        if (error) {
            Text(
                "密码错误，请重试。",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (onUnlock(pw)) onUnlocked() else error = true
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("进入设置") }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun RewardDialog(
    initialReward: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var reward by remember { mutableStateOf(initialReward.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val r = reward.toIntOrNull()
                if (r == null || r < 0) {
                    error = "奖励金币数需为不小于 0 的整数"
                } else {
                    onConfirm(r)
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("完成每日目标奖励金币数") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "设置达标后奖励的金币数。各技能的每日目标时长请在「技能」页新建 / 编辑技能时单独填写；计时、专注和补录的时长都会累计。",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reward,
                    onValueChange = { reward = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("完成每日目标奖励金币数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    )
}

@Composable
private fun UseCoinsDialog(
    coins: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Boolean,
    onInsufficient: () -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val n = amount.toIntOrNull()
                if (n == null || n <= 0) {
                    error = "请输入大于 0 的整数"
                } else if (!onConfirm(n)) {
                    onInsufficient()
                }
            }) { Text("确认使用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("使用金币") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("使用金币数（整数）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    isError = error != null
                )
                // 输入框下方提示目前的金币数
                Text(
                    "目前的金币数：$coins",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    )
}
