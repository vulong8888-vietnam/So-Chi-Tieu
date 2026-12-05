package vn.sochitieu.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.util.Locale

/** Định dạng và phân tích số tiền VND, hỗ trợ gõ tắt: 50k, 1.5tr, 2m. */
object Money {

    private const val MAX_AMOUNT = 9_999_999_999_999.0

    private val formatter = DecimalFormat(
        "#,##0",
        DecimalFormatSymbols(Locale.forLanguageTag("vi-VN")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
    )

    fun format(amount: Long): String = formatter.format(amount) + " ₫"

    /**
     * Trả về số tiền (VND) hoặc null nếu không hợp lệ.
     * - "50k" -> 50.000, "1.5tr" / "1,5tr" -> 1.500.000, "2m" -> 2.000.000
     * - Không có hậu tố: dấu chấm/phẩy là dấu phân cách hàng nghìn, "50.000" -> 50000.
     */
    fun parse(input: String): Long? {
        val s = input.trim().lowercase().replace(" ", "")
        if (s.isEmpty()) return null

        val (numberPart, multiplier) = when {
            s.endsWith("tr") -> s.dropLast(2) to 1_000_000.0
            s.endsWith("m") -> s.dropLast(1) to 1_000_000.0
            s.endsWith("k") -> s.dropLast(1) to 1_000.0
            else -> s to 1.0
        }

        val parsed: Double? = if (multiplier == 1.0) {
            numberPart.replace(".", "").replace(",", "").toDoubleOrNull()
        } else {
            numberPart.replace(',', '.').toDoubleOrNull()
        }
        val value = parsed ?: return null

        val total = value * multiplier
        if (total < 1.0 || total > MAX_AMOUNT) return null
        return Math.round(total)
    }

    private val weekdays = arrayOf(
        "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"
    )

    fun weekdayName(epochDay: Long): String =
        weekdays[LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1]

    fun dateText(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return "%02d/%02d/%d".format(d.dayOfMonth, d.monthValue, d.year)
    }

    fun dayLabel(epochDay: Long): String {
        val today = LocalDate.now().toEpochDay()
        val d = LocalDate.ofEpochDay(epochDay)
        val dm = "%02d/%02d".format(d.dayOfMonth, d.monthValue)
        return when (epochDay) {
            today -> "Hôm nay, $dm"
            today - 1 -> "Hôm qua, $dm"
            else -> "${weekdays[d.dayOfWeek.value - 1]}, $dm"
        }
    }
}
