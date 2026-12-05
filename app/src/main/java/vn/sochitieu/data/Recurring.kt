package vn.sochitieu.data

import androidx.room.withTransaction
import java.time.LocalDate
import java.time.YearMonth

private const val MAX_CATCH_UP = 1000

/**
 * Các ngày đến hạn của [rule] trong khoảng (afterDay, throughDay], tính theo epoch day.
 * Nếu quá nhiều (ví dụ hằng ngày từ nhiều năm trước) chỉ giữ [MAX_CATCH_UP] ngày gần nhất.
 */
fun occurrencesBetween(rule: RecurringEntity, afterDay: Long, throughDay: Long): List<Long> {
    val start = LocalDate.ofEpochDay(rule.startEpochDay)
    val result = ArrayList<Long>()

    when (rule.frequency) {
        Frequency.DAILY -> {
            var d = maxOf(rule.startEpochDay, afterDay + 1)
            while (d <= throughDay) {
                result.add(d)
                d++
            }
        }

        Frequency.WEEKLY -> {
            var d = rule.startEpochDay
            if (d <= afterDay) d += ((afterDay - d) / 7 + 1) * 7
            while (d <= throughDay) {
                result.add(d)
                d += 7
            }
        }

        Frequency.MONTHLY -> {
            var ym = YearMonth.from(start)
            while (true) {
                val day = minOf(start.dayOfMonth, ym.lengthOfMonth())
                val d = ym.atDay(day).toEpochDay()
                if (d > throughDay) break
                if (d > afterDay) result.add(d)
                ym = ym.plusMonths(1)
            }
        }

        Frequency.YEARLY -> {
            var year = start.year
            while (true) {
                val ym = YearMonth.of(year, start.month)
                val day = minOf(start.dayOfMonth, ym.lengthOfMonth())
                val d = ym.atDay(day).toEpochDay()
                if (d > throughDay) break
                if (d > afterDay) result.add(d)
                year++
            }
        }
    }

    return if (result.size > MAX_CATCH_UP) result.takeLast(MAX_CATCH_UP) else result
}

/** Lần đến hạn kế tiếp sau [afterDay], null nếu không có trong vòng hơn một năm. */
fun nextOccurrence(rule: RecurringEntity, afterDay: Long): Long? =
    occurrencesBetween(rule, afterDay, afterDay + 400).firstOrNull()

fun describeSchedule(frequency: Frequency, startEpochDay: Long): String {
    val d = LocalDate.ofEpochDay(startEpochDay)
    return when (frequency) {
        Frequency.DAILY -> "Hằng ngày"
        Frequency.WEEKLY -> "Hằng tuần (${Money.weekdayName(startEpochDay)})"
        Frequency.MONTHLY -> "Hằng tháng (ngày ${d.dayOfMonth})"
        Frequency.YEARLY -> "Hằng năm (%02d/%02d)".format(d.dayOfMonth, d.monthValue)
    }
}

fun frequencyLabel(frequency: Frequency): String = when (frequency) {
    Frequency.DAILY -> "Hằng ngày"
    Frequency.WEEKLY -> "Hằng tuần"
    Frequency.MONTHLY -> "Hằng tháng"
    Frequency.YEARLY -> "Hằng năm"
}

object RecurringEngine {

    /**
     * Tạo các giao dịch đã đến hạn của mọi khoản định kỳ đang bật, rồi đánh dấu đã xử lý đến hôm nay.
     * An toàn khi gọi nhiều lần: một ngày đến hạn chỉ được tạo một lần. Trả về số giao dịch mới.
     */
    suspend fun generateDue(
        db: AppDatabase,
        today: Long = LocalDate.now().toEpochDay()
    ): Int {
        val dao = db.dao()
        return db.withTransaction {
            val categoryIds = dao.getAllCategories().map { it.id }.toSet()
            var created = 0
            for (rule in dao.getAllRecurring()) {
                if (!rule.active || rule.categoryId !in categoryIds) continue
                if (rule.lastGeneratedEpochDay >= today) continue

                val days = occurrencesBetween(rule, rule.lastGeneratedEpochDay, today)
                if (days.isNotEmpty()) {
                    dao.insertTransactions(
                        days.map { day ->
                            TransactionEntity(
                                amount = rule.amount,
                                type = rule.type,
                                categoryId = rule.categoryId,
                                note = rule.note.ifBlank { "Định kỳ" },
                                dateEpochDay = day,
                                walletId = rule.walletId,
                                // Mã xác định theo khoản định kỳ + ngày: nhiều máy cùng tạo thì chỉ còn một.
                                syncId = "rec-${rule.syncId}-$day"
                            )
                        }
                    )
                    created += days.size
                }
                dao.updateRecurring(rule.copy(lastGeneratedEpochDay = today))
            }
            created
        }
    }
}
