package com.example.mimeproductivity.ui.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.mimeproductivity.R
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.data.alerts
import com.example.mimeproductivity.model.StockAlert
import com.example.mimeproductivity.ui.home.HomeActivity
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class StockAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = Repositories.alertStore
        val allowed = applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed || !settings.enabled.first()) return Result.success()
        Repositories.stock.refresh()
        val alerts = Repositories.stock.alerts.first()
        val seen = settings.notified()
        val fresh = alerts.filter { it.key !in seen }
        if (fresh.isNotEmpty()) show(fresh)
        settings.setNotified(alerts.map { it.key }.toSet())
        return Result.success()
    }

    private fun show(alerts: List<StockAlert>) {
        val context = applicationContext
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
        val titles = alerts.map { it.title(context) }
        val title = titles.singleOrNull()
            ?: context.resources.getQuantityString(R.plurals.notification_summary, titles.size, titles.size)
        val lines = Notification.InboxStyle()
        titles.forEach(lines::addLine)
        // Home goes underneath so Back from the list stays inside the app.
        val open = TaskStackBuilder.create(context)
            .addNextIntent(Intent(context, HomeActivity::class.java))
            .addNextIntent(Intent(context, NotificationsActivity::class.java))
            .getPendingIntent(0, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(titles.joinToString())
                .setStyle(lines)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL = "stock_alerts"
        private const val WORK_NAME = "stock_alerts"
        private const val NOTIFICATION_ID = 1

        // 15 minutes is the shortest period Android allows, and it may delay a run to save battery.
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                PeriodicWorkRequestBuilder<StockAlertWorker>(15, TimeUnit.MINUTES).build(),
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        }
    }
}
