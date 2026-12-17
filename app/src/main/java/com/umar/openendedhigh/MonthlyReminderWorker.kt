package com.umar.openendedhigh

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/**
 * WorkManager Worker that shows the monthly reminder notification to record household spending.
 */
class MonthlyReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        NotificationHelper.createNotificationChannel(applicationContext)
        NotificationHelper.showMonthlyReminderNotification(applicationContext)
        return Result.success()
    }
}
