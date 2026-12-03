package vn.sochitieu.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TxType { EXPENSE, INCOME }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    /** Màu dạng ARGB, ví dụ 0xFFE57373. */
    val color: Long,
    val type: TxType,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "transactions",
    indices = [Index("dateEpochDay"), Index("categoryId")],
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
    val createdAt: Long = System.currentTimeMillis()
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
    val categoryColor: Long
)

object DefaultCategories {
    val all: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Ăn uống", icon = "🍜", color = 0xFFFFB74DL, type = TxType.EXPENSE, sortOrder = 0),
        CategoryEntity(name = "Đi lại", icon = "🛵", color = 0xFF64B5F6L, type = TxType.EXPENSE, sortOrder = 1),
        CategoryEntity(name = "Nhà ở", icon = "🏠", color = 0xFF7986CBL, type = TxType.EXPENSE, sortOrder = 2),
        CategoryEntity(name = "Hóa đơn", icon = "💡", color = 0xFFFFD54FL, type = TxType.EXPENSE, sortOrder = 3),
        CategoryEntity(name = "Mua sắm", icon = "🛍️", color = 0xFFF06292L, type = TxType.EXPENSE, sortOrder = 4),
        CategoryEntity(name = "Giải trí", icon = "🎬", color = 0xFFBA68C8L, type = TxType.EXPENSE, sortOrder = 5),
        CategoryEntity(name = "Sức khỏe", icon = "💊", color = 0xFF81C784L, type = TxType.EXPENSE, sortOrder = 6),
        CategoryEntity(name = "Học tập", icon = "📚", color = 0xFF4DB6ACL, type = TxType.EXPENSE, sortOrder = 7),
        CategoryEntity(name = "Khác", icon = "📦", color = 0xFF90A4AEL, type = TxType.EXPENSE, sortOrder = 8),
        CategoryEntity(name = "Lương", icon = "💰", color = 0xFF81C784L, type = TxType.INCOME, sortOrder = 9),
        CategoryEntity(name = "Thưởng", icon = "🎁", color = 0xFFFFB74DL, type = TxType.INCOME, sortOrder = 10),
        CategoryEntity(name = "Thu nhập khác", icon = "➕", color = 0xFF4DB6ACL, type = TxType.INCOME, sortOrder = 11)
    )
}
