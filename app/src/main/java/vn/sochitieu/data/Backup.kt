package vn.sochitieu.data

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

/** Sao lưu/khôi phục toàn bộ dữ liệu dạng JSON và xuất giao dịch ra CSV. */
object BackupManager {

    private const val APP_ID = "SoChiTieu"
    private const val FORMAT_VERSION = 2

    suspend fun exportJson(db: AppDatabase): String {
        val dao = db.dao()
        return db.withTransaction {
            val root = JSONObject()
            root.put("app", APP_ID)
            root.put("formatVersion", FORMAT_VERSION)
            root.put("exportedAt", System.currentTimeMillis())

            val wallets = JSONArray()
            dao.getAllWallets().forEach {
                wallets.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("icon", it.icon)
                        .put("color", it.color)
                        .put("initialBalance", it.initialBalance)
                        .put("sortOrder", it.sortOrder)
                        .put("syncId", it.syncId)
                        .put("updatedAt", it.updatedAt)
                )
            }
            root.put("wallets", wallets)

            val transfers = JSONArray()
            dao.getAllTransfers().forEach {
                transfers.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("fromWalletId", it.fromWalletId)
                        .put("toWalletId", it.toWalletId)
                        .put("amount", it.amount)
                        .put("note", it.note)
                        .put("dateEpochDay", it.dateEpochDay)
                        .put("createdAt", it.createdAt)
                        .put("syncId", it.syncId)
                        .put("updatedAt", it.updatedAt)
                )
            }
            root.put("transfers", transfers)

