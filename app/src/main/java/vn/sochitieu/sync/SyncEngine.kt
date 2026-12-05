package vn.sochitieu.sync

import androidx.room.withTransaction
import vn.sochitieu.data.AppDatabase
import vn.sochitieu.data.SyncData
import vn.sochitieu.data.SyncJson
import vn.sochitieu.data.SyncStore
import vn.sochitieu.data.mergeSync
import vn.sochitieu.data.naturalKeyRemap
import vn.sochitieu.data.remapIds

/** Một lần đồng bộ: tải file trên Drive, gộp với dữ liệu máy này, ghi lại cả hai nơi. */
object SyncEngine {

    suspend fun sync(db: AppDatabase, token: String) {
        val drive = DriveClient(token)
        val dao = db.dao()

        val files = drive.listFiles()
        var remote = SyncData()
        for (f in files) {
            remote = mergeSync(remote, SyncJson.fromJson(drive.download(f.id)))
        }

        // Chụp, gộp và ghi trong cùng một giao dịch để thay đổi của người dùng không bị ghi đè giữa chừng.
        val merged = db.withTransaction {
            val local0 = SyncStore.snapshot(dao)
            val remap = naturalKeyRemap(local0, remote)
            if (remap.isNotEmpty()) SyncStore.applyRemap(dao, remap)
            val local = if (remap.isEmpty()) local0 else SyncStore.snapshot(dao)
            val m = mergeSync(local, remapIds(remote, remap))
            SyncStore.apply(dao, m)
            m
        }

        when {
            files.isEmpty() -> drive.create(SyncJson.toJson(merged))
            files.size > 1 || merged != remote -> {
                drive.update(files[0].id, SyncJson.toJson(merged))
                files.drop(1).forEach { drive.delete(it.id) }
            }
        }
    }
}
