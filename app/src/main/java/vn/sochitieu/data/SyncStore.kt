package vn.sochitieu.data

/** Cầu nối giữa Room và [SyncData]: chụp dữ liệu máy này và áp dụng kết quả gộp. */
object SyncStore {

    suspend fun snapshot(dao: AppDao): SyncData {
        val cats = dao.getAllCategories()
        val wallets = dao.getAllWallets()
        val catSync = cats.associate { it.id to it.syncId }
        val walletSync = wallets.associate { it.id to it.syncId }
        val fallbackWallet = wallets.firstOrNull()?.syncId

        return SyncData(
            categories = cats.map {
                SyncCategory(it.syncId, it.name, it.icon, it.color, it.type.name, it.sortOrder, it.updatedAt)
            },
            wallets = wallets.map {
                SyncWallet(it.syncId, it.name, it.icon, it.color, it.initialBalance, it.sortOrder, it.updatedAt)
            },
            transactions = dao.getAllTransactions().mapNotNull { t ->
                val c = catSync[t.categoryId] ?: return@mapNotNull null
                val w = walletSync[t.walletId] ?: fallbackWallet ?: return@mapNotNull null
                SyncTransaction(
                    t.syncId, t.amount, t.type.name, c, w, t.note,
                    t.dateEpochDay, t.createdAt, t.updatedAt
                )
            },
            transfers = dao.getAllTransfers().mapNotNull { t ->
                val f = walletSync[t.fromWalletId] ?: return@mapNotNull null
                val to = walletSync[t.toWalletId] ?: return@mapNotNull null
                SyncTransfer(t.syncId, f, to, t.amount, t.note, t.dateEpochDay, t.createdAt, t.updatedAt)
            },
            recurring = dao.getAllRecurring().mapNotNull { r ->
                val c = catSync[r.categoryId] ?: return@mapNotNull null
                val w = walletSync[r.walletId] ?: fallbackWallet ?: return@mapNotNull null
                SyncRecurring(
                    r.syncId, r.amount, r.type.name, c, w, r.note, r.frequency.name,
                    r.startEpochDay, r.lastGeneratedEpochDay, r.active, r.updatedAt
                )
            },
            budgets = dao.getAllBudgets().mapNotNull { b ->
                val c = if (b.categoryId == OVERALL_BUDGET_ID) OVERALL_SYNC_ID
                else catSync[b.categoryId] ?: return@mapNotNull null
                SyncBudget(c, b.amount, b.updatedAt)
            },
            tombstones = dao.getAllTombstones().map { SyncTombstone(it.syncId, it.kind, it.deletedAt) }
        )
    }

    /** Đổi syncId của danh mục/ví (và dấu xóa) trên máy này theo [remap]. */
    suspend fun applyRemap(dao: AppDao, remap: Map<String, String>) {
        val cats = dao.getAllCategories().filter { it.syncId in remap }
            .map { it.copy(syncId = remap.getValue(it.syncId)) }
        if (cats.isNotEmpty()) dao.updateCategories(cats)
        val wallets = dao.getAllWallets().filter { it.syncId in remap }
            .map { it.copy(syncId = remap.getValue(it.syncId)) }
        if (wallets.isNotEmpty()) dao.updateWallets(wallets)

        val old = dao.getAllTombstones()
        val mapped = remapIds(
            SyncData(tombstones = old.map { SyncTombstone(it.syncId, it.kind, it.deletedAt) }),
            remap
        ).tombstones
        if (mapped != old.map { SyncTombstone(it.syncId, it.kind, it.deletedAt) }) {
            dao.deleteAllTombstones()
            dao.insertTombstones(mapped.map { TombstoneEntity(it.syncId, it.kind, it.deletedAt) })
        }
    }

