package com.umar.openendedhigh

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

/**
 * Central helper for notification channel setup, permission checks,
 * posting GharKharch notifications with PendingIntents, and scheduling WorkManager reminders.
 */
object NotificationHelper {

    const val CHANNEL_ID = "gharkharch_alerts"
    private const val CHANNEL_NAME = "GharKharch Alerts & Reminders"
    private const val CHANNEL_DESC = "Notifications for transfers, expenses, 80% budget alerts, and monthly reminders"

    private const val ID_TRANSFER_SAVED = 1001
    private const val ID_EXPENSE_ADDED = 1002
    private const val ID_BUDGET_80_WARNING = 1003
    private const val ID_MONTHLY_REMINDER = 1004

    private const val MONTHLY_WORK_NAME = "gharkharch_monthly_reminder"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showTransferSavedNotification(context: Context, transfer: Transfer) {
        val title = "Transfer Recorded"
        val message = "${MoneyUtils.formatSar(transfer.sarAmount)} sent to ${transfer.recipient} (${MoneyUtils.formatPkr(transfer.pkrAmount)})."
        val pendingIntent = buildPendingIntent(
            context = context,
            requestCode = ID_TRANSFER_SAVED,
            targetIntent = Intent(context, HistoryActivity::class.java),
            includeDashboardParent = true
        )
        postNotification(context, ID_TRANSFER_SAVED, title, message, pendingIntent)
    }

    fun showExpenseAddedNotification(context: Context, expense: Expense) {
        val title = "Expense Added"
        val message = "${MoneyUtils.formatPkr(expense.pkrAmount)} spent on ${expense.category} at ${expense.place}."
        val pendingIntent = buildPendingIntent(
            context = context,
            requestCode = ID_EXPENSE_ADDED,
            targetIntent = Intent(context, HistoryActivity::class.java),
            includeDashboardParent = true
        )
        postNotification(context, ID_EXPENSE_ADDED, title, message, pendingIntent)
    }

    fun show80PercentBudgetWarning(
        context: Context,
        spentPercent: Int,
        remainingPkr: BigDecimal
    ) {
        val title = "Budget Alert: $spentPercent% Spent"
        val message = "You have spent $spentPercent% of received money. Remaining balance: ${MoneyUtils.formatPkr(remainingPkr)}."
        val pendingIntent = buildPendingIntent(
            context = context,
            requestCode = ID_BUDGET_80_WARNING,
            targetIntent = Intent(context, DashboardActivity::class.java),
            includeDashboardParent = false
        )
        postNotification(context, ID_BUDGET_80_WARNING, title, message, pendingIntent)
    }

    fun showMonthlyReminderNotification(context: Context) {
        val title = "Monthly GharKharch Reminder"
        val message = "Tap to record this month's household expenses and keep your family budget up to date."
        val pendingIntent = buildPendingIntent(
            context = context,
            requestCode = ID_MONTHLY_REMINDER,
            targetIntent = Intent(context, AddExpenseActivity::class.java),
            includeDashboardParent = true
        )
        postNotification(context, ID_MONTHLY_REMINDER, title, message, pendingIntent)
    }

    /**
     * Schedules a periodic monthly reminder using WorkManager (runs every 30 days).
     */
    fun scheduleMonthlyReminder(context: Context) {
        val request = PeriodicWorkRequestBuilder<MonthlyReminderWorker>(30, TimeUnit.DAYS)
            .setInitialDelay(30, TimeUnit.DAYS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            MONTHLY_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Enqueues a one-time WorkManager task right away so the monthly reminder can be tested easily.
     */
    fun triggerTestMonthlyReminderNow(context: Context) {
        val testRequest = OneTimeWorkRequestBuilder<MonthlyReminderWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueue(testRequest)
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        targetIntent: Intent,
        includeDashboardParent: Boolean
    ): PendingIntent? {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (includeDashboardParent) {
            TaskStackBuilder.create(context)
                .addNextIntent(Intent(context, DashboardActivity::class.java))
                .addNextIntent(targetIntent)
                .getPendingIntent(requestCode, flags)
        } else {
            PendingIntent.getActivity(context, requestCode, targetIntent, flags)
        }
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        pendingIntent: PendingIntent?
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannel(context)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent)
        }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
}
