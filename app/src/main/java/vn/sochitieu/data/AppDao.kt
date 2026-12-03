package vn.sochitieu.data

import androidx.room.Dao
import androidx.room.Insert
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
               c.name AS categoryName, c.icon AS categoryIcon, c.color AS categoryColor
        FROM transactions t
        INNER JOIN categories c ON c.id = t.categoryId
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

    // ---- Danh mục ----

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
}
