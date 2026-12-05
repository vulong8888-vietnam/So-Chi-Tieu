package vn.sochitieu.data

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** Tổng tiền của một danh mục trong một kỳ. */
data class CategoryTotal(
    val categoryId: Long,
    val name: String,
    val icon: String,
    val color: Long,
    val amount: Long
)

private fun List<TxItem>.totalsByCategory(type: TxType): List<CategoryTotal> =
    filter { it.type == type }
        .groupBy { it.categoryId }
        .map { (_, list) ->
            val first = list.first()
            CategoryTotal(
                categoryId = first.categoryId,
                name = first.categoryName,
                icon = first.categoryIcon,
                color = first.categoryColor,
                amount = list.sumOf { it.amount }
            )
        }
        .sortedByDescending { it.amount }

data class MonthSummary(
    val month: YearMonth,
    val income: Long,
    val expense: Long,
    val count: Int,
    /** Chi tiêu theo từng ngày trong tháng, phần tử 0 là ngày 1. */
    val dailyExpense: List<Long>,
    val expenseByCategory: List<CategoryTotal>,
    val incomeByCategory: List<CategoryTotal>
) {
    val balance: Long get() = income - expense

    /** Phần trăm thu nhập còn lại sau khi chi; null nếu chưa có khoản thu. */
    val savingRate: Int?
        get() = if (income > 0) ((balance * 100.0) / income).roundToInt() else null

    /** Số ngày đã trôi qua của tháng (tháng hiện tại tính đến hôm nay). */
    val daysElapsed: Int
        get() {
            val now = YearMonth.now()
            return when {
                month < now -> month.lengthOfMonth()
                month == now -> LocalDate.now().dayOfMonth
                else -> 0
            }
        }

    val avgPerDay: Long get() = if (daysElapsed > 0) expense / daysElapsed else 0L

    val topDayAmount: Long get() = dailyExpense.maxOrNull() ?: 0L

    /** Ngày (1..31) chi nhiều nhất, null nếu không có chi tiêu. */
    val topDay: Int?
        get() = if (topDayAmount > 0) dailyExpense.indexOf(topDayAmount) + 1 else null
}

data class YearSummary(
    val year: Int,
    val income: Long,
    val expense: Long,
    val count: Int,
    /** 12 phần tử, phần tử 0 là tháng 1. */
    val monthlyIncome: List<Long>,
    val monthlyExpense: List<Long>,
    val expenseByCategory: List<CategoryTotal>,
    val incomeByCategory: List<CategoryTotal>
) {
    val balance: Long get() = income - expense

    val savingRate: Int?
        get() = if (income > 0) ((balance * 100.0) / income).roundToInt() else null

    /** Số tháng đã trôi qua của năm (năm nay tính đến tháng hiện tại, năm cũ là 12). */
    val monthsElapsed: Int
        get() {
            val now = LocalDate.now()
            return when {
                year < now.year -> 12
                year == now.year -> now.monthValue
                else -> 0
            }
        }

    val avgExpensePerMonth: Long get() = if (monthsElapsed > 0) expense / monthsElapsed else 0L

    /** Tháng (1..12) chi nhiều nhất, null nếu chưa có chi tiêu. */
    val topExpenseMonth: Int?
        get() {
            val max = monthlyExpense.maxOrNull() ?: return null
            return if (max > 0) monthlyExpense.indexOf(max) + 1 else null
        }

    /** Tháng chi ít nhất trong các tháng có chi tiêu; cần ít nhất 2 tháng để so sánh. */
    val lowestExpenseMonth: Int?
        get() {
            val active = (1..monthsElapsed).filter { monthlyExpense[it - 1] > 0 }
            if (active.size < 2) return null
            return active.minByOrNull { monthlyExpense[it - 1] }
        }
}

fun summarizeMonth(items: List<TxItem>, month: YearMonth): MonthSummary {
    val daily = LongArray(month.lengthOfMonth())
    val firstDay = month.atDay(1).toEpochDay()
    items.filter { it.type == TxType.EXPENSE }.forEach {
        val index = (it.dateEpochDay - firstDay).toInt()
        if (index in daily.indices) daily[index] += it.amount
    }
    return MonthSummary(
        month = month,
        income = items.filter { it.type == TxType.INCOME }.sumOf { it.amount },
        expense = items.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
        count = items.size,
        dailyExpense = daily.toList(),
        expenseByCategory = items.totalsByCategory(TxType.EXPENSE),
        incomeByCategory = items.totalsByCategory(TxType.INCOME)
    )
}

fun summarizeYear(items: List<TxItem>, year: Int): YearSummary {
    val incomeByMonth = LongArray(12)
    val expenseByMonth = LongArray(12)
    items.forEach {
        val m = LocalDate.ofEpochDay(it.dateEpochDay).monthValue - 1
        if (it.type == TxType.INCOME) incomeByMonth[m] += it.amount else expenseByMonth[m] += it.amount
    }
    return YearSummary(
        year = year,
        income = incomeByMonth.sum(),
        expense = expenseByMonth.sum(),
        count = items.size,
        monthlyIncome = incomeByMonth.toList(),
        monthlyExpense = expenseByMonth.toList(),
        expenseByCategory = items.totalsByCategory(TxType.EXPENSE),
        incomeByCategory = items.totalsByCategory(TxType.INCOME)
    )
}
