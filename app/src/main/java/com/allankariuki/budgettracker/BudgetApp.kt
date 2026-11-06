package com.allankariuki.budgettracker

import android.app.Application
import com.allankariuki.budgettracker.data.LedgerRepository
import com.allankariuki.budgettracker.data.LedgerStore
import com.allankariuki.budgettracker.reconcile.Notifications
import com.allankariuki.budgettracker.reconcile.ReconcileWorker
import java.io.File

class BudgetApp : Application() {

    lateinit var repository: LedgerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LedgerRepository(LedgerStore(File(filesDir, "ledger.json")))
        Notifications.createChannels(this)
        ReconcileWorker.schedule(this)
    }
}
