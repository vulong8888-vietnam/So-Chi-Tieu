package vn.sochitieu.data

import kotlin.math.roundToInt

/** Mã dùng cho ngân sách tổng của cả tháng (không gắn danh mục nào). */
const val OVERALL_BUDGET_ID = 0L

enum class BudgetLevel { OK, WARNING, OVER }

/** Tình trạng một khoản ngân sách trong một tháng. */
data class BudgetStatus(
    val categoryId: Long,
    val name: String,
    val icon: String,
    val color: Long,
    val limit: Long,
    val spent: Long
) {
    val remaining: Long get() = limit - spent

    val fraction: Float get() = if (limit > 0) spent.toFloat() / limit else 0f

    val percent: Int get() = if (limit > 0) ((spent * 100.0) / limit).roundToInt() else 0

    /** OK dưới 80%, WARNING từ 80% đến hết hạn mức, OVER khi đã vượt. */
    val level: BudgetLevel
        get() = when {
            limit <= 0 -> BudgetLevel.OK
            spent > limit -> BudgetLevel.OVER
            spent * 100 >= limit * 80 -> BudgetLevel.WARNING
            else -> BudgetLevel.OK
        }
}

/**
 * Tính tình trạng các ngân sách đã đặt dựa trên giao dịch của một tháng.
 * Kết quả sắp xếp theo mức đã dùng giảm dần.
 */
fun computeBudgetStatuses(
    items: List<TxItem>,
    categories: List<CategoryEntity>,
    budgets: List<BudgetEntity>
): List<BudgetStatus> {
    if (budgets.isEmpty()) return emptyList()

    val expenses = items.filter { it.type == TxType.EXPENSE }
    val spentByCategory = expenses
        .groupBy { it.categoryId }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
    val totalSpent = expenses.sumOf { it.amount }

    val result = mutableListOf<BudgetStatus>()
    for (b in budgets) {
        if (b.categoryId == OVERALL_BUDGET_ID) {
            result += BudgetStatus(
                categoryId = OVERALL_BUDGET_ID,
                name = "Tổng chi tiêu",
                icon = "🎯",
                color = 0xFF1B8A5AL,
                limit = b.amount,
                spent = totalSpent
            )
        } else {
            val c = categories.firstOrNull { it.id == b.categoryId } ?: continue
            result += BudgetStatus(
                categoryId = c.id,
                name = c.name,
                icon = c.icon,
                color = c.color,
                limit = b.amount,
                spent = spentByCategory[c.id] ?: 0L
            )
        }
    }
    return result.sortedByDescending { it.fraction }
}
