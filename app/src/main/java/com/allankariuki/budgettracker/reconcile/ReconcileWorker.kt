package com.allankariuki.budgettracker.reconcile

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.allankariuki.budgettracker.BudgetApp
import com.allankariuki.budgettracker.sms.InboxImporter
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Runs once a day in the evening: sweeps the inbox for anything missed, then nudges the user. */
class ReconcileWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as BudgetApp).repository
        runCatching { InboxImporter.import(applicationContext, repo) }
        Notifications.showReconcile(applicationContext, repo.pendingReview)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "eod-reconcile"
        const val REMINDER_HOUR = 20 // 8 PM

        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val next = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
            }
            val request = PeriodicWorkRequestBuilder<ReconcileWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(next.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
