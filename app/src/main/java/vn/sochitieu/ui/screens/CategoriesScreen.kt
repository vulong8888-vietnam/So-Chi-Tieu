package vn.sochitieu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.CategoryEntity
import vn.sochitieu.data.TxType

private val EmojiChoices = listOf(
    "🍜", "☕", "🍺", "🛵", "🚌", "⛽", "🏠", "💡", "📱", "🛍️",
    "👕", "💇", "🎬", "🎮", "💊", "🏥", "📚", "🎓", "🐶", "👶",
    "🎁", "💰", "💼", "✈️", "💳", "🧾", "📦", "➕"
)

private val ColorChoices = listOf(
    0xFFE57373L, 0xFFFFB74DL, 0xFFFFD54FL, 0xFF81C784L, 0xFF4DB6ACL,
    0xFF64B5F6L, 0xFF7986CBL, 0xFFBA68C8L, 0xFFF06292L, 0xFF90A4AEL
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(vm: MainViewModel, onBack: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    val type = if (tab == 0) TxType.EXPENSE else TxType.INCOME

    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var toDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Danh mục") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showDialog = true
            }) { Icon(Icons.Default.Add, contentDescription = "Thêm danh mục") }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Chi tiêu") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Thu nhập") })
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(categories.filter { it.type == type }, key = { it.id }) { c ->
                    ListItem(
                        leadingContent = { CategoryBadge(icon = c.icon, color = c.color) },
                        headlineContent = { Text(c.name) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = {
                                    editing = c
                                    showDialog = true
                                }) { Icon(Icons.Default.Edit, contentDescription = "Sửa") }
                                IconButton(onClick = { toDelete = c }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Xóa")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showDialog) {
        CategoryDialog(
            initial = editing,
            type = type,
            nextOrder = categories.size,
            onDismiss = { showDialog = false },
            onSave = {
                vm.saveCategory(it)
                showDialog = false
            }
        )
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Xóa danh mục \"${c.name}\"?") },
            text = { Text("Chỉ xóa được khi danh mục chưa có giao dịch hay khoản định kỳ nào.") },
            confirmButton = {
                TextButton(onClick = {
                    toDelete = null
                    vm.deleteCategory(c) { ok ->
                        if (!ok) {
                            scope.launch {
                                snackbar.showSnackbar("Danh mục đang có giao dịch hoặc khoản định kỳ nên không thể xóa.")
                            }
                        }
                    }
                }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Hủy") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryDialog(
    initial: CategoryEntity?,
    type: TxType,
    nextOrder: Int,
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var icon by rememberSaveable { mutableStateOf(initial?.icon ?: EmojiChoices.first()) }
    var color by rememberSaveable { mutableStateOf(initial?.color ?: ColorChoices.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Danh mục mới" else "Sửa danh mục") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên danh mục") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Biểu tượng", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EmojiChoices.forEach { e ->
                        val selected = e == icon
                        Text(
                            text = e,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable { icon = e }
                                .padding(6.dp)
                        )
                    }
                }
                Text("Màu", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorChoices.forEach { c ->
                        Row(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    width = if (c == color) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { color = c },
                            verticalAlignment = Alignment.CenterVertically
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        CategoryEntity(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            icon = icon,
                            color = color,
                            type = initial?.type ?: type,
                            sortOrder = initial?.sortOrder ?: nextOrder
                        )
                    )
                }
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
