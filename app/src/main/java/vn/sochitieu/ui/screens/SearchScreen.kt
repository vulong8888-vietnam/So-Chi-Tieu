package vn.sochitieu.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.CategoryEntity
import vn.sochitieu.data.WalletEntity
import vn.sochitieu.data.Money
import vn.sochitieu.data.SearchFilter
import vn.sochitieu.data.TxType
import vn.sochitieu.data.last30DaysRange
import vn.sochitieu.data.thisMonthRange
import vn.sochitieu.data.thisYearRange

private const val MILLIS_PER_DAY = 86_400_000L

/** Một lựa chọn khoảng ngày có sẵn: nhãn và (từ ngày, đến ngày), null là không giới hạn. */
private data class DatePreset(val label: String, val from: Long?, val to: Long?)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(vm: MainViewModel, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val filter by vm.searchFilter.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()

    // Ô nhập giữ trạng thái riêng để gõ mượt; mỗi lần đổi thì đẩy sang bộ lọc.
    var queryText by rememberSaveable { mutableStateOf(vm.searchFilter.value.query) }
    var showCategories by remember { mutableStateOf(false) }
    var showWallets by remember { mutableStateOf(false) }
    var showAmount by remember { mutableStateOf(false) }
    var showRange by remember { mutableStateOf(false) }

    val groups = remember(results) { results.groupBy { it.dateEpochDay }.toList() }
    val income = results.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense = results.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    val presets = listOf(
        DatePreset("Tất cả", null, null),
        thisMonthRange().let { DatePreset("Tháng này", it.first, it.second) },
        last30DaysRange().let { DatePreset("30 ngày", it.first, it.second) },
        thisYearRange().let { DatePreset("Năm nay", it.first, it.second) }
    )
    val matchedPreset = presets.firstOrNull { it.from == filter.fromDay && it.to == filter.toDay }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tìm kiếm") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (filter.isActive) {
                        TextButton(onClick = {
                            vm.clearSearchFilter()
                            queryText = ""
                        }) { Text("Xóa lọc") }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = queryText,
                onValueChange = { text ->
                    queryText = text
                    vm.updateSearchFilter { it.copy(query = text) }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text("Ghi chú, danh mục hoặc số tiền (vd: 50k)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (queryText.isNotEmpty()) {
                        IconButton(onClick = {
                            queryText = ""
                            vm.updateSearchFilter { it.copy(query = "") }
                        }) { Icon(Icons.Default.Clear, contentDescription = "Xóa từ khóa") }
                    }
                },
                singleLine = true
            )

            // Hàng 1: loại giao dịch, danh mục, số tiền
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter.type == null,
                    onClick = { vm.updateSearchFilter { it.copy(type = null) } },
                    label = { Text("Tất cả") }
                )
                FilterChip(
                    selected = filter.type == TxType.EXPENSE,
                    onClick = { vm.updateSearchFilter { it.copy(type = TxType.EXPENSE) } },
                    label = { Text("Chi tiêu") }
                )
                FilterChip(
                    selected = filter.type == TxType.INCOME,
                    onClick = { vm.updateSearchFilter { it.copy(type = TxType.INCOME) } },
                    label = { Text("Thu nhập") }
                )
                FilterChip(
                    selected = filter.categoryIds.isNotEmpty(),
                    onClick = { showCategories = true },
                    label = {
                        Text(
                            if (filter.categoryIds.isEmpty()) "Danh mục"
                            else "Danh mục (${filter.categoryIds.size})"
                        )
                    }
                )
                if (wallets.size > 1) {
                    FilterChip(
                        selected = filter.walletIds.isNotEmpty(),
                        onClick = { showWallets = true },
                        label = {
                            Text(
                                if (filter.walletIds.isEmpty()) "Ví"
                                else "Ví (${filter.walletIds.size})"
                            )
                        }
                    )
                }
                FilterChip(
                    selected = filter.minAmount != null || filter.maxAmount != null,
                    onClick = { showAmount = true },
                    label = { Text(amountLabel(filter)) }
                )
            }

            // Hàng 2: khoảng ngày
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { p ->
                    FilterChip(
                        selected = p === matchedPreset,
                        onClick = {
                            vm.updateSearchFilter { it.copy(fromDay = p.from, toDay = p.to) }
                        },
                        label = { Text(p.label) }
                    )
                }
                FilterChip(
                    selected = matchedPreset == null,
                    onClick = { showRange = true },
                    label = {
                        Text(
                            if (matchedPreset == null) rangeLabel(filter.fromDay, filter.toDay)
                            else "Chọn ngày…"
                        )
                    }
                )
            }

            Text(
                text = "${results.size} giao dịch · Thu ${Money.format(income)} · Chi ${Money.format(expense)}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (results.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = if (filter.isActive) "Không tìm thấy giao dịch phù hợp."
                            else "Chưa có giao dịch nào.",
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                groups.forEach { (day, list) ->
                    item(key = "d$day") {
                        Column {
                            DayHeader(day, list)
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
                                        showWallet = wallets.size > 1,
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

    if (showCategories) {
        CategoryFilterDialog(
            categories = categories,
            selected = filter.categoryIds,
            onApply = { ids ->
                vm.updateSearchFilter { it.copy(categoryIds = ids) }
                showCategories = false
            },
            onDismiss = { showCategories = false }
        )
    }

    if (showWallets) {
        WalletFilterDialog(
            wallets = wallets,
            selected = filter.walletIds,
            onApply = { ids ->
                vm.updateSearchFilter { it.copy(walletIds = ids) }
                showWallets = false
            },
            onDismiss = { showWallets = false }
        )
    }

    if (showAmount) {
        AmountFilterDialog(
            min = filter.minAmount,
            max = filter.maxAmount,
            onApply = { min, max ->
                vm.updateSearchFilter { it.copy(minAmount = min, maxAmount = max) }
                showAmount = false
            },
            onDismiss = { showAmount = false }
        )
    }

    if (showRange) {
        val state = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showRange = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedStartDateMillis != null,
                    onClick = {
                        val start = state.selectedStartDateMillis
                        val end = state.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            vm.updateSearchFilter {
                                it.copy(
                                    fromDay = start / MILLIS_PER_DAY,
                                    toDay = end / MILLIS_PER_DAY
                                )
                            }
                        }
                        showRange = false
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showRange = false }) { Text("Hủy") } }
        ) {
            DateRangePicker(state = state, modifier = Modifier.height(500.dp))
        }
    }
}

