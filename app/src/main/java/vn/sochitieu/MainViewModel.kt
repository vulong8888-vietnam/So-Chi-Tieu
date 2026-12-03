package vn.sochitieu

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.sochitieu.data.AppDatabase
import vn.sochitieu.data.CategoryEntity
import vn.sochitieu.data.DefaultCategories
import vn.sochitieu.data.TransactionEntity
import vn.sochitieu.data.TxItem
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()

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

    init {
        viewModelScope.launch {
            if (dao.categoryCount() == 0) dao.insertCategories(DefaultCategories.all)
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
            if (t.id == 0L) dao.insertTransaction(t) else dao.updateTransaction(t)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { dao.deleteTransaction(id) }
    }

    fun saveCategory(c: CategoryEntity) {
        viewModelScope.launch {
            if (c.id == 0L) dao.insertCategory(c) else dao.updateCategory(c)
        }
    }

    /** Gọi [onResult] với false nếu danh mục đang có giao dịch nên không xóa được. */
    fun deleteCategory(c: CategoryEntity, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (dao.countByCategory(c.id) > 0) {
                onResult(false)
            } else {
                dao.deleteCategory(c.id)
                onResult(true)
            }
        }
    }
}
