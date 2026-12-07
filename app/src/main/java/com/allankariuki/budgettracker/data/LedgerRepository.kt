package com.allankariuki.budgettracker.data

import com.allankariuki.budgettracker.parser.Categorizer
import com.allankariuki.budgettracker.parser.SmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Single source of truth. Lives in memory as a [StateFlow]; every change is written through
 * to [LedgerStore] in the background.
 */
class LedgerRepository(private val store: LedgerStore) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveLock = Mutex()
    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<LedgerStore.Snapshot> = _state.asStateFlow()

    val pendingReview: List<Transaction> get() = _state.value.transactions.filter { it.needsReview }

    /** Parses and records a message. Returns the new transaction, or null if ignored/duplicate. */
    fun ingestSms(sender: String, body: String, timestamp: Long, persist: Boolean = true): Transaction? {
        SmsParser.ziidiBalance(sender, body)?.let { bal ->
            // Inbox import replays old messages, so only a newer message may overwrite the balance.
            if (timestamp > _state.value.ziidiBalanceAt) {
                _state.update { s -> if (timestamp > s.ziidiBalanceAt) s.copy(ziidiBalance = bal, ziidiBalanceAt = timestamp) else s }
                if (persist) persist()
            }
        }
        val parsed = SmsParser.parse(sender, body) ?: return null
        var added: Transaction? = null
        _state.update { s ->
            added = null
            val dup = s.transactions.any { t ->
                (parsed.reference != null && t.reference == parsed.reference) ||
                    (t.rawMessage == body && t.timestamp == timestamp)
            }
            if (dup) return@update s
            val guess = Categorizer.categorize(parsed, s.learnedRules)
            val tx = Transaction(
                id = UUID.randomUUID().toString(),
                reference = parsed.reference,
                amount = parsed.amount,
                fee = parsed.fee,
                direction = parsed.direction,
                channel = parsed.channel,
                counterparty = parsed.counterparty,
                account = parsed.account,
                balanceAfter = parsed.balanceAfter,
                category = guess.category,
                confidence = guess.confidence,
                needsReview = guess.confidence < Categorizer.REVIEW_THRESHOLD,
                source = parsed.source,
                timestamp = timestamp,
                sender = sender,
                rawMessage = body,
            )
            added = tx
            s.copy(transactions = (s.transactions + tx).sortedByDescending { it.timestamp })
        }
        if (added != null && persist) persist()
        return added
    }

    fun markInboxImported(at: Long) {
        _state.update { it.copy(lastInboxImport = at) }
        persist()
    }

    /**
     * User confirmed a category. Teaches the categorizer and clears any other pending
     * transactions with the same counterparty, so one answer resolves the whole group.
     */
    fun resolve(id: String, category: Category, remember: Boolean = true): Int {
        var autoResolved = 0
        _state.update { s ->
            autoResolved = 0
            val tx = s.transactions.firstOrNull { it.id == id } ?: return@update s
            val k = Categorizer.key(tx.counterparty)
            val rules = if (remember) s.learnedRules + (k to category) else s.learnedRules
            s.copy(
                learnedRules = rules,
                transactions = s.transactions.map { t ->
                    when {
                        t.id == id -> t.copy(category = category, needsReview = false, confidence = 1f)
                        remember && t.needsReview && Categorizer.key(t.counterparty) == k &&
                            category.isIncome == (t.direction == Direction.IN) -> {
                            autoResolved++
                            t.copy(category = category, needsReview = false, confidence = 0.97f)
                        }
                        else -> t
                    }
                },
            )
        }
        persist()
        return autoResolved
    }

    fun confirmGuess(id: String) {
        val tx = _state.value.transactions.firstOrNull { it.id == id } ?: return
        resolve(id, tx.category)
    }

    fun setNote(id: String, note: String?) {
        _state.update { s -> s.copy(transactions = s.transactions.map { if (it.id == id) it.copy(note = note?.ifBlank { null }) else it }) }
        persist()
    }

    fun delete(id: String) {
        _state.update { s -> s.copy(transactions = s.transactions.filterNot { it.id == id }) }
        persist()
    }

    fun addManual(amount: Double, direction: Direction, category: Category, counterparty: String, timestamp: Long) {
        val tx = Transaction(
            id = UUID.randomUUID().toString(), reference = null, amount = amount, direction = direction,
            channel = Channel.MANUAL, counterparty = counterparty.ifBlank { category.label }, category = category,
            confidence = 1f, needsReview = false, source = Source.MANUAL, timestamp = timestamp,
            sender = "Manual", rawMessage = "",
        )
        _state.update { s -> s.copy(transactions = (s.transactions + tx).sortedByDescending { it.timestamp }) }
        persist()
    }

    fun setMonthlyBudget(amount: Double) {
        _state.update { it.copy(monthlyBudget = amount.coerceAtLeast(0.0)) }
        persist()
    }

    fun setHideAmounts(hide: Boolean) {
        _state.update { it.copy(hideAmounts = hide) }
        persist()
    }

    /** Writes the current state now; used where the process may die right after. */
    suspend fun flush() = saveLock.withLock { store.save(_state.value) }

    fun persist() {
        scope.launch {
            saveLock.withLock { store.save(_state.value) }
        }
    }
}
