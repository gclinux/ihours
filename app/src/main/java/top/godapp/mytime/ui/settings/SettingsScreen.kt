package top.godapp.mytime.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.ui.nav.Screen
import top.godapp.mytime.ui.viewModelWith

@Composable
fun SettingsScreen(navController: NavHostController?) {
    val vm = viewModelWith<SettingsViewModel> { SettingsViewModel(it) }
    val hasPassword by vm.hasPassword.collectAsStateWithLifecycle()

    var showSet by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("⚙️ 设置", style = MaterialTheme.typography.headlineSmall)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔒 补录密码", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (hasPassword) "已设置：补录前需要输入密码。" else "未设置：任何人都可以直接补录。",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (hasPassword) {
                    OutlinedButton(onClick = { showClear = true }) { Text("清除密码") }
                } else {
                    Button(onClick = { showSet = true }) { Text("设置补录密码") }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController?.navigate(Screen.CoinSettings.route) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("💰 金币奖励设置", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "每日目标 · 完成奖励 · 使用金币 · 奖励金币",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (hasPassword) "已设置补录密码，进入需先输入密码" else "未设置补录密码，可直接进入",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }
    }

    if (showSet) {
        SetPasswordDialog(
            onDismiss = { showSet = false },
            onConfirm = { input ->
                if (vm.setPassword(input)) {
                    showSet = false
                    true
                } else {
                    false
                }
            }
        )
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            confirmButton = {
                TextButton(onClick = { vm.clearPassword(); showClear = false }) { Text("确定清除") }
            },
            dismissButton = { TextButton(onClick = { showClear = false }) { Text("取消") } },
            title = { Text("清除补录密码") },
            text = { Text("清除后，补录将不再需要密码。") }
        )
    }
}

@Composable
private fun SetPasswordDialog(onDismiss: () -> Unit, onConfirm: (String) -> Boolean) {
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                if (onConfirm(pw)) {
                    // closed by caller on success
                } else {
                    error = "密码需为 4-8 位字符串"
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("设置补录密码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("密码为 4 到 8 位字符串，设置后补录前需输入。", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it; error = null },
                    label = { Text("密码（4-8 位）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    isError = error != null
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    )
}
