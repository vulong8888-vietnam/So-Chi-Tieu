package vn.sochitieu.data

/*
 * Logic gộp dữ liệu giữa các máy, không phụ thuộc Room hay Android để kiểm thử được.
 * Mỗi bản ghi có syncId (mã duy nhất mọi máy) và updatedAt; tham chiếu giữa các bản ghi
 * dùng syncId thay vì id số của từng máy. Quy tắc: bản sửa mới nhất thắng; bản ghi đã xóa
 * (dấu xóa) chỉ sống lại nếu được sửa SAU lúc xóa.
 */

data class SyncCategory(
    val syncId: String, val name: String, val icon: String, val color: Long,
    val type: String, val sortOrder: Int, val updatedAt: Long
)

data class SyncWallet(
    val syncId: String, val name: String, val icon: String, val color: Long,
    val initialBalance: Long, val sortOrder: Int, val updatedAt: Long
)

data class SyncTransaction(
    val syncId: String, val amount: Long, val type: String,
    val categorySyncId: String, val walletSyncId: String, val note: String,
    val dateEpochDay: Long, val createdAt: Long, val updatedAt: Long
)

data class SyncTransfer(
    val syncId: String, val fromWalletSyncId: String, val toWalletSyncId: String,
    val amount: Long, val note: String, val dateEpochDay: Long, val createdAt: Long,
    val updatedAt: Long
)

data class SyncRecurring(
    val syncId: String, val amount: Long, val type: String,
    val categorySyncId: String, val walletSyncId: String, val note: String,
    val frequency: String, val startEpochDay: Long, val lastGeneratedEpochDay: Long,
    val active: Boolean, val updatedAt: Long
)

/** Ngân sách của một danh mục; [categorySyncId] = "overall" là ngân sách tổng. */
data class SyncBudget(val categorySyncId: String, val amount: Long, val updatedAt: Long) {
    val key: String get() = BUDGET_PREFIX + categorySyncId
}

data class SyncTombstone(val syncId: String, val kind: String, val deletedAt: Long)

const val BUDGET_PREFIX = "budget-"
const val OVERALL_SYNC_ID = "overall"

data class SyncData(
    val categories: List<SyncCategory> = emptyList(),
    val wallets: List<SyncWallet> = emptyList(),
    val transactions: List<SyncTransaction> = emptyList(),
    val transfers: List<SyncTransfer> = emptyList(),
    val recurring: List<SyncRecurring> = emptyList(),
    val budgets: List<SyncBudget> = emptyList(),
    val tombstones: List<SyncTombstone> = emptyList()
) {
    /** Sắp xếp theo mã để hai bản dữ liệu giống nhau so sánh bằng nhau. */
    fun sorted(): SyncData = SyncData(
        categories.sortedBy { it.syncId },
        wallets.sortedBy { it.syncId },
        transactions.sortedBy { it.syncId },
        transfers.sortedBy { it.syncId },
        recurring.sortedBy { it.syncId },
        budgets.sortedBy { it.key },
        tombstones.sortedBy { it.syncId }
    )
}

private fun <T> bestBy(items: List<T>, key: (T) -> String, stamp: (T) -> Long): Map<String, T> {
    val out = LinkedHashMap<String, T>()
    for (item in items) {
        val k = key(item)
        val cur = out[k]
        // Bằng nhau thì giữ bản đứng trước (bản của máy này).
        if (cur == null || stamp(item) > stamp(cur)) out[k] = item
    }
    return out
}

private fun naturalCategoryKey(c: SyncCategory) = c.type + "|" + c.name.trim().lowercase()
private fun naturalWalletKey(w: SyncWallet) = w.name.trim().lowercase()

/**
 * Hai máy cùng tạo "Ăn uống" độc lập sẽ có hai syncId khác nhau. Nếu mỗi bên có đúng một mục
 * trùng tên (và loại) mà syncId khác nhau thì coi là một, chọn syncId nhỏ hơn làm chuẩn.
 * Kết quả: bảng đổi từ syncId cũ sang syncId chuẩn, áp dụng được cho cả hai bên.
 */
fun naturalKeyRemap(local: SyncData, remote: SyncData): Map<String, String> {
    val remap = HashMap<String, String>()

    fun <T> pair(l: List<T>, r: List<T>, nk: (T) -> String, id: (T) -> String) {
        val lg = l.groupBy(nk)
        val rg = r.groupBy(nk)
        for ((k, ls) in lg) {
            val rs = rg[k] ?: continue
            if (ls.size == 1 && rs.size == 1) {
                val a = id(ls[0])
                val b = id(rs[0])
                if (a != b) {
                    if (a < b) remap[b] = a else remap[a] = b
                }
            }
        }
    }

    pair(local.categories, remote.categories, ::naturalCategoryKey) { it.syncId }
    pair(local.wallets, remote.wallets, ::naturalWalletKey) { it.syncId }
    return remap
}

