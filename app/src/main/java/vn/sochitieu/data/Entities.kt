package vn.sochitieu.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** Mã duy nhất xuyên suốt các máy dùng cho đồng bộ (id số của Room chỉ có nghĩa trên từng máy). */
fun newSyncId(): String = UUID.randomUUID().toString()

enum class TxType { EXPENSE, INCOME }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    /** Màu dạng ARGB, ví dụ 0xFFE57373. */
    val color: Long,
    val type: TxType,
    val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "''") val syncId: String = newSyncId(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [Index("dateEpochDay"), Index("categoryId"), Index(value = ["syncId"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Số tiền VND, luôn dương. Loại thu/chi nằm ở [type]. */
    val amount: Long,
    val type: TxType,
    val categoryId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "1") val walletId: Long = DEFAULT_WALLET_ID,
    @ColumnInfo(defaultValue = "''") val syncId: String = newSyncId(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

/** Giao dịch kèm thông tin danh mục (kết quả JOIN). */
data class TxItem(
    val id: Long,
    val amount: Long,
    val type: TxType,
    val categoryId: Long,
    val note: String,
    val dateEpochDay: Long,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: Long,
    val walletId: Long,
    val walletName: String,
    val walletIcon: String
)

/**
 * Ngân sách chi tiêu mỗi tháng. [categoryId] = [OVERALL_BUDGET_ID] (0) là ngân sách tổng
 * của cả tháng, các giá trị khác là ngân sách của từng danh mục chi.
 */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val categoryId: Long,
    val amount: Long,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

enum class Frequency { DAILY, WEEKLY, MONTHLY, YEARLY }

/**
 * Khoản thu/chi lặp lại. Mốc lặp lấy từ [startEpochDay]: hằng tháng giữ cùng ngày trong tháng
 * (tháng ngắn hơn thì lùi về ngày cuối tháng), hằng năm giữ cùng ngày và tháng.
 * [lastGeneratedEpochDay] là ngày gần nhất đã được xử lý tạo giao dịch.
 */
@Entity(tableName = "recurring")
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Long,
    val type: TxType,
    val categoryId: Long,
    val note: String = "",
    val frequency: Frequency,
    val startEpochDay: Long,
    val lastGeneratedEpochDay: Long,
    val active: Boolean = true,
    @ColumnInfo(defaultValue = "1") val walletId: Long = DEFAULT_WALLET_ID,
    @ColumnInfo(defaultValue = "''") val syncId: String = newSyncId(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

/** Ví tiền (tiền mặt, tài khoản ngân hàng, ví điện tử...). [initialBalance] là số dư ban đầu, có thể âm. */
@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val color: Long,
    @ColumnInfo(defaultValue = "0") val initialBalance: Long = 0,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "''") val syncId: String = newSyncId(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

/** Chuyển tiền giữa hai ví: không tính vào thu hay chi, chỉ đổi số dư hai ví. */
@Entity(tableName = "transfers", indices = [Index("fromWalletId"), Index("toWalletId")])
data class TransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromWalletId: Long,
    val toWalletId: Long,
    val amount: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val syncId: String = newSyncId(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

/** Dấu xóa: ghi lại bản ghi đã xóa để lần đồng bộ sau xóa nó trên các máy khác. */
@Entity(tableName = "tombstones")
data class TombstoneEntity(
    @PrimaryKey val syncId: String,
    val kind: String,
    val deletedAt: Long
)

/** Tổng tiền theo ví và loại giao dịch (kết quả GROUP BY). */
data class WalletTypeSum(val walletId: Long, val type: TxType, val total: Long)

object DefaultCategories {
    val all: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Ăn uống", icon = "🍜", color = 0xFFFFB74DL, type = TxType.EXPENSE, sortOrder = 0, syncId = "default-cat-0", updatedAt = 0),
        CategoryEntity(name = "Đi lại", icon = "🛵", color = 0xFF64B5F6L, type = TxType.EXPENSE, sortOrder = 1, syncId = "default-cat-1", updatedAt = 0),
        CategoryEntity(name = "Nhà ở", icon = "🏠", color = 0xFF7986CBL, type = TxType.EXPENSE, sortOrder = 2, syncId = "default-cat-2", updatedAt = 0),
        CategoryEntity(name = "Hóa đơn", icon = "💡", color = 0xFFFFD54FL, type = TxType.EXPENSE, sortOrder = 3, syncId = "default-cat-3", updatedAt = 0),
        CategoryEntity(name = "Mua sắm", icon = "🛍️", color = 0xFFF06292L, type = TxType.EXPENSE, sortOrder = 4, syncId = "default-cat-4", updatedAt = 0),
        CategoryEntity(name = "Giải trí", icon = "🎬", color = 0xFFBA68C8L, type = TxType.EXPENSE, sortOrder = 5, syncId = "default-cat-5", updatedAt = 0),
        CategoryEntity(name = "Sức khỏe", icon = "💊", color = 0xFF81C784L, type = TxType.EXPENSE, sortOrder = 6, syncId = "default-cat-6", updatedAt = 0),
        CategoryEntity(name = "Học tập", icon = "📚", color = 0xFF4DB6ACL, type = TxType.EXPENSE, sortOrder = 7, syncId = "default-cat-7", updatedAt = 0),
        CategoryEntity(name = "Khác", icon = "📦", color = 0xFF90A4AEL, type = TxType.EXPENSE, sortOrder = 8, syncId = "default-cat-8", updatedAt = 0),
        CategoryEntity(name = "Lương", icon = "💰", color = 0xFF81C784L, type = TxType.INCOME, sortOrder = 9, syncId = "default-cat-9", updatedAt = 0),
        CategoryEntity(name = "Thưởng", icon = "🎁", color = 0xFFFFB74DL, type = TxType.INCOME, sortOrder = 10, syncId = "default-cat-10", updatedAt = 0),
        CategoryEntity(name = "Thu nhập khác", icon = "➕", color = 0xFF4DB6ACL, type = TxType.INCOME, sortOrder = 11, syncId = "default-cat-11", updatedAt = 0)
    )
}
