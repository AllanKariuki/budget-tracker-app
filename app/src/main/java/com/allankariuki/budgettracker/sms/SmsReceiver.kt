package com.allankariuki.budgettracker.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.allankariuki.budgettracker.BudgetApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Captures transaction SMS the moment they arrive. Multipart messages are stitched together. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val repo = (context.applicationContext as BudgetApp).repository
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                parts.groupBy { it.originatingAddress.orEmpty() }.forEach { (sender, msgs) ->
                    val body = msgs.joinToString("") { it.messageBody.orEmpty() }
                    val ts = msgs.minOf { it.timestampMillis }.takeIf { it > 0 } ?: System.currentTimeMillis()
                    repo.ingestSms(sender, body, ts, persist = false)
                }
                repo.flush()
            } finally {
                pending.finish()
            }
        }
    }
}
