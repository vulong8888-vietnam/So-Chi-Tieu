package vn.sochitieu.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import vn.sochitieu.MainActivity
import vn.sochitieu.R
import vn.sochitieu.data.AppDatabase
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Cài đặt nhắc nhở: bật/tắt và giờ nhắc (mặc định 20:00). */
class ReminderPrefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("reminder", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean("enabled", false)
        set(value) {
            sp.edit().putBoolean("enabled", value).apply()
        }

    var hour: Int
        get() = sp.getInt("hour", 20)
        set(value) {
            sp.edit().putInt("hour", value).apply()
        }

    var minute: Int
        get() = sp.getInt("minute", 0)
        set(value) {
            sp.edit().putInt("minute", value).apply()
        }
}

object ReminderScheduler {
    private const val WORK_NAME = "daily_reminder"

    /**
     * Đặt lịch theo cài đặt hiện tại: bật thì chạy mỗi 24 giờ, lần đầu vào đúng giờ đã chọn;
     * tắt thì hủy. Gọi lại nhiều lần được, mỗi lần sẽ căn lại giờ cho chuẩn.
     */
    fun apply(context: Context) {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        val prefs = ReminderPrefs(appContext)

        if (!prefs.enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(prefs.hour, prefs.minute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delayMillis = Duration.between(now, next).toMillis()

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

/** Đến giờ nhắc: chỉ báo nếu hôm nay chưa có giao dịch nào. */
class ReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!ReminderPrefs(applicationContext).enabled) return Result.success()

        val today = LocalDate.now().toEpochDay()
        val loggedToday = AppDatabase.get(applicationContext).dao().countOnDay(today)
        if (loggedToday == 0) ReminderNotifier.show(applicationContext)
        return Result.success()
    }
}

object ReminderNotifier {
    private const val CHANNEL_ID = "daily_reminder"
    private const val NOTIFICATION_ID = 1001

    @SuppressLint("MissingPermission")
    fun show(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(
                CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_DEFAULT
            )
                .setName("Nhắc ghi chi tiêu")
                .setDescription("Nhắc bạn ghi lại chi tiêu mỗi ngày")
                .build()
        )

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Sổ chi tiêu")
            .setContentText("Hôm nay bạn đã ghi chi tiêu chưa?")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Hôm nay bạn đã ghi chi tiêu chưa? Ghi lại ngay để không bị quên nhé.")
            )
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}
