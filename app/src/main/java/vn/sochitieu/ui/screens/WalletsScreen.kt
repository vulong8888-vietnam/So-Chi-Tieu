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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.sochitieu.MainViewModel
import vn.sochitieu.data.Money
import vn.sochitieu.data.TransferEntity
import vn.sochitieu.data.WalletBalance
import vn.sochitieu.data.WalletEntity
import vn.sochitieu.ui.theme.expenseColor
import vn.sochitieu.ui.theme.incomeColor
import java.time.LocalDate

private val WalletEmojis = listOf(
    "💵", "🏦", "💳", "📱", "👛", "🐷", "💰", "🪙", "🏧", "🧾", "🎯", "🏠"
)

private val WalletColors = listOf(
    0xFF4DB6ACL, 0xFF64B5F6L, 0xFF7986CBL, 0xFFBA68C8L, 0xFFF06292L,
    0xFFE57373L, 0xFFFFB74DL, 0xFFFFD54FL, 0xFF81C784L, 0xFF90A4AEL
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val balances by vm.walletBalances.collectAsStateWithLifecycle()
    val transfers by vm.transfers.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WalletEntity?>(null) }
    var toDelete by remember { mutableStateOf<WalletEntity?>(null) }
    var showTransfer by remember { mutableStateOf(false) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val walletById = remember(balances) { balances.associateBy { it.wallet.id } }
    val total = balances.sumOf { it.balance }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ví") },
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
            }) { Icon(Icons.Default.Add, contentDescription = "Thêm ví") }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "total") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Tổng tài sản", style = MaterialTheme.typography.labelLarge)
                        Text(
                            Money.format(total),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (balances.size > 1) {
                item(key = "transfer-btn") {
                    OutlinedButton(
                        onClick = { showTransfer = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("⇄  Chuyển tiền giữa các ví") }
                }
            }
            items(balances, key = { "w${it.wallet.id}" }) { b ->
                WalletRow(
                    b = b,
                    onEdit = {
                        editing = b.wallet
                        showDialog = true
                    },
                    onDelete = { toDelete = b.wallet }
                )
            }
            if (transfers.isNotEmpty()) {
                item(key = "transfers-title") {
                    Text(
                        "Lịch sử chuyển tiền",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(transfers, key = { "t${it.id}" }) { t ->
                    TransferRow(
                        t = t,
                        from = walletById[t.fromWalletId]?.wallet,
                        to = walletById[t.toWalletId]?.wallet,
                        onDelete = { vm.deleteTransfer(t.id) }
                    )
                }
            }
        }
    }

    if (showDialog) {
        WalletDialog(
            initial = editing,
            onDismiss = { showDialog = false },
            onSave = {
                vm.saveWallet(it)
                showDialog = false
            }
        )
    }

    if (showTransfer) {
        TransferDialog(
            wallets = balances.map { it.wallet },
            onDismiss = { showTransfer = false },
            onSave = { from, to, amount, note ->
                vm.saveTransfer(from, to, amount, note, LocalDate.now().toEpochDay())
                showTransfer = false
            }
        )
    }

    toDelete?.let { w ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Xóa ví \"${w.name}\"?") },
            text = { Text("Chỉ xóa được khi ví chưa có giao dịch, khoản định kỳ hay lần chuyển tiền nào, và phải còn ít nhất một ví.") },
            confirmButton = {
                TextButton(onClick = {
                    toDelete = null
                    vm.deleteWallet(w) { ok ->
                        if (!ok) {
                            scope.launch {
                                snackbar.showSnackbar("Không xóa được: ví đang được dùng hoặc là ví cuối cùng.")
                            }
                        }
                    }
                }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun WalletRow(b: WalletBalance, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(icon = b.wallet.icon, color = b.wallet.color, size = 44.dp)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(b.wallet.name, fontWeight = FontWeight.Medium)
                Text(
                    Money.format(b.balance),
                    fontWeight = FontWeight.SemiBold,
                    color = if (b.balance < 0) expenseColor() else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Thu " + Money.format(b.income) + " · Chi " + Money.format(b.expense),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Sửa") }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Xóa") }
        }
    }
}

@Composable
private fun TransferRow(t: TransferEntity, from: WalletEntity?, to: WalletEntity?, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "${from?.icon ?: "👛"} ${from?.name ?: "?"}  →  ${to?.icon ?: "👛"} ${to?.name ?: "?"}",
                fontWeight = FontWeight.Medium
            )
            Text(
                Money.dateText(t.dateEpochDay) + if (t.note.isNotBlank()) " · " + t.note else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(Money.format(t.amount), fontWeight = FontWeight.SemiBold, color = incomeColor())
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Xóa lần chuyển") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletDialog(initial: WalletEntity?, onDismiss: () -> Unit, onSave: (WalletEntity) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var icon by rememberSaveable { mutableStateOf(initial?.icon ?: WalletEmojis.first()) }
    var color by rememberSaveable { mutableStateOf(initial?.color ?: WalletColors.first()) }
    var balanceText by rememberSaveable {
        mutableStateOf(initial?.initialBalance?.takeIf { it != 0L }?.toString() ?: "")
    }
    val balance = if (balanceText.isBlank()) 0L else Money.parse(balanceText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Ví mới" else "Sửa ví") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên ví") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { input ->
                        balanceText = input.filter { it.isDigit() || it in ".,kKtTrRmM" }
                    },
                    label = { Text("Số dư ban đầu") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = balance == null,
                    supportingText = {
                        Text(if (balance == null) "Số tiền không hợp lệ" else "= " + Money.format(balance))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Biểu tượng", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletEmojis.forEach { e ->
                        Text(
                            text = e,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (e == icon) MaterialTheme.colorScheme.primaryContainer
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
                    WalletColors.forEach { c ->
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
                                .clickable { color = c }
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && balance != null,
                onClick = {
                    onSave(
                        WalletEntity(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            icon = icon,
                            color = color,
                            initialBalance = balance ?: 0L,
                            sortOrder = initial?.sortOrder ?: 0
                        )
                    )
                }
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransferDialog(
    wallets: List<WalletEntity>,
    onDismiss: () -> Unit,
    onSave: (from: Long, to: Long, amount: Long, note: String) -> Unit
) {
    var fromId by rememberSaveable { mutableStateOf(wallets.first().id) }
    var toId by rememberSaveable { mutableStateOf(wallets.getOrElse(1) { wallets.first() }.id) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val amount = Money.parse(amountText)?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chuyển tiền") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Từ ví", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    wallets.forEach { w ->
                        FilterChip(
                            selected = w.id == fromId,
                            onClick = { fromId = w.id },
                            label = { Text("${w.icon} ${w.name}") }
                        )
                    }
                }
                Text("Đến ví", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    wallets.forEach { w ->
                        FilterChip(
                            selected = w.id == toId,
                            onClick = { toId = w.id },
                            label = { Text("${w.icon} ${w.name}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() || it in ".,kKtTrRmM" }
                    },
                    label = { Text("Số tiền") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = amountText.isNotBlank() && amount == null,
                    supportingText = {
                        when {
                            fromId == toId -> Text("Hãy chọn hai ví khác nhau")
                            amount != null -> Text("= " + Money.format(amount))
                            else -> Text("Gõ nhanh: 500k, 2tr")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Ghi chú (không bắt buộc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = amount != null && fromId != toId,
                onClick = { onSave(fromId, toId, amount ?: 0L, note.trim()) }
            ) { Text("Chuyển") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
