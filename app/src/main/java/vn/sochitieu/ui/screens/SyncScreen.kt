package vn.sochitieu.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.sochitieu.MainViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(vm: MainViewModel, onBack: () -> Unit) {
    val state by vm.syncState.collectAsStateWithLifecycle()

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        vm.onConsentResult(result.resultCode == android.app.Activity.RESULT_OK)
    }

    // Google cần người dùng chọn tài khoản/đồng ý: mở màn hình của hệ thống.
    LaunchedEffect(state.consent) {
        state.consent?.let { pending ->
            vm.consentLaunched()
            consentLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Đồng bộ Google Drive") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Dùng chung dữ liệu trên nhiều điện thoại", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Mỗi máy nhập chi tiêu xong, app tự gộp vào một bản chung trên Google Drive của bạn " +
                            "và kéo giao dịch của các máy khác về. Không giao dịch nào bị mất: " +
                            "nhiều máy cùng nhập thì cộng dồn, cùng sửa một khoản thì lấy bản sửa sau cùng.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Dữ liệu nằm trong thư mục ẩn dành riêng cho app, không lẫn với file khác trong Drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!state.enabled) {
                Button(
                    onClick = vm::enableSync,
                    enabled = !state.running,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Đăng nhập Google và bật đồng bộ") }
                Text(
                    "Trên máy khác: cài app, vào màn hình này và đăng nhập cùng tài khoản Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Đồng bộ đang bật", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (state.lastSyncAt == 0L) "Chưa đồng bộ lần nào"
                            else "Lần cuối: " + Instant.ofEpochMilli(state.lastSyncAt)
                                .atZone(ZoneId.systemDefault()).format(TimeFormat),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (state.message.isNotBlank()) {
                            Text(
                                state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Button(
                    onClick = { vm.syncNow(manual = true) },
                    enabled = !state.running,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.running) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 8.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(if (state.running) "Đang đồng bộ…" else "Đồng bộ ngay")
                }
                OutlinedButton(
                    onClick = vm::disableSync,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Tắt đồng bộ") }
                Text(
                    "Tắt đồng bộ không xóa dữ liệu trên máy này hay trên Drive. " +
                        "App tự đồng bộ khi mở và vài giây sau mỗi lần bạn thêm, sửa, xóa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!state.enabled && state.message.isNotBlank()) {
                Text(state.message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
