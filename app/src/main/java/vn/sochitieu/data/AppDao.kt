package vn.sochitieu.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // ---- Giao dịch ----

    @Query(
        """
        SELECT t.id AS id, t.amount AS amount, t.type AS type, t.categoryId AS categoryId,
               t.note AS note, t.dateEpochDay AS dateEpochDay,
               c.name AS categoryName, c.icon AS categoryIcon, c.color AS categoryColor,
               t.walletId AS walletId, COALESCE(w.name, 'Ví đã xóa') AS walletName,
               COALESCE(w.icon, '👛') AS walletIcon
        FROM transactions t
        INNER JOIN categories c ON c.id = t.categoryId
        LEFT JOIN wallets w ON w.id = t.walletId
        WHERE t.dateEpochDay BETWEEN :fromDay AND :toDay
        ORDER BY t.dateEpochDay DESC, t.createdAt DESC
        """
    )
    fun observeTransactions(fromDay: Long, toDay: Long): Flow<List<TxItem>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransaction(id: Long): TransactionEntity?

    @Insert
    suspend fun insertTransaction(t: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(t: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    // ---- Ví và chuyển tiền ----

    @Query("SELECT * FROM wallets WHERE id = :id")
    suspend fun getWallet(id: Long): WalletEntity?

    @Query("SELECT * FROM transfers WHERE id = :id")
    suspend fun getTransfer(id: Long): TransferEntity?

    @Query("SELECT * FROM wallets ORDER BY sortOrder, id")
    fun observeWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY sortOrder, id")
    suspend fun getAllWallets(): List<WalletEntity>

    @Query("SELECT COUNT(*) FROM wallets")
    suspend fun walletCount(): Int

    @Insert
    suspend fun insertWallet(w: WalletEntity): Long

    @Insert
    suspend fun insertWallets(list: List<WalletEntity>)

    @Update
    suspend fun updateWallet(w: WalletEntity)

    @Query("DELETE FROM wallets WHERE id = :id")
    suspend fun deleteWallet(id: Long)

    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets()

    @Query("SELECT walletId AS walletId, type AS type, SUM(amount) AS total FROM transactions GROUP BY walletId, type")
    fun observeWalletTypeSums(): Flow<List<WalletTypeSum>>

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :id")
    suspend fun countTransactionsByWallet(id: Long): Int

    @Query("SELECT COUNT(*) FROM recurring WHERE walletId = :id")
    suspend fun countRecurringByWallet(id: Long): Int

    @Query("SELECT COUNT(*) FROM transfers WHERE fromWalletId = :id OR toWalletId = :id")
    suspend fun countTransfersByWallet(id: Long): Int

    @Query("SELECT * FROM transfers ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeTransfers(): Flow<List<TransferEntity>>

    @Query("SELECT * FROM transfers ORDER BY id")
    suspend fun getAllTransfers(): List<TransferEntity>

    @Insert
    suspend fun insertTransfer(t: TransferEntity): Long

    @Insert
    suspend fun insertTransfers(list: List<TransferEntity>)

    @Query("DELETE FROM transfers WHERE id = :id")
    suspend fun deleteTransfer(id: Long)

    @Query("DELETE FROM transfers")
    suspend fun deleteAllTransfers()

    // ---- Danh mục ----

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategory(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun categoryCount(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id")
    suspend fun countByCategory(id: Long): Int

    @Insert
    suspend fun insertCategory(c: CategoryEntity): Long

    @Insert
    suspend fun insertCategories(list: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(c: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    // ---- Ngân sách ----

    @Query("SELECT * FROM budgets")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(b: BudgetEntity)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun deleteBudget(categoryId: Long)

    // ---- Chi tiêu định kỳ ----

    @Query("SELECT * FROM recurring ORDER BY id")
    fun observeRecurring(): Flow<List<RecurringEntity>>

    @Query("SELECT * FROM recurring WHERE id = :id")
    suspend fun getRecurring(id: Long): RecurringEntity?

    @Query("SELECT * FROM recurring")
    suspend fun getAllRecurring(): List<RecurringEntity>

    @Query("SELECT COUNT(*) FROM recurring WHERE categoryId = :id")
    suspend fun countRecurringByCategory(id: Long): Int

    @Insert
    suspend fun insertRecurring(r: RecurringEntity): Long

    @Insert
    suspend fun insertRecurringList(list: List<RecurringEntity>)

    @Update
    suspend fun updateRecurring(r: RecurringEntity)

    @Query("DELETE FROM recurring WHERE id = :id")
    suspend fun deleteRecurring(id: Long)

    /** Bỏ qua bản ghi trùng syncId (giao dịch định kỳ do nhiều máy cùng tạo). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactions(list: List<TransactionEntity>)

    // ---- Sao lưu, xuất dữ liệu, nhắc nhở ----

    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM transactions ORDER BY id")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgets(list: List<BudgetEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM recurring")
    suspend fun deleteAllRecurring()

    @Query(
        """
        SELECT t.id AS id, t.amount AS amount, t.type AS type, t.categoryId AS categoryId,
               t.note AS note, t.dateEpochDay AS dateEpochDay,
               c.name AS categoryName, c.icon AS categoryIcon, c.color AS categoryColor,
               t.walletId AS walletId, COALESCE(w.name, 'Ví đã xóa') AS walletName,
               COALESCE(w.icon, '👛') AS walletIcon
        FROM transactions t
        INNER JOIN categories c ON c.id = t.categoryId
        LEFT JOIN wallets w ON w.id = t.walletId
        ORDER BY t.dateEpochDay DESC, t.createdAt DESC
        """
    )
    suspend fun getAllTxItems(): List<TxItem>

    @Query("SELECT COUNT(*) FROM transactions WHERE dateEpochDay = :day")
    suspend fun countOnDay(day: Long): Int

    // ---- Đồng bộ ----

    @Query("SELECT * FROM tombstones")
    suspend fun getAllTombstones(): List<TombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTombstone(t: TombstoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTombstones(list: List<TombstoneEntity>)

    @Query("DELETE FROM tombstones")
    suspend fun deleteAllTombstones()

    @Update
    suspend fun updateCategories(list: List<CategoryEntity>)

    @Update
    suspend fun updateWallets(list: List<WalletEntity>)

    @Update
    suspend fun updateTransactions(list: List<TransactionEntity>)

    @Update
    suspend fun updateTransfers(list: List<TransferEntity>)

    @Update
    suspend fun updateRecurringList(list: List<RecurringEntity>)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactionsByIds(ids: List<Long>)

    @Query("DELETE FROM transfers WHERE id IN (:ids)")
    suspend fun deleteTransfersByIds(ids: List<Long>)

    @Query("DELETE FROM recurring WHERE id IN (:ids)")
    suspend fun deleteRecurringByIds(ids: List<Long>)

    @Query("DELETE FROM budgets WHERE categoryId IN (:ids)")
    suspend fun deleteBudgetsByIds(ids: List<Long>)

    @Query("DELETE FROM categories WHERE id IN (:ids)")
    suspend fun deleteCategoriesByIds(ids: List<Long>)

    @Query("DELETE FROM wallets WHERE id IN (:ids)")
    suspend fun deleteWalletsByIds(ids: List<Long>)

    /** Dấu hiệu dữ liệu đổi: đổi khi thêm/sửa/xóa bất kỳ bản ghi nào cần đồng bộ. */
    @Query(
        """
        SELECT (SELECT COUNT(*) FROM transactions) + (SELECT COALESCE(SUM(updatedAt), 0) FROM transactions) +
               (SELECT COUNT(*) FROM categories) + (SELECT COALESCE(SUM(updatedAt), 0) FROM categories) +
               (SELECT COUNT(*) FROM wallets) + (SELECT COALESCE(SUM(updatedAt), 0) FROM wallets) +
               (SELECT COUNT(*) FROM transfers) + (SELECT COALESCE(SUM(updatedAt), 0) FROM transfers) +
               (SELECT COUNT(*) FROM recurring) + (SELECT COALESCE(SUM(updatedAt), 0) FROM recurring) +
               (SELECT COUNT(*) FROM budgets) + (SELECT COALESCE(SUM(updatedAt), 0) FROM budgets) +
               (SELECT COUNT(*) FROM tombstones)
        """
    )
    fun observeSyncStamp(): Flow<Long>

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM transactions) + (SELECT COALESCE(SUM(updatedAt), 0) FROM transactions) +
               (SELECT COUNT(*) FROM categories) + (SELECT COALESCE(SUM(updatedAt), 0) FROM categories) +
               (SELECT COUNT(*) FROM wallets) + (SELECT COALESCE(SUM(updatedAt), 0) FROM wallets) +
               (SELECT COUNT(*) FROM transfers) + (SELECT COALESCE(SUM(updatedAt), 0) FROM transfers) +
               (SELECT COUNT(*) FROM recurring) + (SELECT COALESCE(SUM(updatedAt), 0) FROM recurring) +
               (SELECT COUNT(*) FROM budgets) + (SELECT COALESCE(SUM(updatedAt), 0) FROM budgets) +
               (SELECT COUNT(*) FROM tombstones)
        """
    )
    suspend fun getSyncStamp(): Long
}
