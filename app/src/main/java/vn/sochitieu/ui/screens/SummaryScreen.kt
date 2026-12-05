package vn.sochitieu.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.CategoryTotal
import vn.sochitieu.data.Money
import vn.sochitieu.ui.theme.expenseColor
import vn.sochitieu.ui.theme.incomeColor
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(vm: MainViewModel, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tổng kết") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Tháng") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Năm") })
            }
            if (tab == 0) {
                MonthContent(vm)
            } else {
                YearContent(vm, onOpenMonth = { ym ->
                    vm.showMonth(ym)
                    tab = 0
                })
            }
        }
    }
}

// ---------------------------------------------------------------- Tháng

@Composable
private fun MonthContent(vm: MainViewModel) {
    val month by vm.summaryMonth.collectAsStateWithLifecycle()
    val s by vm.monthSummary.collectAsStateWithLifecycle()
    val prevExpense by vm.previousMonthExpense.collectAsStateWithLifecycle()

    val bad = expenseColor()
    val good = incomeColor()

    // % thay đổi chi tiêu so với tháng trước (tăng là xấu, giảm là tốt).
    val change: Int? =
        if (prevExpense > 0) (((s.expense - prevExpense) * 100.0) / prevExpense).roundToInt() else null
    val changeText = when {
        change == null -> "—"
        change > 0 -> "+$change%"
        else -> "$change%"
    }
    val changeColor = when {
        change == null || change == 0 -> Color.Unspecified
        change > 0 -> bad
        else -> good
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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

        if (s.count == 0) {
            item { EmptyHint("Tháng này chưa có giao dịch nào.") }
        } else {
            item { OverviewCard(s.income, s.expense, s.balance, s.savingRate) }

            item {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        title = "Chi trung bình/ngày",
                        value = Money.format(s.avgPerDay),
                        subtitle = "trong ${s.daysElapsed} ngày",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StatTile(
                        title = "Số giao dịch",
                        value = s.count.toString(),
                        subtitle = null,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        title = "Ngày chi nhiều nhất",
                        value = s.topDay?.let { "Ngày $it" } ?: "—",
                        subtitle = s.topDay?.let { Money.format(s.topDayAmount) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StatTile(
                        title = "Chi so với tháng trước",
                        value = changeText,
                        valueColor = changeColor,
                        subtitle = if (prevExpense > 0) "Tháng trước: " + Money.format(prevExpense)
                        else "Tháng trước không có chi",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            if (s.expense > 0) {
                item {
                    SectionCard("Chi theo ngày") { DailyBarChart(s.dailyExpense) }
                }
                item {
                    SectionCard("Chi theo danh mục") {
                        CategoryBreakdown(s.expenseByCategory, s.expense)
                    }
                }
            }
            if (s.incomeByCategory.isNotEmpty()) {
                item {
                    SectionCard("Thu theo danh mục") {
                        CategoryBreakdown(s.incomeByCategory, s.income)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Năm

@Composable
private fun YearContent(vm: MainViewModel, onOpenMonth: (YearMonth) -> Unit) {
    val year by vm.summaryYear.collectAsStateWithLifecycle()
    val s by vm.yearSummary.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PeriodSelector(
                label = "Năm $year",
                canNext = year < LocalDate.now().year,
                onPrevious = vm::previousSummaryYear,
                onNext = vm::nextSummaryYear
            )
        }

        if (s.count == 0) {
            item { EmptyHint("Năm này chưa có giao dịch nào.") }
        } else {
            item { OverviewCard(s.income, s.expense, s.balance, s.savingRate) }

            item {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        title = "Chi trung bình/tháng",
                        value = Money.format(s.avgExpensePerMonth),
                        subtitle = "trong ${s.monthsElapsed} tháng",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StatTile(
                        title = "Số giao dịch",
                        value = s.count.toString(),
                        subtitle = null,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        title = "Tháng chi nhiều nhất",
                        value = s.topExpenseMonth?.let { "Tháng $it" } ?: "—",
                        subtitle = s.topExpenseMonth?.let { Money.format(s.monthlyExpense[it - 1]) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StatTile(
                        title = "Tháng chi ít nhất",
                        value = s.lowestExpenseMonth?.let { "Tháng $it" } ?: "—",
                        subtitle = s.lowestExpenseMonth?.let { Money.format(s.monthlyExpense[it - 1]) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            item {
                SectionCard("Thu chi theo tháng") {
                    YearBarChart(s.monthlyIncome, s.monthlyExpense)
                }
            }

            item {
                SectionCard("Chi tiết từng tháng") {
                    Column {
                        val last = s.monthsElapsed
                        (1..last).forEach { m ->
                            MonthRow(
                                month = m,
                                income = s.monthlyIncome[m - 1],
                                expense = s.monthlyExpense[m - 1],
                                onClick = { onOpenMonth(YearMonth.of(year, m)) }
                            )
                            if (m < last) HorizontalDivider()
                        }
                    }
                }
            }

            if (s.expense > 0) {
                item {
                    SectionCard("Chi theo danh mục") {
                        CategoryBreakdown(s.expenseByCategory, s.expense)
                    }
                }
            }
            if (s.incomeByCategory.isNotEmpty()) {
                item {
                    SectionCard("Thu theo danh mục") {
                        CategoryBreakdown(s.incomeByCategory, s.income)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthRow(month: Int, income: Long, expense: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Tháng $month", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        if (income == 0L && expense == 0L) {
            Text(
                "Không có giao dịch",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "Chi " + Money.format(expense),
                    color = expenseColor(),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Thu " + Money.format(income),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Thành phần dùng chung

@Composable
internal fun PeriodSelector(
    label: String,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Kỳ trước")
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNext, enabled = canNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Kỳ sau")
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun OverviewCard(income: Long, expense: Long, balance: Long, savingRate: Int?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Còn lại", style = MaterialTheme.typography.labelLarge)
            Text(
                text = Money.format(balance),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    income == 0L -> "Chưa ghi khoản thu nào"
                    balance >= 0 -> "Tiết kiệm ${savingRate ?: 0}% thu nhập"
                    else -> "Chi vượt thu " + Money.format(abs(balance))
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Tổng thu", style = MaterialTheme.typography.labelMedium)
                    Text(Money.format(income), fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Tổng chi", style = MaterialTheme.typography.labelMedium)
                    Text(Money.format(expense), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun CategoryBreakdown(list: List<CategoryTotal>, total: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        list.forEach { c ->
            val fraction = if (total > 0) c.amount.toFloat() / total else 0f
            val percent = (fraction * 100).roundToInt()
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(icon = c.icon, color = c.color, size = 32.dp)
                    Text(
                        text = c.name,
                        modifier = Modifier.weight(1f).padding(start = 10.dp),
                        fontWeight = FontWeight.Medium
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Money.format(c.amount), fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (percent == 0) "<1%" else "$percent%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { fraction },
                    color = Color(c.color),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

/** Biểu đồ cột chi tiêu theo ngày trong tháng; ngày chi nhiều nhất tô màu đỏ. */
@Composable
private fun DailyBarChart(values: List<Long>) {
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val barColor = MaterialTheme.colorScheme.primary
    val peakColor = expenseColor()
    val baseline = MaterialTheme.colorScheme.outlineVariant

    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val slot = size.width / values.size
            val barWidth = slot * 0.62f
            drawLine(
                color = baseline,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 2f
            )
            values.forEachIndexed { i, v ->
                if (v > 0) {
                    val h = (v.toFloat() / max) * (size.height - 4f)
                    drawRoundRect(
                        color = if (v == max) peakColor else barColor,
                        topLeft = Offset(i * slot + (slot - barWidth) / 2f, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 3f, barWidth / 3f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1", style = MaterialTheme.typography.labelSmall)
            Text(values.size.toString(), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Biểu đồ cột đôi (thu xanh, chi đỏ) cho 12 tháng. */
@Composable
private fun YearBarChart(income: List<Long>, expense: List<Long>) {
    val max = ((income + expense).maxOrNull() ?: 0L).coerceAtLeast(1L)
    val incomeBar = incomeColor()
    val expenseBar = expenseColor()
    val baseline = MaterialTheme.colorScheme.outlineVariant

    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(incomeBar, "Thu")
            LegendDot(expenseBar, "Chi")
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp).padding(top = 8.dp)) {
            val slot = size.width / 12f
            val barWidth = slot * 0.32f
            drawLine(
                color = baseline,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 2f
            )
            for (i in 0 until 12) {
                val left = i * slot + slot / 2f - barWidth - 1f
                val right = i * slot + slot / 2f + 1f
                if (income[i] > 0) {
                    val h = (income[i].toFloat() / max) * (size.height - 4f)
                    drawRoundRect(
                        color = incomeBar,
                        topLeft = Offset(left, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 3f, barWidth / 3f)
                    )
                }
                if (expense[i] > 0) {
                    val h = (expense[i].toFloat() / max) * (size.height - 4f)
                    drawRoundRect(
                        color = expenseBar,
                        topLeft = Offset(right, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 3f, barWidth / 3f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            for (m in 1..12) {
                Text(
                    text = m.toString(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            modifier = Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}
