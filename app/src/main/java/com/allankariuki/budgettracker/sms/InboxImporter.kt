package com.allankariuki.budgettracker.sms

import android.content.Context
import android.provider.Telephony
import com.allankariuki.budgettracker.data.LedgerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Back-fills history from the SMS inbox on first run (and catches anything missed while closed). */
object InboxImporter {

    private val HISTORY_WINDOW = TimeUnit.DAYS.toMillis(60)

    suspend fun import(context: Context, repo: LedgerRepository): Int = withContext(Dispatchers.IO) {
        val last = repo.state.value.lastInboxImport
        val since = if (last > 0) last - TimeUnit.HOURS.toMillis(1) else System.currentTimeMillis() - HISTORY_WINDOW
        var added = 0
        val cursor = runCatching {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(since.toString()),
                "${Telephony.Sms.DATE} ASC",
            )
        }.getOrNull() ?: return@withContext 0
        cursor.use { c ->
            val addr = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val body = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val date = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            while (c.moveToNext()) {
                if (repo.ingestSms(c.getString(addr).orEmpty(), c.getString(body).orEmpty(), c.getLong(date), persist = false) != null) added++
            }
        }
        repo.markInboxImported(System.currentTimeMillis())
        added
    }
}
