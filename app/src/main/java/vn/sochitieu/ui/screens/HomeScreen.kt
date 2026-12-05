package vn.sochitieu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.BudgetLevel
import vn.sochitieu.data.BudgetStatus
import vn.sochitieu.data.Money
import vn.sochitieu.data.TxItem
import vn.sochitieu.data.TxType
import vn.sochitieu.data.WalletBalance
import vn.sochitieu.data.computeBudgetStatuses
import vn.sochitieu.ui.theme.expenseColor
import vn.sochitieu.ui.theme.incomeColor
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: MainViewModel,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onSearch: () -> Unit,
    onSummary: () -> Unit,
    onBudget: () -> Unit,
    onRecurring: () -> Unit,
    onWallets: () -> Unit,
    onSync: () -> Unit,
    onAppearance: () -> Unit,
    onSettings: () -> Unit,
    onCategories: () -> Unit
) {
    val month by vm.month.collectAsStateWithLifecycle()
    val items by vm.transactions.collectAsStateWithLifecycle()

    val income = items.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense = items.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val groups = remember(items) { items.groupBy { it.dateEpochDay }.toList() }

    val walletBalances by vm.walletBalances.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val budgetAlerts = remember(items, budgets, categories) {
        computeBudgetStatuses(items, categories, budgets).filter { it.level != BudgetLevel.OK }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Sổ chi tiêu", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Tìm kiếm")
                    }
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Thêm")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            val entries = listOf(
                                "Tổng kết tháng, năm" to onSummary,
                                "Ví" to onWallets,
                                "Ngân sách" to onBudget,
                                "Chi tiêu định kỳ" to onRecurring,
                                "Danh mục" to onCategories,
                                "Đồng bộ Google Drive" to onSync,
                                "Giao diện" to onAppearance,
                                "Cài đặt" to onSettings
                            )
                            entries.forEach { (label, action) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        menuOpen = false
                                        action()
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Thêm giao dịch")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            item(key = "month") {
                MonthSelector(
                    month = month,
                    onPrevious = vm::previousMonth,
                    onNext = vm::nextMonth
                )
            }
            item(key = "summary") {
                SummaryCard(income = income, expense = expense, onClick = onSummary)
            }
            if (walletBalances.size > 1) {
                item(key = "wallets") {
                    WalletStrip(balances = walletBalances, onClick = onWallets)
                }
            }
            if (budgetAlerts.isNotEmpty()) {
                item(key = "budget-alerts") {
                    BudgetAlertCard(alerts = budgetAlerts, onClick = onBudget)
                }
            }
            if (items.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🧾", fontSize = 40.sp)
                        Text(
                            text = "Chưa có giao dịch nào trong tháng này",
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Nhấn dấu + để thêm khoản đầu tiên",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            groups.forEach { (day, list) ->
                item(key = "d$day") {
                    Column {
                        DayHeader(day, list)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            list.forEachIndexed { index, tx ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                                TransactionRow(
                                    tx = tx,
                                    showWallet = walletBalances.size > 1,
                                    onClick = { onEdit(tx.id) }
                                )
                            }
                        }
                    }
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
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước")
        }
        Text(
            text = "Tháng %d, %d".format(month.monthValue, month.year),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(140.dp)
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau")
        }
    }
}

@Composable
private fun SummaryCard(income: Long, expense: Long, onClick: () -> Unit) {
    val balance = income - expense
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text(
                "Còn lại trong tháng",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Money.format(balance),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = if (balance < 0) expenseColor() else MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AmountPill(
                    label = "Thu",
                    amount = income,
                    color = incomeColor(),
                    modifier = Modifier.weight(1f)
                )
                AmountPill(
                    label = "Chi",
                    amount = expense,
                    color = expenseColor(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AmountPill(label: String, amount: Long, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                Money.format(amount),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletStrip(balances: List<WalletBalance>, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        balances.forEach { b ->
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(icon = b.wallet.icon, color = b.wallet.color, size = 32.dp)
                Column(modifier = Modifier.padding(start = 10.dp)) {
                    Text(
                        b.wallet.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        Money.format(b.balance),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        color = if (b.balance < 0) expenseColor() else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetAlertCard(alerts: List<BudgetStatus>, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            alerts.take(3).forEach { a ->
                Text(
                    text = if (a.level == BudgetLevel.OVER) {
                        "🚨 ${a.name}: vượt ngân sách " + Money.format(-a.remaining)
                    } else {
                        "⚠️ ${a.name}: đã dùng ${a.percent}% ngân sách, còn " + Money.format(a.remaining)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (alerts.size > 3) {
                Text(
                    text = "và ${alerts.size - 3} mục khác…",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
internal fun DayHeader(day: Long, list: List<TxItem>) {
    val dayExpense = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp),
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
internal fun TransactionRow(tx: TxItem, onClick: () -> Unit, showWallet: Boolean = false) {
    val isIncome = tx.type == TxType.INCOME
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(icon = tx.categoryIcon, color = tx.categoryColor, size = 44.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(tx.categoryName, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = buildString {
                if (showWallet) append("${tx.walletIcon} ${tx.walletName}")
                if (tx.note.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(tx.note)
                }
            }
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = (if (isIncome) "+" else "-") + Money.format(tx.amount),
            color = if (isIncome) incomeColor() else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}