private fun amountLabel(f: SearchFilter): String {
    val min = f.minAmount
    val max = f.maxAmount
    return when {
        min != null && max != null ->
            "Số tiền: " + Money.format(min).removeSuffix(" ₫") + " – " + Money.format(max)
        min != null -> "Số tiền: từ " + Money.format(min)
        max != null -> "Số tiền: đến " + Money.format(max)
        else -> "Số tiền"
    }
}

private fun rangeLabel(from: Long?, to: Long?): String = when {
    from != null && to != null && from == to -> Money.dateText(from)
    from != null && to != null -> Money.dateText(from) + " – " + Money.dateText(to)
    from != null -> "Từ " + Money.dateText(from)
    to != null -> "Đến " + Money.dateText(to)
    else -> "Chọn ngày…"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletFilterDialog(
    wallets: List<WalletEntity>,
    selected: Set<Long>,
    onApply: (Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var picked by remember { mutableStateOf(selected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lọc theo ví") },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                wallets.forEach { w ->
                    FilterChip(
                        selected = w.id in picked,
                        onClick = { picked = if (w.id in picked) picked - w.id else picked + w.id },
                        label = { Text("${w.icon} ${w.name}") }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(picked) }) { Text("Áp dụng") } },
        dismissButton = {
            Row {
                TextButton(onClick = { picked = emptySet() }) { Text("Bỏ chọn") }
                TextButton(onClick = onDismiss) { Text("Hủy") }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryFilterDialog(
    categories: List<CategoryEntity>,
    selected: Set<Long>,
    onApply: (Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var picked by remember { mutableStateOf(selected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lọc theo danh mục") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(TxType.EXPENSE to "Chi tiêu", TxType.INCOME to "Thu nhập").forEach { (type, title) ->
                    Text(title, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.filter { it.type == type }.forEach { c ->
                            FilterChip(
                                selected = c.id in picked,
                                onClick = {
                                    picked = if (c.id in picked) picked - c.id else picked + c.id
                                },
                                label = { Text("${c.icon} ${c.name}") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(picked) }) { Text("Áp dụng") } },
        dismissButton = {
            Row {
                TextButton(onClick = { picked = emptySet() }) { Text("Bỏ chọn") }
                TextButton(onClick = onDismiss) { Text("Hủy") }
            }
        }
    )
}

@Composable
private fun AmountFilterDialog(
    min: Long?,
    max: Long?,
    onApply: (Long?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var minText by remember { mutableStateOf(min?.toString() ?: "") }
    var maxText by remember { mutableStateOf(max?.toString() ?: "") }

    val minValue = if (minText.isBlank()) null else Money.parse(minText)
    val maxValue = if (maxText.isBlank()) null else Money.parse(maxText)
    val minInvalid = minText.isNotBlank() && minValue == null
    val maxInvalid = maxText.isNotBlank() && maxValue == null
    val rangeInvalid = minValue != null && maxValue != null && minValue > maxValue

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lọc theo số tiền") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minText,
                    onValueChange = { input ->
                        minText = input.filter { it.isDigit() || it in ".,kKtTrRmM" }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Từ số tiền") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = minInvalid || rangeInvalid,
                    supportingText = {
                        when {
                            minInvalid -> Text("Số tiền không hợp lệ")
                            minValue != null -> Text("= " + Money.format(minValue))
                            else -> Text("Để trống nếu không giới hạn")
                        }
                    }
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { input ->
                        maxText = input.filter { it.isDigit() || it in ".,kKtTrRmM" }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Đến số tiền") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = maxInvalid || rangeInvalid,
                    supportingText = {
                        when {
                            maxInvalid -> Text("Số tiền không hợp lệ")
                            rangeInvalid -> Text("\"Từ\" phải nhỏ hơn hoặc bằng \"Đến\"")
                            maxValue != null -> Text("= " + Money.format(maxValue))
                            else -> Text("Gõ nhanh: 50k, 2tr")
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !minInvalid && !maxInvalid && !rangeInvalid,
                onClick = { onApply(minValue, maxValue) }
            ) { Text("Áp dụng") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onApply(null, null) }) { Text("Bỏ lọc") }
                TextButton(onClick = onDismiss) { Text("Hủy") }
            }
        }
    )
}
