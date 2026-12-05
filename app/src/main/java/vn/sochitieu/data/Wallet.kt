package vn.sochitieu.data

/** Id của ví mặc định, được tạo sẵn ở lần cài đầu và khi nâng cấp từ bản chưa có ví. */
const val DEFAULT_WALLET_ID = 1L

object DefaultWallet {
    const val COLOR = 0xFF4DB6ACL

    fun create() = WalletEntity(
        id = DEFAULT_WALLET_ID,
        name = "Tiền mặt",
        icon = "💵",
        color = COLOR,
        initialBalance = 0,
        sortOrder = 0,
        syncId = "default-wallet-cash",
        updatedAt = 0
    )
}

/** Số dư hiện tại của một ví: ban đầu + thu - chi + tiền chuyển vào - tiền chuyển ra. */
data class WalletBalance(
    val wallet: WalletEntity,
    val income: Long,
    val expense: Long,
    val transferIn: Long,
    val transferOut: Long
) {
    val balance: Long
        get() = wallet.initialBalance + income - expense + transferIn - transferOut
}

fun computeWalletBalances(
    wallets: List<WalletEntity>,
    sums: List<WalletTypeSum>,
    transfers: List<TransferEntity>
): List<WalletBalance> = wallets.map { w ->
    WalletBalance(
        wallet = w,
        income = sums.filter { it.walletId == w.id && it.type == TxType.INCOME }.sumOf { it.total },
        expense = sums.filter { it.walletId == w.id && it.type == TxType.EXPENSE }.sumOf { it.total },
        transferIn = transfers.filter { it.toWalletId == w.id }.sumOf { it.amount },
        transferOut = transfers.filter { it.fromWalletId == w.id }.sumOf { it.amount }
    )
}
