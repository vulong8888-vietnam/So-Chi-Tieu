package vn.sochitieu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.BudgetLevel
import vn.sochitieu.data.BudgetStatus
import vn.sochitieu.data.Money
import vn.sochitieu.data.OVERALL_BUDGET_ID
import vn.sochitieu.data.TxType
import vn.sochitieu.ui.theme.expenseColor
import java.time.YearMonth

/** Mục đang được đặt ngân sách trong hộp thoại. */
private data class BudgetTarget(val id: Long, val name: String, val current: Long?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(vm: MainViewModel, onBack: () -> Unit) {
    val month by vm.summaryMonth.collectAsStateWithLifecycle()
    val summary by vm.monthSummary.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    val spentById = remember(summary) {
        summary.expenseByCategory.associate { it.categoryId to it.amount }
    }
    val limitById = remember(budgets) { budgets.associate { it.categoryId to it.amount } }
    val expenseCategories = categories.filter { it.type == TxType.EXPENSE }

    var editing by remember { mutableStateOf<BudgetTarget?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ngân sách") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PeriodSelector(
                    label = "Tháng %02d/%d".format(month.monthValue, month.year),
                    canNext = month < YearMonth.now(),
                    onPrevious = vm::previousSummaryMonth,
                    onNext = vm::nextSummaryMonth
                )
            }

            item {
                val limit = limitById[OVERALL_BUDGET_ID]
                OverallBudgetCard(
                    limit = limit,
                    spent = summary.expense,
                    onClick = { editing = BudgetTarget(OVERALL_BUDGET_ID, "cả tháng", limit) }
                )
            }

            item {
                Text(
                    "Theo danh mục",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(expenseCategories, key = { "c${it.id}" }) { c ->
                val limit = limitById[c.id]
                val spent = spentById[c.id] ?: 0L
                CategoryBudgetCard(
                    status = limit?.let { BudgetStatus(c.id, c.name, c.icon, c.color, it, spent) },
                    name = c.name,
                    icon = c.icon,
                    color = c.color,
                    spent = spent,
                    onClick = { editing = BudgetTarget(c.id, c.name, limit) }
                )
            }

            item {
                Text(
                    "Chạm vào một mục để đặt hoặc sửa ngân sách. Hạn mức áp dụng cho mọi tháng; " +
                        "màn hình chính sẽ cảnh báo khi một mục dùng từ 80% hạn mức.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    editing?.let { target ->
        BudgetDialog(
            target = target,
            onSave = { amount ->
                vm.saveBudget(target.id, amount)
                editing = null
            },
            onClear = {
                vm.clearBudget(target.id)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun OverallBudgetCard(limit: Long?, spent: Long, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🎯 Ngân sách cả tháng",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (limit == null) {
                    Text("Đặt", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                } else {
                    Text("Sửa", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                }
            }
            if (limit == null) {
                Text(
                    "Đã chi " + Money.format(spent) + " · chưa đặt giới hạn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Text(
                    Money.format(spent) + " / " + Money.format(limit),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                BudgetBar(
                    BudgetStatus(OVERALL_BUDGET_ID, "Tổng chi tiêu", "🎯", 0xFF1B8A5AL, limit, spent)
                )
            }
        }
    }
}

@Composable
private fun CategoryBudgetCard(
    status: BudgetStatus?,
    name: String,
    icon: String,
    color: Long,
    spent: Long,
    onClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(icon = icon, color = color, size = 36.dp)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(name, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (status == null) {
                            "Đã chi " + Money.format(spent) + " · chưa đặt"
                        } else {
                            Money.format(spent) + " / " + Money.format(status.limit)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (status == null) "Đặt" else "Sửa",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
            if (status != null) {
                BudgetBar(status, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

@Composable
private fun levelColor(level: BudgetLevel): Color = when (level) {
    BudgetLevel.OK -> MaterialTheme.colorScheme.primary
    BudgetLevel.WARNING -> if (isSystemInDarkTheme()) Color(0xFFFFB74D) else Color(0xFFE08600)
    BudgetLevel.OVER -> expenseColor()
}

@Composable
private fun BudgetBar(status: BudgetStatus, modifier: Modifier = Modifier) {
    val color = levelColor(status.level)
    Column(modifier = modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { status.fraction.coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${status.percent}%",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
            if (status.level == BudgetLevel.OVER) {
                Text(
                    "Vượt " + Money.format(-status.remaining),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    "Còn " + Money.format(status.remaining),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BudgetDialog(
    target: BudgetTarget,
    onSave: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf(target.current?.toString() ?: "") }
    val amount = Money.parse(text)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ngân sách ${target.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        text = input.filter { it.isDigit() || it in ".,kKtTrRmM" }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Giới hạn mỗi tháng") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = text.isNotBlank() && amount == null,
                    supportingText = {
                        when {
                            amount != null -> Text("= " + Money.format(amount))
                            text.isNotBlank() -> Text("Số tiền không hợp lệ")
                            else -> Text("Gõ nhanh: 500k, 2tr")
                        }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("000", "k", "tr").forEach { suffix ->
                        AssistChip(onClick = { text += suffix }, label = { Text(suffix) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = amount != null,
                onClick = { amount?.let(onSave) }
            ) { Text("Lưu") }
        },
        dismissButton = {
            Row {
                if (target.current != null) {
                    TextButton(onClick = onClear) { Text("Xóa ngân sách") }
                }
                TextButton(onClick = onDismiss) { Text("Hủy") }
            }
        }
    )
}
