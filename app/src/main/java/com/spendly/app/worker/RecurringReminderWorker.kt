package com.spendly.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.spendly.app.data.local.SpendlyDatabase
import com.spendly.app.util.FinanceUtils
import java.util.concurrent.TimeUnit

class RecurringReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = SpendlyDatabase.getDatabase(applicationContext)
        val today = FinanceUtils.todayDhakaString()
        val dueItems = db.recurringDao().getAllRecurringOnce().filter {
            it.isActive && it.reminderEnabled && it.nextDueDate <= today
        }

        if (dueItems.isNotEmpty()) {
            showDueNotification(dueItems.size, dueItems.first().title, dueItems.first().amount)
        }
        return Result.success()
    }

    private fun showDueNotification(count: Int, firstTitle: String, firstAmount: Long) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "spendly_recurring_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recurring Payment Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val text = if (count == 1) {
            "$firstTitle (${FinanceUtils.formatBDT(firstAmount)}) is due. Tap Spendly to confirm."
        } else {
            "$count scheduled recurring payments are due today. Open Spendly to review and confirm."
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Spendly Reminder")
            .setContentText(text)
            .setAutoCancel(true)
            .build()

        try {
            manager.notify(1001, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted on Android 13+
        }
    }

    companion object {
        fun scheduleDailyCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<RecurringReminderWorker>(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "spendly_daily_recurring_check",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
