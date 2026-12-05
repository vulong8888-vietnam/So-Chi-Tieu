package vn.sochitieu

import android.app.Application
import android.app.PendingIntent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import vn.sochitieu.sync.AuthResult
import vn.sochitieu.sync.DriveAuth
import vn.sochitieu.sync.DriveException
import vn.sochitieu.sync.SyncEngine
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.sochitieu.data.AppDatabase
import vn.sochitieu.data.BackupManager
import vn.sochitieu.data.BudgetEntity
import vn.sochitieu.data.CategoryEntity
import vn.sochitieu.data.DefaultCategories
import vn.sochitieu.data.DefaultWallet
import vn.sochitieu.data.DEFAULT_WALLET_ID
import vn.sochitieu.data.TombstoneEntity
import vn.sochitieu.data.TransferEntity
import vn.sochitieu.data.WalletBalance
import vn.sochitieu.data.WalletEntity
import vn.sochitieu.data.computeWalletBalances
import vn.sochitieu.data.MonthSummary
import vn.sochitieu.data.RecurringEngine
import vn.sochitieu.data.RecurringEntity
import vn.sochitieu.data.SearchFilter
import vn.sochitieu.data.TransactionEntity
import vn.sochitieu.data.TxItem
import vn.sochitieu.data.TxType
import vn.sochitieu.data.YearSummary
import vn.sochitieu.data.applySearchFilter
import vn.sochitieu.data.summarizeMonth
import vn.sochitieu.data.summarizeYear
import java.time.LocalDate
import java.time.YearMonth

