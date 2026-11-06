package com.allankariuki.budgettracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.allankariuki.budgettracker.reconcile.ReconcileWorker

/** Runs the end-of-day reconciliation immediately, for testing the notification. */
class DebugReconcileReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<ReconcileWorker>().build())
    }
}
