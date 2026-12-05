package vn.sochitieu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.Money
import vn.sochitieu.data.TransactionEntity
import vn.sochitieu.data.TxType
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun EditScreen(vm: MainViewModel, id: Long, onDone: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()

    var loaded by rememberSaveable { mutableStateOf(id == 0L) }
    var isIncome by rememberSaveable { mutableStateOf(false) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf(0L) }
    var note by rememberSaveable { mutableStateOf("") }
    var epochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var createdAt by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var walletId by rememberSaveable { mutableStateOf(vm.lastWalletId()) }
    var showPicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (!loaded) {
            vm.getTransaction(id)?.let { t ->
                isIncome = t.type == TxType.INCOME
                amountText = t.amount.toString()
                categoryId = t.categoryId
                note = t.note
                epochDay = t.dateEpochDay
                createdAt = t.createdAt
                walletId = t.walletId
            }
            loaded = true
        }
    }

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
                title = { Text(if (id == 0L) "Thêm giao dịch" else "Sửa giao dịch") },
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
                    label = { Text("Số tiền") },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 24.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = amountText.isNotBlank() && amount == null,
                    supportingText = {
                        when {
                            amount != null -> Text("= " + Money.format(amount))
                            amountText.isNotBlank() -> Text("Số tiền không hợp lệ")
                            else -> Text("Gõ nhanh: 50k, 1.5tr")
                        }
                    }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("000", "k", "tr").forEach { suffix ->
                        AssistChip(
                            onClick = { amountText += suffix },
                            label = { Text(suffix) }
                        )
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
                Text("Ngày", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(onClick = { showPicker = true }) {
                        Text(Money.dateText(epochDay))
                    }
                    AssistChip(
                        onClick = { epochDay = LocalDate.now().toEpochDay() },
                        label = { Text("Hôm nay") }
                    )
                    AssistChip(
                        onClick = { epochDay = LocalDate.now().toEpochDay() - 1 },
                        label = { Text("Hôm qua") }
                    )
                }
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
                label = { Text("Ghi chú (không bắt buộc)") },
                singleLine = true
            )

            Button(
                onClick = {
                    val a = amount
                    val c = selectedCategoryId
                    val w = selectedWalletId
                    if (a != null && c != null && w != null) {
                        vm.rememberWallet(w)
                        vm.saveTransaction(
                            TransactionEntity(
                                id = id,
                                amount = a,
                                type = type,
                                categoryId = c,
                                note = note.trim(),
                                dateEpochDay = epochDay,
                                createdAt = createdAt,
                                walletId = w
                            )
                        )
                        onDone()
                    }
                },
                enabled = amount != null && selectedCategoryId != null && selectedWalletId != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) { Text("Lưu") }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay * MILLIS_PER_DAY)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { epochDay = it / MILLIS_PER_DAY }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Hủy") }
            }
        ) { DatePicker(state = state) }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Xóa giao dịch?") },
            text = { Text("Giao dịch này sẽ bị xóa vĩnh viễn.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.deleteTransaction(id)
                    onDone()
                }) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Hủy") }
            }
        )
    }
}
