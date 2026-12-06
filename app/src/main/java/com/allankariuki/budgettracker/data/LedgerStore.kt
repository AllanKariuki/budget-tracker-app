package com.allankariuki.budgettracker.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Serialises the ledger to a private JSON file so the in-memory state survives restarts.
 * This is the seam to replace with a remote sync later.
 */
class LedgerStore(private val file: File) {

    data class Snapshot(
        val transactions: List<Transaction> = emptyList(),
        val learnedRules: Map<String, Category> = emptyMap(),
        val monthlyBudget: Double = 0.0,
        val lastInboxImport: Long = 0L,
        val hideAmounts: Boolean = false,
        val ziidiBalance: Double? = null,
        val ziidiBalanceAt: Long = 0L,
    )

    fun load(): Snapshot {
        if (!file.exists()) return Snapshot()
        return runCatching {
            val root = JSONObject(file.readText())
            val txs = root.optJSONArray("transactions") ?: JSONArray()
            val rules = root.optJSONObject("rules") ?: JSONObject()
            Snapshot(
                transactions = (0 until txs.length()).mapNotNull { runCatching { txs.getJSONObject(it).toTx() }.getOrNull() },
                learnedRules = rules.keys().asSequence()
                    .mapNotNull { k -> runCatching { k to Category.valueOf(rules.getString(k)) }.getOrNull() }
                    .toMap(),
                monthlyBudget = root.optDouble("monthlyBudget", 0.0),
                lastInboxImport = root.optLong("lastInboxImport", 0L),
                hideAmounts = root.optBoolean("hideAmounts", false),
                ziidiBalance = if (root.has("ziidiBalance") && !root.isNull("ziidiBalance")) root.getDouble("ziidiBalance") else null,
                ziidiBalanceAt = root.optLong("ziidiBalanceAt", 0L),
            )
        }.getOrElse { Snapshot() }
    }

    fun save(s: Snapshot) {
        val root = JSONObject()
            .put("version", 1)
            .put("transactions", JSONArray().apply { s.transactions.forEach { put(it.toJson()) } })
            .put("rules", JSONObject().apply { s.learnedRules.forEach { (k, v) -> put(k, v.name) } })
            .put("monthlyBudget", s.monthlyBudget)
            .put("lastInboxImport", s.lastInboxImport)
            .put("hideAmounts", s.hideAmounts)
            .put("ziidiBalance", s.ziidiBalance)
            .put("ziidiBalanceAt", s.ziidiBalanceAt)
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(root.toString())
        tmp.renameTo(file)
    }

    private fun Transaction.toJson() = JSONObject()
        .put("id", id)
        .put("reference", reference)
        .put("amount", amount)
        .put("fee", fee)
        .put("direction", direction.name)
        .put("channel", channel.name)
        .put("counterparty", counterparty)
        .put("account", account)
        .put("balanceAfter", balanceAfter)
        .put("category", category.name)
        .put("confidence", confidence.toDouble())
        .put("needsReview", needsReview)
        .put("source", source.name)
        .put("timestamp", timestamp)
        .put("sender", sender)
        .put("rawMessage", rawMessage)
        .put("note", note)

    private fun JSONObject.toTx() = Transaction(
        id = getString("id"),
        reference = optStringOrNull("reference"),
        amount = getDouble("amount"),
        fee = optDouble("fee", 0.0),
        direction = Direction.valueOf(getString("direction")),
        channel = Channel.valueOf(getString("channel")),
        counterparty = getString("counterparty"),
        account = optStringOrNull("account"),
        balanceAfter = if (has("balanceAfter") && !isNull("balanceAfter")) getDouble("balanceAfter") else null,
        category = Category.valueOf(getString("category")),
        confidence = optDouble("confidence", 1.0).toFloat(),
        needsReview = optBoolean("needsReview", false),
        source = Source.valueOf(getString("source")),
        timestamp = getLong("timestamp"),
        sender = optString("sender", ""),
        rawMessage = optString("rawMessage", ""),
        note = optStringOrNull("note"),
    )

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) getString(key) else null
}
