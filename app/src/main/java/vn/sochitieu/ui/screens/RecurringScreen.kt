package vn.sochitieu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.Frequency
import vn.sochitieu.data.Money
import vn.sochitieu.data.RecurringEntity
import vn.sochitieu.data.TxType
import vn.sochitieu.data.describeSchedule
import vn.sochitieu.data.frequencyLabel
import vn.sochitieu.data.nextOccurrence
import vn.sochitieu.ui.theme.expenseColor
import vn.sochitieu.ui.theme.incomeColor
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

// ---------------------------------------------------------------- Danh sách

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val rules by vm.recurring.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val today = LocalDate.now().toEpochDay()
    val income = incomeColor()
    val expense = expenseColor()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chi tiêu định kỳ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Thêm khoản định kỳ")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (rules.isEmpty()) {
                item {
                    Text(
                        "Chưa có khoản định kỳ nào.\nThêm tiền nhà, internet, gói đăng ký, lương...\n" +
                            "App sẽ tự ghi giao dịch khi đến ngày.",
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(rules, key = { it.id }) { r ->
                val category = categoryById[r.categoryId]
                Card(modifier = Modifier.fillMaxWidth().clickable { onEdit(r.id) }) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(
                            icon = category?.icon ?: "❓",
                            color = category?.color ?: 0xFF90A4AEL,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(category?.name ?: "Danh mục đã xóa", fontWeight = FontWeight.Medium)
                            if (r.note.isNotBlank()) {
                                Text(
                                    r.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                describeSchedule(r.frequency, r.startEpochDay),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (!r.active) {
                                    "Đang tạm dừng"
                                } else {
                                    nextOccurrence(r, today)
                                        ?.let { "Lần tới: " + Money.dateText(it) } ?: ""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val isIncome = r.type == TxType.INCOME
                            Text(
                                (if (isIncome) "+" else "-") + Money.format(r.amount),
                                color = if (isIncome) income else expense,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = r.active,
                                onCheckedChange = { vm.setRecurringActive(r, it) }
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "Giao dịch được tự thêm mỗi khi bạn mở app, kể cả những ngày đã qua nếu " +
                        "bạn chưa mở app trong lúc đó. Giao dịch đã tạo có thể sửa hoặc xóa như bình thường.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Thêm / sửa

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun RecurringEditScreen(vm: MainViewModel, id: Long, onDone: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()

    var loaded by rememberSaveable { mutableStateOf(id == 0L) }
    var isIncome by rememberSaveable { mutableStateOf(false) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf(0L) }
    var note by rememberSaveable { mutableStateOf("") }
    var frequencyName by rememberSaveable { mutableStateOf(Frequency.MONTHLY.name) }
    var startDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var lastGenerated by rememberSaveable { mutableStateOf(0L) }
    var active by rememberSaveable { mutableStateOf(true) }
    var walletId by rememberSaveable { mutableStateOf(vm.lastWalletId()) }
    var showPicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (!loaded) {
            vm.getRecurring(id)?.let { r ->
                isIncome = r.type == TxType.INCOME
                amountText = r.amount.toString()
                categoryId = r.categoryId
                note = r.note
                frequencyName = r.frequency.name
                startDay = r.startEpochDay
                lastGenerated = r.lastGeneratedEpochDay
                active = r.active
                walletId = r.walletId
            }
            loaded = true
        }
    }

    val frequency = Frequency.valueOf(frequencyName)
    val type = if (isIncome) TxType.INCOME else TxType.EXPENSE
    val visibleCategories = categories.filter { it.type == type }
    val selectedCategoryId =
        categoryId.takeIf { cid -> visibleCategories.any { it.id == cid } }
            ?: visibleCategories.firstOrNull()?.id
    val selectedWalletId =
        walletId.takeIf { wid -> wallets.any { it.id == wid } } ?: wallets.firstOrNull()?.id
    val amount = Money.parse(amountText)
    val noteBringIntoView = remember { BringIntoViewRequester() }
    val noteScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (id == 0L) "Thêm khoản định kỳ" else "Sửa khoản định kỳ") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (id != 0L) {
                        IconButton(onClick = { showDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isIncome,
                    onClick = { isIncome = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("Chi tiêu") }
                SegmentedButton(
                    selected = isIncome,
                    onClick = { isIncome = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("Thu nhập") }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() || it in ".,kKtTrRmM" }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Số tiền mỗi lần") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = amountText.isNotBlank() && amount == null,
                    supportingText = {
                        when {
                            amount != null -> Text("= " + Money.format(amount))
                            amountText.isNotBlank() -> Text("Số tiền không hợp lệ")
                            else -> Text("Gõ nhanh: 3tr, 500k")
                        }
                    }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("000", "k", "tr").forEach { suffix ->
                        AssistChip(onClick = { amountText += suffix }, label = { Text(suffix) })
                    }
                    AssistChip(onClick = { amountText = "" }, label = { Text("Xóa") })
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Danh mục", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleCategories.forEach { c ->
                        FilterChip(
                            selected = c.id == selectedCategoryId,
                            onClick = { categoryId = c.id },
                            label = { Text("${c.icon} ${c.name}") }
                        )
                    }
                }
            }

            if (wallets.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ví", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = w.id == selectedWalletId,
                                onClick = { walletId = w.id },
                                label = { Text("${w.icon} ${w.name}") }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lặp lại", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Frequency.values().forEach { f ->
                        FilterChip(
                            selected = f == frequency,
                            onClick = { frequencyName = f.name },
                            label = { Text(frequencyLabel(f)) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bắt đầu từ ngày", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(onClick = { showPicker = true }) {
                        Text(Money.dateText(startDay))
                    }
                    AssistChip(
                        onClick = { startDay = LocalDate.now().toEpochDay() },
                        label = { Text("Hôm nay") }
                    )
                }
                Text(
                    describeSchedule(frequency, startDay) +
                        if (startDay <= LocalDate.now().toEpochDay()) {
                            ". Các lần đến hạn từ ngày bắt đầu sẽ được ghi ngay."
                        } else {
                            ". Giao dịch đầu tiên sẽ được ghi vào ngày bắt đầu."
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(noteBringIntoView)
                    .onFocusEvent { state ->
                        if (state.isFocused) {
                            noteScope.launch {
                                delay(350) // chờ bàn phím mở hết rồi mới cuộn
                                noteBringIntoView.bringIntoView()
                            }
                        }
                    },
                label = { Text("Ghi chú, ví dụ: Tiền nhà") },
                singleLine = true
            )

            Button(
                onClick = {
                    val a = amount
                    val c = selectedCategoryId
                    val w = selectedWalletId
                    if (a != null && c != null && w != null) {
                        vm.saveRecurring(
                            RecurringEntity(
                                id = id,
                                amount = a,
                                type = type,
                                categoryId = c,
                                note = note.trim(),
                                frequency = frequency,
                                startEpochDay = startDay,
                                lastGeneratedEpochDay = if (id == 0L) startDay - 1 else lastGenerated,
                                active = active,
                                walletId = w
                            )
                        )
                        onDone()
                    }
                },
                enabled = amount != null && selectedCategoryId != null && selectedWalletId != null,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Lưu") }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = startDay * MILLIS_PER_DAY)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { startDay = it / MILLIS_PER_DAY }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Hủy") } }
        ) { DatePicker(state = state) }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Xóa khoản định kỳ?") },
            text = {
                Text("Các giao dịch đã được tạo trước đó vẫn được giữ lại, chỉ dừng tạo thêm.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.deleteRecurring(id)
                    onDone()
                }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Hủy") } }
        )
    }
}
