package com.allankariuki.budgettracker.reconcile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.allankariuki.budgettracker.MainActivity
import com.allankariuki.budgettracker.R
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.formatKsh

object Notifications {
    const val CHANNEL_RECONCILE = "reconcile"
    const val EXTRA_OPEN = "open"
    const val OPEN_REVIEW = "review"
    private const val ID_RECONCILE = 1001

    fun createChannels(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_RECONCILE, "End-of-day review", NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Asks you to label transactions the app wasn't sure about" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun showReconcile(context: Context, pending: List<Transaction>) {
        if (pending.isEmpty()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN, OPEN_REVIEW)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (pending.size == 1) "1 transaction needs a label" else "${pending.size} transactions need a label"
        val inbox = NotificationCompat.InboxStyle().also { style ->
            pending.take(5).forEach { style.addLine("${formatKsh(it.amount)} · ${it.counterparty}") }
            if (pending.size > 5) style.setSummaryText("+${pending.size - 5} more")
        }
        val n = NotificationCompat.Builder(context, CHANNEL_RECONCILE)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText("Take a minute to reconcile today's spending")
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, "Review now", open)
            .build()
        NotificationManagerCompat.from(context).notify(ID_RECONCILE, n)
    }

    fun cancelReconcile(context: Context) = NotificationManagerCompat.from(context).cancel(ID_RECONCILE)
}
