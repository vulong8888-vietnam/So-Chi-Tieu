package vn.sochitieu.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import vn.sochitieu.MainViewModel
import vn.sochitieu.reminder.ReminderPrefs
import vn.sochitieu.reminder.ReminderScheduler
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun say(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    val prefs = remember { ReminderPrefs(context) }
    var enabled by remember { mutableStateOf(prefs.enabled) }
    var hour by remember { mutableStateOf(prefs.hour) }
    var minute by remember { mutableStateOf(prefs.minute) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    fun applyReminder() {
        prefs.enabled = enabled
        prefs.hour = hour
        prefs.minute = minute
        ReminderScheduler.apply(context)
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        enabled = granted
        applyReminder()
        say(
            if (granted) "Đã bật nhắc nhở hằng ngày."
            else "Cần cho phép thông báo trong Cài đặt của điện thoại để nhắc nhở hoạt động."
        )
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.exportBackup(uri) { say(it) } }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) vm.exportCsv(uri) { say(it) } }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.importBackup(uri) { say(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cài đặt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsCard("Nhắc nhở hằng ngày") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nhắc ghi chi tiêu", fontWeight = FontWeight.Medium)
                        Text(
                            "Hỏi \"Hôm nay bạn đã ghi chi tiêu chưa?\". Chỉ nhắc khi hôm nay " +
                                "bạn chưa ghi giao dịch nào.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { on ->
                            if (!on) {
                                enabled = false
                                applyReminder()
                            } else if (
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                enabled = true
                                applyReminder()
                            }
                        }
                    )
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    enabled = enabled
                ) { Text("Giờ nhắc: %02d:%02d".format(hour, minute)) }
            }

            SettingsCard("Sao lưu và xuất dữ liệu") {
                Button(
                    onClick = { backupLauncher.launch("SoChiTieu-backup-${LocalDate.now()}.json") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Sao lưu dữ liệu") }
                OutlinedButton(
                    onClick = { showRestoreConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Khôi phục từ file sao lưu") }
                OutlinedButton(
                    onClick = { csvLauncher.launch("SoChiTieu-giaodich-${LocalDate.now()}.csv") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Xuất giao dịch ra CSV (mở bằng Excel)") }
                Text(
                    "File sao lưu gồm giao dịch, danh mục, ngân sách và khoản định kỳ. " +
                        "Bạn chọn nơi lưu (bộ nhớ máy, Google Drive...) và tự giữ file ở nơi an toàn. " +
                        "Muốn chuyển sang máy mới, hãy khôi phục từ file này.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    hour = state.hour
                    minute = state.minute
                    showTimePicker = false
                    applyReminder()
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Hủy") }
            }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("Khôi phục dữ liệu?") },
            text = {
                Text(
                    "Toàn bộ dữ liệu hiện tại trong app sẽ bị thay bằng nội dung file sao lưu. " +
                        "Nếu cần, hãy sao lưu dữ liệu hiện tại trước."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreConfirm = false
                    restoreLauncher.launch(arrayOf("*/*"))
                }) { Text("Chọn file") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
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
