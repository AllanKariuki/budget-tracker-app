package com.allankariuki.budgettracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.allankariuki.budgettracker.BudgetApp
import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.LedgerStore
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.reconcile.Notifications
import com.allankariuki.budgettracker.sms.InboxImporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as BudgetApp).repository
    val ledger: StateFlow<LedgerStore.Snapshot> = repo.state

    private val _importing = MutableStateFlow(false)
    val importing = _importing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun importInbox() {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            val n = runCatching { InboxImporter.import(getApplication(), repo) }.getOrDefault(0)
            _importing.value = false
            if (n > 0) _message.value = "Imported $n transactions from your messages"
        }
    }

    fun resolve(tx: Transaction, category: Category, remember: Boolean) {
        val extra = repo.resolve(tx.id, category, remember)
        if (extra > 0) _message.value = "Also labelled $extra more from ${tx.counterparty}"
        if (repo.pendingReview.isEmpty()) Notifications.cancelReconcile(getApplication())
    }

    fun confirm(tx: Transaction) = resolve(tx, tx.category, remember = true)
    fun delete(tx: Transaction) = repo.delete(tx.id)
    fun setNote(tx: Transaction, note: String) = repo.setNote(tx.id, note)
    fun setBudget(amount: Double) = repo.setMonthlyBudget(amount)
    fun toggleHideAmounts() = repo.setHideAmounts(!ledger.value.hideAmounts)
    fun addManual(amount: Double, direction: Direction, category: Category, label: String) =
        repo.addManual(amount, direction, category, label, System.currentTimeMillis())

    fun consumeMessage() { _message.value = null }
}
