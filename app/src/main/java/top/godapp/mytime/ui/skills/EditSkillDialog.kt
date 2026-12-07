package top.godapp.mytime.ui.skills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import top.godapp.mytime.data.Category
import top.godapp.mytime.data.Skill
import top.godapp.mytime.util.parseColor

private val ICON_OPTIONS = listOf("📖", "💻", "🎵", "✍️", "🏃", "🎨", "🧘", "🔬", "💪", "🌍", "📷", "🎮")
private val COLOR_OPTIONS = listOf(
    "#2F5BEA", "#E53935", "#43A047", "#FB8C00", "#8E24AA",
    "#00ACC1", "#FDD835", "#EC407A", "#26A69A", "#5E35B1"
)

@Composable
fun EditSkillDialog(
    initial: Skill?,
    categories: List<Category> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Skill) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: ICON_OPTIONS[0]) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: COLOR_OPTIONS[0]) }
    var target by remember { mutableStateOf((initial?.targetHours ?: 10000.0).toString()) }
    var dailyGoal by remember { mutableStateOf((initial?.dailyGoalMinutes ?: 10).toString()) }
    var categoryId by remember { mutableStateOf(initial?.categoryId) }
    var catExpanded by remember { mutableStateOf(false) }
    val catOptions = listOf<Long?>(null) + categories.map { it.id }
    val catNameOf: (Long?) -> String = { id ->
        if (id == null) "未分类" else categories.firstOrNull { it.id == id }?.name ?: "未分类"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val t = target.toDoubleOrNull() ?: 10000.0
                val goal = dailyGoal.toIntOrNull()?.coerceAtLeast(1) ?: 10
                onSave(
                    Skill(
                        id = initial?.id ?: 0,
                        name = name.ifBlank { "未命名技能" },
                        icon = icon,
                        colorHex = colorHex,
                        targetHours = t,
                        createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                        orderIndex = initial?.orderIndex ?: 0,
                        archived = initial?.archived ?: false,
                        categoryId = categoryId,
                        dailyGoalMinutes = goal
                    )
                )
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text(if (initial == null) "新建技能" else "编辑技能") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                // Category picker
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    OutlinedTextField(
                        value = catNameOf(categoryId),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("分类") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        catOptions.forEach { id ->
                            DropdownMenuItem(
                                text = { Text(catNameOf(id)) },
                                onClick = {
                                    categoryId = id
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                Text("图标", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ICON_OPTIONS.forEach { e ->
                        FilterChip(
                            selected = icon == e,
                            onClick = { icon = e },
                            label = { Text(e) }
                        )
                    }
                }
                Text("颜色", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    COLOR_OPTIONS.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(parseColor(c))
                                .clickable { colorHex = c }
                                .border(
                                    width = if (colorHex == c) 3.dp else 0.dp,
                                    color = if (colorHex == c) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                        )
                    }
                }
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("总目标时长（小时）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dailyGoal,
                    onValueChange = { dailyGoal = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("每日目标时长（分钟）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        Text("当天该技能累计达到此时长即可获得金币；不同技能可分别设置。")
                    }
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    )
}
