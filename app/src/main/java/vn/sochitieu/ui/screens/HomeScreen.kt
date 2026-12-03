package vn.sochitieu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.Money
import vn.sochitieu.data.TxItem
import vn.sochitieu.data.TxType
import vn.sochitieu.ui.theme.expenseColor
import vn.sochitieu.ui.theme.incomeColor
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: MainViewModel,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onCategories: () -> Unit
) {
    val month by vm.month.collectAsStateWithLifecycle()
    val items by vm.transactions.collectAsStateWithLifecycle()

    val income = items.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense = items.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val groups = remember(items) { items.groupBy { it.dateEpochDay }.toList() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sổ chi tiêu") },
                actions = { TextButton(onClick = onCategories) { Text("Danh mục") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Thêm giao dịch")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item(key = "month") {
                MonthSelector(
                    month = month,
                    onPrevious = vm::previousMonth,
                    onNext = vm::nextMonth
                )
            }
            item(key = "summary") {
                SummaryCard(income = income, expense = expense)
            }
            if (items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Chưa có giao dịch nào trong tháng này.\nNhấn dấu + để thêm khoản đầu tiên.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            groups.forEach { (day, list) ->
                item(key = "h$day") { DayHeader(day, list) }
                items(list, key = { "t${it.id}" }) { tx ->
                    TransactionRow(tx = tx, onClick = { onEdit(tx.id) })
                }
            }
        }
    }
}

@Composable
private fun MonthSelector(month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit) {
    val canGoNext = month < YearMonth.now()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước")
        }
        Text(
            text = "Tháng %02d/%d".format(month.monthValue, month.year),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau")
        }
    }
}

@Composable
private fun SummaryCard(income: Long, expense: Long) {
    val balance = income - expense
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Số dư tháng này", style = MaterialTheme.typography.labelLarge)
            Text(
                text = Money.format(balance),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Thu", style = MaterialTheme.typography.labelMedium)
                    Text(
                        Money.format(income),
                        color = incomeColor(),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Chi", style = MaterialTheme.typography.labelMedium)
                    Text(
                        Money.format(expense),
                        color = expenseColor(),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeader(day: Long, list: List<TxItem>) {
    val dayExpense = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = Money.dayLabel(day),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (dayExpense > 0) {
            Text(
                text = "Chi " + Money.format(dayExpense),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TransactionRow(tx: TxItem, onClick: () -> Unit) {
    val isIncome = tx.type == TxType.INCOME
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(icon = tx.categoryIcon, color = tx.categoryColor)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(tx.categoryName, fontWeight = FontWeight.Medium)
            if (tx.note.isNotBlank()) {
                Text(
                    text = tx.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = (if (isIncome) "+" else "-") + Money.format(tx.amount),
            color = if (isIncome) incomeColor() else expenseColor(),
            fontWeight = FontWeight.SemiBold
        )
    }
}
