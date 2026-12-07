@file:OptIn(ExperimentalFoundationApi::class)

package top.godapp.mytime.ui.skills

import android.content.ClipData
import android.content.ClipDescription
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import top.godapp.mytime.data.Category
import top.godapp.mytime.data.Skill
import top.godapp.mytime.ui.components.SkillCard
import top.godapp.mytime.ui.model.SkillGroup
import top.godapp.mytime.ui.model.SkillWithProgress
import top.godapp.mytime.ui.viewModelWith

@Composable
fun SkillsScreen(navController: NavHostController) {
    val vm = viewModelWith<SkillsViewModel> { SkillsViewModel(it) }
    val groups by vm.groups.collectAsStateWithLifecycle()
    val categories by vm.categoriesState.collectAsStateWithLifecycle()

    var showSkillDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Skill?>(null) }
    var showCatDialog by remember { mutableStateOf(false) }
    // Track collapsed group ids (default: all expanded).
    var collapsed by remember { mutableStateOf<Set<Long?>>(emptySet()) }
    // Which group is currently hovered by a drag (for highlight).
    var dragOverId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showSkillDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "添加技能")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = { showCatDialog = true }) {
                Icon(Icons.Default.Folder, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("添加分类")
            }

            if (groups.isEmpty()) {
                Text("还没有分类哦～点击下方「📁 添加分类」或「+」来创建吧！")
            }

            groups.forEach { group ->
                val expanded = !collapsed.contains(group.id)
                CategoryHeader(
                    name = group.name,
                    count = group.skills.size,
                    expanded = expanded,
                    isDragOver = dragOverId == group.id,
                    canDelete = group.id != null,
                    onClick = {
                        collapsed = if (expanded) collapsed + group.id else collapsed - group.id
                    },
                    onDelete = group.id?.let { id ->
                        { vm.deleteCategory(Category(id = id, name = group.name)) }
                    },
                    modifier = Modifier.dragAndDropTarget(
                        shouldStartDragAndDrop = { event ->
                            event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                        },
                        target = object : DragAndDropTarget {
                            override fun onEntered(event: DragAndDropEvent) {
                                dragOverId = group.id
                            }

                            override fun onExited(event: DragAndDropEvent) {
                                if (dragOverId == group.id) dragOverId = null
                            }

                            override fun onDrop(event: DragAndDropEvent): Boolean {
                                val id = event.toAndroidDragEvent().clipData
                                    ?.getItemAt(0)?.text?.toString()?.toLongOrNull()
                                    ?: return false
                                vm.moveSkillToCategory(id, group.id)
                                dragOverId = null
                                return true
                            }
                        }
                    )
                )

                if (expanded) {
                    if (group.skills.isEmpty()) {
                        Text(
                            "暂无技能",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }
                    group.skills.forEach { swp ->
                        DraggableSkillRow(
                            swp = swp,
                            onOpen = { navController.navigate("skill/${swp.skill.id}") },
                            onEdit = { editing = swp.skill; showSkillDialog = true },
                            onDelete = { vm.delete(swp.skill) }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    if (showSkillDialog) {
        EditSkillDialog(
            initial = editing,
            categories = categories,
            onDismiss = { showSkillDialog = false },
            onSave = { vm.save(it); showSkillDialog = false }
        )
    }

    if (showCatDialog) {
        AddCategoryDialog(
            onDismiss = { showCatDialog = false },
            onConfirm = { name ->
                vm.addCategory(name)
                showCatDialog = false
            }
        )
    }
}

@Composable
private fun CategoryHeader(
    name: String,
    count: Int,
    expanded: Boolean,
    isDragOver: Boolean,
    canDelete: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragOver) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (canDelete) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = { onDelete?.invoke() }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "删除分类",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableSkillRow(
    swp: SkillWithProgress,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Long-press to pick up and drag onto a category header.
        Box(
            modifier = Modifier
                .weight(1f)
                .dragAndDropSource {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            startTransfer(
                                transferData = DragAndDropTransferData(
                                    clipData = ClipData.newPlainText(
                                        "skill_id",
                                        swp.skill.id.toString()
                                    )
                                )
                            )
                        },
                        onDrag = { _, _ -> },
                        onDragEnd = {},
                        onDragCancel = {}
                    )
                }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.DragHandle,
                    contentDescription = "长按拖动到分类",
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.width(4.dp))
                SkillCard(
                    skill = swp.skill,
                    totalSec = swp.totalSec,
                    todaySec = swp.todaySec,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Column {
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "编辑")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除")
            }
        }
    }
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("新建分类") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("分类名称（如 语言 / 运动 / 工作）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}
