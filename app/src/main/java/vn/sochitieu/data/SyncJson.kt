package vn.sochitieu.data

import org.json.JSONArray
import org.json.JSONObject

/** Chuyển [SyncData] từ/sang JSON (file đồng bộ trên Google Drive). */
object SyncJson {

    private const val FORMAT = "SoChiTieuSync"
    private const val VERSION = 1

    fun toJson(d: SyncData): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)

        root.put("categories", JSONArray().also { arr ->
            d.categories.forEach {
                arr.put(
                    JSONObject().put("syncId", it.syncId).put("name", it.name).put("icon", it.icon)
                        .put("color", it.color).put("type", it.type).put("sortOrder", it.sortOrder)
                        .put("updatedAt", it.updatedAt)
                )
            }
        })
        root.put("wallets", JSONArray().also { arr ->
            d.wallets.forEach {
                arr.put(
                    JSONObject().put("syncId", it.syncId).put("name", it.name).put("icon", it.icon)
                        .put("color", it.color).put("initialBalance", it.initialBalance)
                        .put("sortOrder", it.sortOrder).put("updatedAt", it.updatedAt)
                )
            }
        })
        root.put("transactions", JSONArray().also { arr ->
            d.transactions.forEach {
                arr.put(
                    JSONObject().put("syncId", it.syncId).put("amount", it.amount).put("type", it.type)
                        .put("category", it.categorySyncId).put("wallet", it.walletSyncId)
                        .put("note", it.note).put("day", it.dateEpochDay)
                        .put("createdAt", it.createdAt).put("updatedAt", it.updatedAt)
                )
            }
        })
        root.put("transfers", JSONArray().also { arr ->
            d.transfers.forEach {
                arr.put(
                    JSONObject().put("syncId", it.syncId).put("from", it.fromWalletSyncId)
                        .put("to", it.toWalletSyncId).put("amount", it.amount).put("note", it.note)
                        .put("day", it.dateEpochDay).put("createdAt", it.createdAt)
                        .put("updatedAt", it.updatedAt)
                )
            }
        })
        root.put("recurring", JSONArray().also { arr ->
            d.recurring.forEach {
                arr.put(
                    JSONObject().put("syncId", it.syncId).put("amount", it.amount).put("type", it.type)
                        .put("category", it.categorySyncId).put("wallet", it.walletSyncId)
                        .put("note", it.note).put("frequency", it.frequency)
                        .put("start", it.startEpochDay).put("lastGenerated", it.lastGeneratedEpochDay)
                        .put("active", it.active).put("updatedAt", it.updatedAt)
                )
            }
        })
        root.put("budgets", JSONArray().also { arr ->
            d.budgets.forEach {
                arr.put(
                    JSONObject().put("category", it.categorySyncId).put("amount", it.amount)
                        .put("updatedAt", it.updatedAt)
                )
            }
        })
        root.put("tombstones", JSONArray().also { arr ->
            d.tombstones.forEach {
                arr.put(
                    JSONObject().put("syncId", it.syncId).put("kind", it.kind)
                        .put("deletedAt", it.deletedAt)
                )
            }
        })
        return root.toString()
    }

    fun fromJson(text: String): SyncData {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "File đồng bộ không đúng định dạng." }
        require(root.optInt("version", 0) in 1..VERSION) {
            "File đồng bộ do phiên bản app mới hơn tạo ra. Hãy cập nhật app."
        }
        fun JSONArray?.objs(): List<JSONObject> =
            if (this == null) emptyList() else List(length()) { getJSONObject(it) }

        return SyncData(
            categories = root.optJSONArray("categories").objs().map {
                SyncCategory(
                    it.getString("syncId"), it.getString("name"), it.getString("icon"),
                    it.getLong("color"), it.getString("type"), it.optInt("sortOrder", 0),
                    it.getLong("updatedAt")
                )
            },
            wallets = root.optJSONArray("wallets").objs().map {
                SyncWallet(
                    it.getString("syncId"), it.getString("name"), it.getString("icon"),
                    it.getLong("color"), it.optLong("initialBalance", 0), it.optInt("sortOrder", 0),
                    it.getLong("updatedAt")
                )
            },
            transactions = root.optJSONArray("transactions").objs().map {
                SyncTransaction(
                    it.getString("syncId"), it.getLong("amount"), it.getString("type"),
                    it.getString("category"), it.getString("wallet"), it.optString("note", ""),
                    it.getLong("day"), it.optLong("createdAt", 0), it.getLong("updatedAt")
                )
            },
            transfers = root.optJSONArray("transfers").objs().map {
                SyncTransfer(
                    it.getString("syncId"), it.getString("from"), it.getString("to"),
                    it.getLong("amount"), it.optString("note", ""), it.getLong("day"),
                    it.optLong("createdAt", 0), it.getLong("updatedAt")
                )
            },
            recurring = root.optJSONArray("recurring").objs().map {
                SyncRecurring(
                    it.getString("syncId"), it.getLong("amount"), it.getString("type"),
                    it.getString("category"), it.getString("wallet"), it.optString("note", ""),
                    it.getString("frequency"), it.getLong("start"), it.getLong("lastGenerated"),
                    it.optBoolean("active", true), it.getLong("updatedAt")
                )
            },
            budgets = root.optJSONArray("budgets").objs().map {
                SyncBudget(it.getString("category"), it.getLong("amount"), it.getLong("updatedAt"))
            },
            tombstones = root.optJSONArray("tombstones").objs().map {
                SyncTombstone(it.getString("syncId"), it.optString("kind", ""), it.getLong("deletedAt"))
            }
        )
    }
}
