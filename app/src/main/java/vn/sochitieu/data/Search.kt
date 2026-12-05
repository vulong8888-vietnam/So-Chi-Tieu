package vn.sochitieu.data

import java.text.Normalizer
import java.time.LocalDate

/** Bộ lọc tìm kiếm giao dịch. Trường null hoặc rỗng nghĩa là không giới hạn. */
data class SearchFilter(
    val query: String = "",
    val type: TxType? = null,
    val categoryIds: Set<Long> = emptySet(),
    val walletIds: Set<Long> = emptySet(),
    val fromDay: Long? = null,
    val toDay: Long? = null,
    val minAmount: Long? = null,
    val maxAmount: Long? = null
) {
    /** Có bộ lọc nào đang bật (kể cả từ khóa) hay không. */
    val isActive: Boolean
        get() = query.isNotBlank() || type != null || categoryIds.isNotEmpty() ||
            walletIds.isNotEmpty() ||
            fromDay != null || toDay != null || minAmount != null || maxAmount != null
}

private val COMBINING_MARKS = Regex("\\p{Mn}+")
private val NON_WORD = Regex("[^\\p{L}\\p{Nd}]+")

private fun splitWords(normalized: String): List<String> =
    normalized.split(NON_WORD).filter { it.isNotEmpty() }

/** Chữ thường, bỏ dấu tiếng Việt (kể cả đ), để gõ "an uong" vẫn tìm ra "Ăn uống". */
fun normalizeText(s: String): String =
    Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .replace('đ', 'd')

/**
 * Lọc danh sách giao dịch theo [f]. Từ khóa gồm nhiều từ: mỗi từ phải là phần đầu của một từ
 * trong ghi chú hoặc tên danh mục. Nếu từ khóa là số tiền hợp lệ ("50k", "1.5tr") thì giao dịch đúng số tiền đó
 * cũng khớp.
 */
fun applySearchFilter(items: List<TxItem>, f: SearchFilter): List<TxItem> {
    val tokens = splitWords(normalizeText(f.query))
    val amountQuery = if (f.query.isBlank()) null else Money.parse(f.query)

    return items.filter { t ->
        (f.type == null || t.type == f.type) &&
            (f.categoryIds.isEmpty() || t.categoryId in f.categoryIds) &&
            (f.walletIds.isEmpty() || t.walletId in f.walletIds) &&
            (f.minAmount == null || t.amount >= f.minAmount) &&
            (f.maxAmount == null || t.amount <= f.maxAmount) &&
            (f.fromDay == null || t.dateEpochDay >= f.fromDay) &&
            (f.toDay == null || t.dateEpochDay <= f.toDay) &&
            (tokens.isEmpty() || matchesText(t, tokens, amountQuery))
    }
}

private fun matchesText(t: TxItem, tokens: List<String>, amountQuery: Long?): Boolean {
    if (amountQuery != null && t.amount == amountQuery) return true
    // Khớp theo đầu từ để "an" ra "Ăn uống" nhưng không ra "thang" (th-an-g).
    val words = splitWords(normalizeText(t.note + " " + t.categoryName))
    return tokens.all { token -> words.any { it.startsWith(token) } }
}

// ---- Khoảng ngày thường dùng, trả về (từ ngày, đến ngày) dạng epoch day ----

fun thisMonthRange(today: LocalDate = LocalDate.now()): Pair<Long, Long> =
    today.withDayOfMonth(1).toEpochDay() to
        today.withDayOfMonth(today.lengthOfMonth()).toEpochDay()

fun last30DaysRange(today: LocalDate = LocalDate.now()): Pair<Long, Long> =
    today.minusDays(29).toEpochDay() to today.toEpochDay()

fun thisYearRange(today: LocalDate = LocalDate.now()): Pair<Long, Long> =
    LocalDate.of(today.year, 1, 1).toEpochDay() to LocalDate.of(today.year, 12, 31).toEpochDay()