            val categories = JSONArray()
            dao.getAllCategories().forEach {
                categories.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("icon", it.icon)
                        .put("color", it.color)
                        .put("type", it.type.name)
                        .put("sortOrder", it.sortOrder)
                        .put("syncId", it.syncId)
                        .put("updatedAt", it.updatedAt)
                )
            }
            root.put("categories", categories)

            val transactions = JSONArray()
            dao.getAllTransactions().forEach {
                transactions.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("amount", it.amount)
                        .put("type", it.type.name)
                        .put("categoryId", it.categoryId)
                        .put("note", it.note)
                        .put("dateEpochDay", it.dateEpochDay)
                        .put("createdAt", it.createdAt)
                        .put("walletId", it.walletId)
                        .put("syncId", it.syncId)
                        .put("updatedAt", it.updatedAt)
                )
            }
            root.put("transactions", transactions)

            val budgets = JSONArray()
            dao.getAllBudgets().forEach {
                budgets.put(
                    JSONObject()
                        .put("categoryId", it.categoryId)
                        .put("amount", it.amount)
                        .put("updatedAt", it.updatedAt)
                )
            }
            root.put("budgets", budgets)

            val recurring = JSONArray()
            dao.getAllRecurring().forEach {
                recurring.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("amount", it.amount)
                        .put("type", it.type.name)
                        .put("categoryId", it.categoryId)
                        .put("note", it.note)
                        .put("frequency", it.frequency.name)
                        .put("startEpochDay", it.startEpochDay)
                        .put("lastGeneratedEpochDay", it.lastGeneratedEpochDay)
                        .put("active", it.active)
                        .put("walletId", it.walletId)
                        .put("syncId", it.syncId)
                        .put("updatedAt", it.updatedAt)
                )
            }
            root.put("recurring", recurring)

            root.toString(2)
        }
    }

    /**
     * Thay toàn bộ dữ liệu hiện tại bằng nội dung file sao lưu.
     * File được đọc và kiểm tra xong xuôi trước khi xóa bất cứ thứ gì;
     * việc xóa và ghi nằm trong một giao dịch nên lỗi giữa chừng sẽ không làm mất dữ liệu cũ.
     */
    suspend fun importJson(db: AppDatabase, json: String) {
        val root = JSONObject(json)
        require(root.optString("app") == APP_ID) {
            "Đây không phải file sao lưu của Sổ chi tiêu."
        }
        require(root.optInt("formatVersion", 0) in 1..FORMAT_VERSION) {
            "Phiên bản file sao lưu không được hỗ trợ."
        }

        // File sao lưu cũ (v1) chưa có ví: tạo ví mặc định và gắn mọi thứ vào đó.
        val wallets = root.optJSONArray("wallets").objects().map { o ->
            WalletEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                icon = o.getString("icon"),
                color = o.getLong("color"),
                initialBalance = o.optLong("initialBalance", 0),
                sortOrder = o.optInt("sortOrder", 0),
                syncId = o.optString("syncId", "").ifBlank { newSyncId() },
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }.ifEmpty { listOf(DefaultWallet.create()) }
        val transfers = root.optJSONArray("transfers").objects().map { o ->
            TransferEntity(
                id = o.getLong("id"),
                fromWalletId = o.getLong("fromWalletId"),
                toWalletId = o.getLong("toWalletId"),
                amount = o.getLong("amount"),
                note = o.optString("note", ""),
                dateEpochDay = o.getLong("dateEpochDay"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                syncId = o.optString("syncId", "").ifBlank { newSyncId() },
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val firstWalletId = wallets.first().id

        val categories = root.getJSONArray("categories").objects().map { o ->
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                icon = o.getString("icon"),
                color = o.getLong("color"),
                type = TxType.valueOf(o.getString("type")),
                sortOrder = o.getInt("sortOrder"),
                syncId = o.optString("syncId", "").ifBlank { newSyncId() },
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val transactions = root.getJSONArray("transactions").objects().map { o ->
            TransactionEntity(
                id = o.getLong("id"),
                amount = o.getLong("amount"),
                type = TxType.valueOf(o.getString("type")),
                categoryId = o.getLong("categoryId"),
                note = o.optString("note", ""),
                dateEpochDay = o.getLong("dateEpochDay"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                walletId = o.optLong("walletId", firstWalletId),
                syncId = o.optString("syncId", "").ifBlank { newSyncId() },
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val budgets = root.optJSONArray("budgets").objects().map { o ->
            BudgetEntity(
                categoryId = o.getLong("categoryId"),
                amount = o.getLong("amount"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val recurring = root.optJSONArray("recurring").objects().map { o ->
            RecurringEntity(
                id = o.getLong("id"),
                amount = o.getLong("amount"),
                type = TxType.valueOf(o.getString("type")),
                categoryId = o.getLong("categoryId"),
                note = o.optString("note", ""),
                frequency = Frequency.valueOf(o.getString("frequency")),
                startEpochDay = o.getLong("startEpochDay"),
                lastGeneratedEpochDay = o.getLong("lastGeneratedEpochDay"),
                active = o.optBoolean("active", true),
                walletId = o.optLong("walletId", firstWalletId),
                syncId = o.optString("syncId", "").ifBlank { newSyncId() },
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val categoryIds = categories.map { it.id }.toSet()
        val walletIds = wallets.map { it.id }.toSet()
        require(transactions.all { it.walletId in walletIds } && recurring.all { it.walletId in walletIds }) {
            "File sao lưu bị lỗi: có giao dịch thuộc ví không tồn tại."
        }
        require(transfers.all { it.fromWalletId in walletIds && it.toWalletId in walletIds }) {
            "File sao lưu bị lỗi: có lần chuyển tiền thuộc ví không tồn tại."
        }
        require(categories.isNotEmpty()) { "File sao lưu không có danh mục nào." }
        require(transactions.all { it.categoryId in categoryIds }) {
            "File sao lưu bị lỗi: có giao dịch thuộc danh mục không tồn tại."
        }
        require(recurring.all { it.categoryId in categoryIds }) {
            "File sao lưu bị lỗi: có khoản định kỳ thuộc danh mục không tồn tại."
        }

        val dao = db.dao()
        db.withTransaction {
            dao.deleteAllTransactions()
            dao.deleteAllTransfers()
            dao.deleteAllTombstones()
            dao.deleteAllWallets()
            dao.deleteAllBudgets()
            dao.deleteAllRecurring()
            dao.deleteAllCategories()

            dao.insertWallets(wallets)
            dao.insertTransfers(transfers)
            dao.insertCategories(categories)
            dao.insertTransactions(transactions)
            dao.upsertBudgets(budgets)
            dao.insertRecurringList(recurring)
        }
    }

    /** CSV có BOM UTF-8 để Excel đọc đúng tiếng Việt. */
    fun buildCsv(items: List<TxItem>): String {
        val sb = StringBuilder("﻿")
        sb.append("Ngày,Loại,Danh mục,Ví,Số tiền (VND),Ghi chú\r\n")
        for (t in items) {
            sb.append(Money.dateText(t.dateEpochDay)).append(',')
            sb.append(if (t.type == TxType.INCOME) "Thu" else "Chi").append(',')
            sb.append(csvText(t.categoryName)).append(',')
            sb.append(csvText(t.walletName)).append(',')
            sb.append(t.amount).append(',')
            sb.append(csvText(t.note)).append("\r\n")
        }
        return sb.toString()
    }

    /** Thoát dấu phẩy/ngoặc kép và chặn ô bắt đầu bằng ký tự công thức của Excel. */
    private fun csvText(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in "=+-@") "'$value" else value
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else List(length()) { getJSONObject(it) }
}
