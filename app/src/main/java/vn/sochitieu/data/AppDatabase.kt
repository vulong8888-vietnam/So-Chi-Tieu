package vn.sochitieu.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        RecurringEntity::class,
        WalletEntity::class,
        TransferEntity::class,
        TombstoneEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): AppDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** v1 -> v2: thêm bảng ngân sách, giữ nguyên dữ liệu cũ. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budgets` " +
                        "(`categoryId` INTEGER NOT NULL, `amount` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`categoryId`))"
                )
            }
        }

        /** v2 -> v3: thêm bảng chi tiêu định kỳ. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`categoryId` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`frequency` TEXT NOT NULL, " +
                        "`startEpochDay` INTEGER NOT NULL, " +
                        "`lastGeneratedEpochDay` INTEGER NOT NULL, " +
                        "`active` INTEGER NOT NULL)"
                )
            }
        }

        /** v3 -> v4: thêm ví và chuyển tiền; mọi giao dịch cũ thuộc ví mặc định "Tiền mặt" (id 1). */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `wallets` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`icon` TEXT NOT NULL, " +
                        "`color` INTEGER NOT NULL, " +
                        "`initialBalance` INTEGER NOT NULL DEFAULT 0, " +
                        "`sortOrder` INTEGER NOT NULL DEFAULT 0)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transfers` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`fromWalletId` INTEGER NOT NULL, " +
                        "`toWalletId` INTEGER NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_fromWalletId` ON `transfers` (`fromWalletId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_toWalletId` ON `transfers` (`toWalletId`)")
                db.execSQL(
                    "INSERT INTO `wallets` (`id`, `name`, `icon`, `color`, `initialBalance`, `sortOrder`) " +
                        "VALUES (1, 'Tiền mặt', '💵', ${DefaultWallet.COLOR}, 0, 0)"
                )
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `walletId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `recurring` ADD COLUMN `walletId` INTEGER NOT NULL DEFAULT 1")
            }
        }

        /** v4 -> v5: thêm mã đồng bộ (syncId), thời điểm sửa (updatedAt) và bảng dấu xóa. */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                for (table in listOf("categories", "wallets", "transactions", "transfers", "recurring")) {
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE `$table` SET `syncId` = lower(hex(randomblob(16))), `updatedAt` = $now")
                }
                // Giao dịch giữ thời điểm tạo làm mốc sửa lần cuối.
                db.execSQL("UPDATE `transactions` SET `updatedAt` = `createdAt`")
                db.execSQL("UPDATE `transfers` SET `updatedAt` = `createdAt`")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `budgets` SET `updatedAt` = $now")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_syncId` ON `transactions` (`syncId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tombstones` (" +
                        "`syncId` TEXT NOT NULL, `kind` TEXT NOT NULL, `deletedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`syncId`))"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sochitieu.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