    /** Ghi kết quả gộp vào Room: thêm mới, cập nhật chỗ khác, xóa những mục đã có dấu xóa. */
    suspend fun apply(dao: AppDao, merged: SyncData) {
        val tomb = merged.tombstones.associateBy { it.syncId }

        // Danh mục và ví trước để có id máy này cho các bản ghi tham chiếu.
        val localCats = dao.getAllCategories().associateBy { it.syncId }
        val catId = HashMap<String, Long>()
        val catUpdates = ArrayList<CategoryEntity>()
        for (c in merged.categories) {
            val ex = localCats[c.syncId]
            val ent = CategoryEntity(
                id = ex?.id ?: 0, name = c.name, icon = c.icon, color = c.color,
                type = TxType.valueOf(c.type), sortOrder = c.sortOrder,
                syncId = c.syncId, updatedAt = c.updatedAt
            )
            if (ex == null) {
                catId[c.syncId] = dao.insertCategory(ent)
            } else {
                catId[c.syncId] = ex.id
                if (ex != ent) catUpdates.add(ent)
            }
        }
        if (catUpdates.isNotEmpty()) dao.updateCategories(catUpdates)

        val localWallets = dao.getAllWallets().associateBy { it.syncId }
        val walletId = HashMap<String, Long>()
        val walletUpdates = ArrayList<WalletEntity>()
        for (w in merged.wallets) {
            val ex = localWallets[w.syncId]
            val ent = WalletEntity(
                id = ex?.id ?: 0, name = w.name, icon = w.icon, color = w.color,
                initialBalance = w.initialBalance, sortOrder = w.sortOrder,
                syncId = w.syncId, updatedAt = w.updatedAt
            )
            if (ex == null) {
                walletId[w.syncId] = dao.insertWallet(ent)
            } else {
                walletId[w.syncId] = ex.id
                if (ex != ent) walletUpdates.add(ent)
            }
        }
        if (walletUpdates.isNotEmpty()) dao.updateWallets(walletUpdates)

        // Giao dịch
        val localTx = dao.getAllTransactions().associateBy { it.syncId }
        val txInsert = ArrayList<TransactionEntity>()
        val txUpdate = ArrayList<TransactionEntity>()
        val txKeep = HashSet<String>()
        for (t in merged.transactions) {
            val c = catId[t.categorySyncId] ?: continue
            val w = walletId[t.walletSyncId] ?: continue
            txKeep.add(t.syncId)
            val ex = localTx[t.syncId]
            val ent = TransactionEntity(
                id = ex?.id ?: 0, amount = t.amount, type = TxType.valueOf(t.type), categoryId = c,
                note = t.note, dateEpochDay = t.dateEpochDay, createdAt = t.createdAt,
                walletId = w, syncId = t.syncId, updatedAt = t.updatedAt
            )
            if (ex == null) txInsert.add(ent) else if (ex != ent) txUpdate.add(ent)
        }
        if (txInsert.isNotEmpty()) dao.insertTransactions(txInsert)
        if (txUpdate.isNotEmpty()) dao.updateTransactions(txUpdate)
        val txDelete = localTx.values.filter { it.syncId !in txKeep && it.syncId in tomb }.map { it.id }
        txDelete.chunked(500).forEach { dao.deleteTransactionsByIds(it) }

        // Chuyển tiền
        val localTr = dao.getAllTransfers().associateBy { it.syncId }
        val trInsert = ArrayList<TransferEntity>()
        val trUpdate = ArrayList<TransferEntity>()
        val trKeep = HashSet<String>()
        for (t in merged.transfers) {
            val f = walletId[t.fromWalletSyncId] ?: continue
            val to = walletId[t.toWalletSyncId] ?: continue
            trKeep.add(t.syncId)
            val ex = localTr[t.syncId]
            val ent = TransferEntity(
                id = ex?.id ?: 0, fromWalletId = f, toWalletId = to, amount = t.amount,
                note = t.note, dateEpochDay = t.dateEpochDay, createdAt = t.createdAt,
                syncId = t.syncId, updatedAt = t.updatedAt
            )
            if (ex == null) trInsert.add(ent) else if (ex != ent) trUpdate.add(ent)
        }
        if (trInsert.isNotEmpty()) dao.insertTransfers(trInsert)
        if (trUpdate.isNotEmpty()) dao.updateTransfers(trUpdate)
        localTr.values.filter { it.syncId !in trKeep && it.syncId in tomb }.map { it.id }
            .chunked(500).forEach { dao.deleteTransfersByIds(it) }

        // Khoản định kỳ
        val localRec = dao.getAllRecurring().associateBy { it.syncId }
        val recInsert = ArrayList<RecurringEntity>()
        val recUpdate = ArrayList<RecurringEntity>()
        val recKeep = HashSet<String>()
        for (r in merged.recurring) {
            val c = catId[r.categorySyncId] ?: continue
            val w = walletId[r.walletSyncId] ?: continue
            recKeep.add(r.syncId)
            val ex = localRec[r.syncId]
            val ent = RecurringEntity(
                id = ex?.id ?: 0, amount = r.amount, type = TxType.valueOf(r.type), categoryId = c,
                note = r.note, frequency = Frequency.valueOf(r.frequency),
                startEpochDay = r.startEpochDay, lastGeneratedEpochDay = r.lastGeneratedEpochDay,
                active = r.active, walletId = w, syncId = r.syncId, updatedAt = r.updatedAt
            )
            if (ex == null) recInsert.add(ent) else if (ex != ent) recUpdate.add(ent)
        }
        if (recInsert.isNotEmpty()) dao.insertRecurringList(recInsert)
        if (recUpdate.isNotEmpty()) dao.updateRecurringList(recUpdate)
        localRec.values.filter { it.syncId !in recKeep && it.syncId in tomb }.map { it.id }
            .chunked(500).forEach { dao.deleteRecurringByIds(it) }

        // Ngân sách (khóa theo danh mục)
        val localBudgets = dao.getAllBudgets().associateBy { it.categoryId }
        val budgetUpserts = ArrayList<BudgetEntity>()
        val budgetKeep = HashSet<Long>()
        for (b in merged.budgets) {
            val cid = if (b.categorySyncId == OVERALL_SYNC_ID) OVERALL_BUDGET_ID
            else catId[b.categorySyncId] ?: continue
            budgetKeep.add(cid)
            val ent = BudgetEntity(cid, b.amount, b.updatedAt)
            if (localBudgets[cid] != ent) budgetUpserts.add(ent)
        }
        if (budgetUpserts.isNotEmpty()) dao.upsertBudgets(budgetUpserts)
        val catSyncById = localCats.values.associate { it.id to it.syncId }
        val budgetDelete = localBudgets.keys.filter { cid ->
            cid !in budgetKeep && BUDGET_PREFIX + (
                if (cid == OVERALL_BUDGET_ID) OVERALL_SYNC_ID else catSyncById[cid] ?: ""
                ) in tomb
        }
        if (budgetDelete.isNotEmpty()) dao.deleteBudgetsByIds(budgetDelete)

        // Danh mục và ví đã bị xóa ở máy khác (chỉ xóa khi không còn ai dùng).
        val mergedCatIds = merged.categories.map { it.syncId }.toSet()
        for (c in localCats.values) {
            if (c.syncId in mergedCatIds || c.syncId !in tomb) continue
            if (dao.countByCategory(c.id) == 0 && dao.countRecurringByCategory(c.id) == 0) {
                dao.deleteBudget(c.id)
                dao.deleteCategoriesByIds(listOf(c.id))
            }
        }
        val mergedWalletIds = merged.wallets.map { it.syncId }.toSet()
        for (w in localWallets.values) {
            if (w.syncId in mergedWalletIds || w.syncId !in tomb) continue
            if (dao.countTransactionsByWallet(w.id) == 0 && dao.countRecurringByWallet(w.id) == 0 &&
                dao.countTransfersByWallet(w.id) == 0
            ) {
                dao.deleteWalletsByIds(listOf(w.id))
            }
        }

        dao.deleteAllTombstones()
        dao.insertTombstones(merged.tombstones.map { TombstoneEntity(it.syncId, it.kind, it.deletedAt) })

        // Luôn còn ít nhất một ví và một danh mục để app dùng được.
        val now = System.currentTimeMillis()
        if (dao.walletCount() == 0) dao.insertWallet(DefaultWallet.create().copy(updatedAt = now))
        if (dao.categoryCount() == 0) {
            dao.insertCategories(DefaultCategories.all.map { it.copy(updatedAt = now) })
        }
    }
}