/** Trạng thái đồng bộ Google Drive hiển thị ở màn Đồng bộ. */
data class SyncUiState(
    val enabled: Boolean = false,
    val running: Boolean = false,
    val lastSyncAt: Long = 0L,
    val message: String = "",
    /** Khác null khi cần mở màn hình đăng nhập/đồng ý của Google. */
    val consent: PendingIntent? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val dao = db.dao()

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> =
        dao.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TxItem>> =
        _month
            .flatMapLatest { m ->
                dao.observeTransactions(m.atDay(1).toEpochDay(), m.atEndOfMonth().toEpochDay())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- Dấu xóa cho đồng bộ ----

    private suspend fun tombstone(syncId: String, kind: String) {
        dao.insertTombstone(TombstoneEntity(syncId, kind, System.currentTimeMillis()))
    }

    private suspend fun budgetKey(categoryId: Long): String =
        "budget-" + (if (categoryId == 0L) "overall" else dao.getCategory(categoryId)?.syncId ?: "unknown")

    // ---- Ví và chuyển tiền ----

    val wallets: StateFlow<List<WalletEntity>> =
        dao.observeWallets()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transfers: StateFlow<List<TransferEntity>> =
        dao.observeTransfers()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Số dư hiện tại của từng ví (tính trên toàn bộ lịch sử). */
    val walletBalances: StateFlow<List<WalletBalance>> =
        combine(dao.observeWallets(), dao.observeWalletTypeSums(), dao.observeTransfers()) { w, s, t ->
            computeWalletBalances(w, s, t)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val prefs = app.getSharedPreferences("wallet_prefs", android.content.Context.MODE_PRIVATE)

    /** Ví dùng gần nhất, làm mặc định khi thêm giao dịch mới. */
    fun lastWalletId(): Long = prefs.getLong("last_wallet", DEFAULT_WALLET_ID)

    fun rememberWallet(id: Long) {
        prefs.edit().putLong("last_wallet", id).apply()
    }

    fun saveWallet(w: WalletEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (w.id == 0L) {
                dao.insertWallet(w.copy(sortOrder = dao.walletCount(), updatedAt = now))
            } else {
                val old = dao.getWallet(w.id)
                dao.updateWallet(w.copy(syncId = old?.syncId ?: w.syncId, updatedAt = now))
            }
        }
    }

    /** Gọi [onResult] với false nếu ví còn giao dịch/định kỳ/chuyển tiền hoặc là ví cuối cùng. */
    fun deleteWallet(w: WalletEntity, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val inUse = dao.countTransactionsByWallet(w.id) > 0 ||
                dao.countRecurringByWallet(w.id) > 0 ||
                dao.countTransfersByWallet(w.id) > 0
            if (inUse || dao.walletCount() <= 1) {
                onResult(false)
            } else {
                dao.deleteWallet(w.id)
                tombstone(dao.getWallet(w.id)?.syncId ?: w.syncId, "wallet")
                if (lastWalletId() == w.id) rememberWallet(dao.getAllWallets().first().id)
                onResult(true)
            }
        }
    }

    fun saveTransfer(from: Long, to: Long, amount: Long, note: String, day: Long) {
        if (from == to || amount <= 0) return
        viewModelScope.launch {
            dao.insertTransfer(
                TransferEntity(
                    fromWalletId = from, toWalletId = to, amount = amount,
                    note = note, dateEpochDay = day
                )
            )
        }
    }

    fun deleteTransfer(id: Long) {
        viewModelScope.launch {
            val old = dao.getTransfer(id)
            dao.deleteTransfer(id)
            if (old != null) tombstone(old.syncId, "transfer")
        }
    }

    // ---- Đồng bộ Google Drive ----

    private val syncPrefs = app.getSharedPreferences("sync_prefs", android.content.Context.MODE_PRIVATE)
    private val syncMutex = Mutex()
    private var lastSyncedStamp = -1L

    private val _syncState = MutableStateFlow(
        SyncUiState(
            enabled = syncPrefs.getBoolean("enabled", false),
            lastSyncAt = syncPrefs.getLong("last_sync", 0L)
        )
    )
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    /** Bật đồng bộ và đăng nhập Google (có thể hiện màn hình đồng ý của Google). */
    fun enableSync() {
        syncPrefs.edit().putBoolean("enabled", true).apply()
        _syncState.update { it.copy(enabled = true, message = "") }
        syncNow(manual = true)
    }

    fun disableSync() {
        syncPrefs.edit().putBoolean("enabled", false).apply()
        _syncState.update { it.copy(enabled = false, message = "", consent = null) }
    }

    /** Màn hình đồng ý của Google đã được mở; xóa yêu cầu để không mở lại. */
    fun consentLaunched() {
        _syncState.update { it.copy(consent = null) }
    }

    /** Kết quả màn hình đăng nhập của Google: đồng ý thì đồng bộ luôn, từ chối thì tắt. */
    fun onConsentResult(ok: Boolean) {
        if (ok) {
            syncNow(manual = true)
        } else {
            if (_syncState.value.lastSyncAt == 0L) disableSync()
            _syncState.update { it.copy(message = "Bạn chưa cho phép truy cập Google Drive.") }
        }
    }

    /**
     * Đồng bộ ngay. [manual] true khi người dùng bấm (được phép mở màn hình đăng nhập);
     * false khi chạy ngầm (chỉ chạy nếu đã bật). [onlyIfChanged] bỏ qua nếu dữ liệu chưa đổi
     * kể từ lần đồng bộ trước.
     */
    fun syncNow(manual: Boolean = false, onlyIfChanged: Boolean = false) {
        if (!manual && !_syncState.value.enabled) return
        viewModelScope.launch {
            syncMutex.withLock {
                if (onlyIfChanged && dao.getSyncStamp() == lastSyncedStamp) return@withLock
                runSync(manual)
            }
        }
    }

    private suspend fun runSync(manual: Boolean) {
        val before = dao.getSyncStamp()
        _syncState.update { it.copy(running = true, message = if (manual) "Đang đồng bộ…" else it.message) }
        var message: String
        var ok = false
        try {
            when (val auth = DriveAuth.authorize(getApplication())) {
                is AuthResult.Token -> {
                    withContext(Dispatchers.IO) { SyncEngine.sync(db, auth.value) }
                    ok = true
                    message = "Đã đồng bộ."
                }

                is AuthResult.NeedsConsent -> {
                    message = "Cần đăng nhập Google để đồng bộ."
                    if (manual) _syncState.update { it.copy(consent = auth.intent) }
                }

                is AuthResult.Error -> message = friendlySyncError(auth.message)
            }
        } catch (e: Exception) {
            message = friendlySyncError(e.message ?: e.toString(), e)
        }
        val now = System.currentTimeMillis()
        if (ok) {
            syncPrefs.edit().putLong("last_sync", now).apply()
            // Nếu dữ liệu đổi trong lúc đồng bộ (do gộp hoặc người dùng sửa), để lần kiểm tra sau chạy lại.
            val after = dao.getSyncStamp()
            lastSyncedStamp = if (after == before) after else before
        }
        _syncState.update {
            it.copy(
                running = false,
                message = message,
                lastSyncAt = if (ok) now else it.lastSyncAt
            )
        }
    }

    private fun friendlySyncError(raw: String, e: Throwable? = null): String = when {
        e is DriveException && e.code == 401 -> "Phiên đăng nhập hết hạn, hãy bấm Đồng bộ ngay để đăng nhập lại."
        e is DriveException && e.code == 403 &&
            (raw.contains("accessNotConfigured") || raw.contains("has not been used") ||
                raw.contains("disabled")) ->
            "Chưa bật Google Drive API trong dự án Google Cloud (xem hướng dẫn trong README)."
        e is DriveException -> "Lỗi Google Drive (${e.code}): $raw"
        e is IOException -> "Không kết nối được mạng."
        raw.contains("10:") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ->
            "Cấu hình OAuth chưa khớp (tên gói hoặc mã SHA-1). Xem hướng dẫn trong README."
        else -> "Đồng bộ lỗi: $raw"
    }

    init {
        // Tự đồng bộ vài giây sau khi dữ liệu thay đổi.
        viewModelScope.launch {
            dao.observeSyncStamp()
                .distinctUntilChanged()
                .debounce(4_000)
                .collect { syncNow(manual = false, onlyIfChanged = true) }
        }
    }

    // ---- Tìm kiếm và lọc ----

    private val _searchFilter = MutableStateFlow(SearchFilter())
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    /** Kết quả tìm kiếm trong toàn bộ lịch sử, mới nhất trước. Tự cập nhật khi dữ liệu đổi. */
    val searchResults: StateFlow<List<TxItem>> =
        _searchFilter
            .flatMapLatest { f ->
                dao.observeTransactions(f.fromDay ?: Long.MIN_VALUE, f.toDay ?: Long.MAX_VALUE)
                    .map { applySearchFilter(it, f) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateSearchFilter(transform: (SearchFilter) -> SearchFilter) {
        _searchFilter.update(transform)
    }

    fun clearSearchFilter() {
        _searchFilter.value = SearchFilter()
    }

    // ---- Chi tiêu định kỳ ----

    val recurring: StateFlow<List<RecurringEntity>> =
        dao.observeRecurring()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun getRecurring(id: Long): RecurringEntity? = dao.getRecurring(id)

    fun saveRecurring(r: RecurringEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (r.id == 0L) {
                dao.insertRecurring(r.copy(updatedAt = now))
            } else {
                val old = dao.getRecurring(r.id)
                dao.updateRecurring(r.copy(syncId = old?.syncId ?: r.syncId, updatedAt = now))
            }
            RecurringEngine.generateDue(db)
        }
    }

    fun setRecurringActive(r: RecurringEntity, active: Boolean) {
        viewModelScope.launch {
            dao.updateRecurring(r.copy(active = active, updatedAt = System.currentTimeMillis()))
            if (active) RecurringEngine.generateDue(db)
        }
    }

    fun deleteRecurring(id: Long) {
        viewModelScope.launch {
            val old = dao.getRecurring(id)
            dao.deleteRecurring(id)
            if (old != null) tombstone(old.syncId, "recurring")
        }
    }

    /** Tạo các giao dịch định kỳ đã đến hạn; gọi mỗi khi mở app. */
    fun generateRecurring() {
        viewModelScope.launch {
            RecurringEngine.generateDue(db)
            // Mỗi lần mở app: kéo dữ liệu mới từ các máy khác (nếu đã bật đồng bộ).
            syncNow(manual = false)
        }
    }

    // ---- Sao lưu, khôi phục, xuất CSV ----

    fun exportBackup(uri: Uri, onDone: (String) -> Unit) {
        writeToUri(uri, "Đã sao lưu dữ liệu.", onDone) { BackupManager.exportJson(db) }
    }

    fun exportCsv(uri: Uri, onDone: (String) -> Unit) {
        writeToUri(uri, "Đã xuất file CSV.", onDone) {
            BackupManager.buildCsv(dao.getAllTxItems())
        }
    }

    fun importBackup(uri: Uri, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver
                        .openInputStream(uri)!!
                        .use { it.readBytes().toString(Charsets.UTF_8) }
                    BackupManager.importJson(db, text)
                    "Đã khôi phục dữ liệu."
                }.getOrElse { "Không khôi phục được: ${it.message}" }
            }
            onDone(message)
        }
    }

    private fun writeToUri(
        uri: Uri,
        okMessage: String,
        onDone: (String) -> Unit,
        produce: suspend () -> String
    ) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val text = produce()
                    getApplication<Application>().contentResolver
                        .openOutputStream(uri, "wt")!!
                        .use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    okMessage
                }.getOrElse { "Không ghi được file: ${it.message}" }
            }
            onDone(message)
        }
    }

    // ---- Ngân sách ----

    val budgets: StateFlow<List<BudgetEntity>> =
        dao.observeBudgets()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveBudget(categoryId: Long, amount: Long) {
        viewModelScope.launch {
            dao.upsertBudget(BudgetEntity(categoryId, amount, System.currentTimeMillis()))
        }
    }

    fun clearBudget(categoryId: Long) {
        viewModelScope.launch {
            val key = budgetKey(categoryId)
            dao.deleteBudget(categoryId)
            tombstone(key, "budget")
        }
    }

    // ---- Tổng kết tháng / năm ----

    private val _summaryMonth = MutableStateFlow(YearMonth.now())
    val summaryMonth: StateFlow<YearMonth> = _summaryMonth.asStateFlow()

    private val _summaryYear = MutableStateFlow(LocalDate.now().year)
    val summaryYear: StateFlow<Int> = _summaryYear.asStateFlow()

    val monthSummary: StateFlow<MonthSummary> =
        _summaryMonth
            .flatMapLatest { m ->
                dao.observeTransactions(m.atDay(1).toEpochDay(), m.atEndOfMonth().toEpochDay())
                    .map { summarizeMonth(it, m) }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                summarizeMonth(emptyList(), YearMonth.now())
            )

    /** Tổng chi của tháng liền trước tháng đang xem, để so sánh. */
    val previousMonthExpense: StateFlow<Long> =
        _summaryMonth
            .flatMapLatest { m ->
                val p = m.minusMonths(1)
                dao.observeTransactions(p.atDay(1).toEpochDay(), p.atEndOfMonth().toEpochDay())
                    .map { list -> list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount } }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val yearSummary: StateFlow<YearSummary> =
        _summaryYear
            .flatMapLatest { y ->
                dao.observeTransactions(
                    LocalDate.of(y, 1, 1).toEpochDay(),
                    LocalDate.of(y, 12, 31).toEpochDay()
                ).map { summarizeYear(it, y) }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                summarizeYear(emptyList(), LocalDate.now().year)
            )

    fun previousSummaryMonth() {
        _summaryMonth.value = _summaryMonth.value.minusMonths(1)
    }

    fun nextSummaryMonth() {
        if (_summaryMonth.value < YearMonth.now()) {
            _summaryMonth.value = _summaryMonth.value.plusMonths(1)
        }
    }

    fun previousSummaryYear() {
        _summaryYear.value = _summaryYear.value - 1
    }

    fun nextSummaryYear() {
        if (_summaryYear.value < LocalDate.now().year) {
            _summaryYear.value = _summaryYear.value + 1
        }
    }

    fun showMonth(month: YearMonth) {
        _summaryMonth.value = month
    }

    /** Mở màn Tổng kết đúng tháng/năm đang xem ở màn chính. */
    fun syncSummaryToHome() {
        _summaryMonth.value = _month.value
        _summaryYear.value = _month.value.year
    }

    init {
        viewModelScope.launch {
            if (dao.categoryCount() == 0) dao.insertCategories(DefaultCategories.all)
            if (dao.walletCount() == 0) dao.insertWallet(DefaultWallet.create())
        }
    }

    fun previousMonth() {
        _month.value = _month.value.minusMonths(1)
    }

    fun nextMonth() {
        if (_month.value < YearMonth.now()) _month.value = _month.value.plusMonths(1)
    }

    suspend fun getTransaction(id: Long): TransactionEntity? = dao.getTransaction(id)

    fun saveTransaction(t: TransactionEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (t.id == 0L) {
                dao.insertTransaction(t.copy(updatedAt = now))
            } else {
                val old = dao.getTransaction(t.id)
                dao.updateTransaction(t.copy(syncId = old?.syncId ?: t.syncId, updatedAt = now))
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            val old = dao.getTransaction(id)
            dao.deleteTransaction(id)
            if (old != null) tombstone(old.syncId, "transaction")
        }
    }

    fun saveCategory(c: CategoryEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (c.id == 0L) {
                dao.insertCategory(c.copy(updatedAt = now))
            } else {
                val old = dao.getCategory(c.id)
                dao.updateCategory(c.copy(syncId = old?.syncId ?: c.syncId, updatedAt = now))
            }
        }
    }

    /** Gọi [onResult] với false nếu danh mục đang có giao dịch nên không xóa được. */
    fun deleteCategory(c: CategoryEntity, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (dao.countByCategory(c.id) > 0 || dao.countRecurringByCategory(c.id) > 0) {
                onResult(false)
            } else {
                val key = budgetKey(c.id)
                val old = dao.getCategory(c.id)
                dao.deleteBudget(c.id)
                dao.deleteCategory(c.id)
                tombstone(key, "budget")
                tombstone(old?.syncId ?: c.syncId, "category")
                onResult(true)
            }
        }
    }
}