/** Đổi syncId của danh mục/ví (và mọi chỗ tham chiếu) theo [remap]. */
fun remapIds(data: SyncData, remap: Map<String, String>): SyncData {
    if (remap.isEmpty()) return data
    fun m(id: String) = remap[id] ?: id
    return SyncData(
        categories = data.categories.map { it.copy(syncId = m(it.syncId)) },
        wallets = data.wallets.map { it.copy(syncId = m(it.syncId)) },
        transactions = data.transactions.map {
            it.copy(categorySyncId = m(it.categorySyncId), walletSyncId = m(it.walletSyncId))
        },
        transfers = data.transfers.map {
            it.copy(fromWalletSyncId = m(it.fromWalletSyncId), toWalletSyncId = m(it.toWalletSyncId))
        },
        recurring = data.recurring.map {
            it.copy(categorySyncId = m(it.categorySyncId), walletSyncId = m(it.walletSyncId))
        },
        budgets = data.budgets.map { it.copy(categorySyncId = m(it.categorySyncId)) },
        tombstones = data.tombstones.map {
            val id = it.syncId
            val newId = if (id.startsWith(BUDGET_PREFIX)) BUDGET_PREFIX + m(id.removePrefix(BUDGET_PREFIX)) else m(id)
            it.copy(syncId = newId)
        }
    )
}

/** Gộp hai bản dữ liệu (đã [remapIds] cho khớp mã). Kết quả đã sắp xếp. */
fun mergeSync(local: SyncData, remote: SyncData): SyncData {
    val tomb: Map<String, SyncTombstone> =
        bestBy(local.tombstones + remote.tombstones, { it.syncId }, { it.deletedAt })

    fun alive(key: String, stamp: Long): Boolean {
        val t = tomb[key] ?: return true
        return stamp > t.deletedAt
    }

    val catPool = bestBy(local.categories + remote.categories, { it.syncId }, { it.updatedAt })
    val walletPool = bestBy(local.wallets + remote.wallets, { it.syncId }, { it.updatedAt })

    val cats = LinkedHashMap(catPool.filter { alive(it.key, it.value.updatedAt) })
    val wallets = LinkedHashMap(walletPool.filter { alive(it.key, it.value.updatedAt) })

    val txs = bestBy(local.transactions + remote.transactions, { it.syncId }, { it.updatedAt })
        .filter { alive(it.key, it.value.updatedAt) }.values.toList()
    val transfers = bestBy(local.transfers + remote.transfers, { it.syncId }, { it.updatedAt })
        .filter { alive(it.key, it.value.updatedAt) }.values.toList()
    val recurring = bestBy(
        local.recurring + remote.recurring, { it.syncId }, { it.updatedAt }
    ).let { best ->
        // Cùng thời điểm sửa thì lấy bên đã tạo giao dịch đến ngày muộn hơn.
        val byId = HashMap<String, SyncRecurring>()
        for (r in local.recurring + remote.recurring) {
            val b = best[r.syncId] ?: continue
            if (r.updatedAt == b.updatedAt) {
                val cur = byId[r.syncId]
                if (cur == null || r.lastGeneratedEpochDay > cur.lastGeneratedEpochDay) byId[r.syncId] = r
            }
        }
        best.mapValues { byId[it.key] ?: it.value }
    }.filter { alive(it.key, it.value.updatedAt) }.values.toList()
    val budgets = bestBy(local.budgets + remote.budgets, { it.key }, { it.updatedAt })
        .filter { alive(it.key, it.value.updatedAt) }.values.toList()

    // Cứu danh mục/ví đã bị xóa ở máy khác nhưng máy này vẫn có giao dịch dùng nó.
    fun rescueCategory(id: String) {
        if (id in cats) return
        val c = catPool[id] ?: return
        val t = tomb[id]
        cats[id] = if (t != null) c.copy(updatedAt = maxOf(c.updatedAt, t.deletedAt + 1)) else c
    }

    fun rescueWallet(id: String) {
        if (id in wallets) return
        val w = walletPool[id] ?: return
        val t = tomb[id]
        wallets[id] = if (t != null) w.copy(updatedAt = maxOf(w.updatedAt, t.deletedAt + 1)) else w
    }

    txs.forEach { rescueCategory(it.categorySyncId); rescueWallet(it.walletSyncId) }
    recurring.forEach { rescueCategory(it.categorySyncId); rescueWallet(it.walletSyncId) }
    transfers.forEach { rescueWallet(it.fromWalletSyncId); rescueWallet(it.toWalletSyncId) }

    return SyncData(
        categories = cats.values.toList(),
        wallets = wallets.values.toList(),
        transactions = txs.filter { it.categorySyncId in cats && it.walletSyncId in wallets },
        transfers = transfers.filter { it.fromWalletSyncId in wallets && it.toWalletSyncId in wallets },
        recurring = recurring.filter { it.categorySyncId in cats && it.walletSyncId in wallets },
        budgets = budgets.filter { it.categorySyncId == OVERALL_SYNC_ID || it.categorySyncId in cats },
        tombstones = tomb.values.toList()
    ).sorted()
}
