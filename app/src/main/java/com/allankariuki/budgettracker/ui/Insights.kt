package com.allankariuki.budgettracker.ui

import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.components.Slice
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Aggregations used by the screens. Transaction fees are reported under [Category.FEES]. */
object Insights {

    fun inRange(txs: List<Transaction>, from: Long, to: Long) = txs.filter { it.timestamp in from until to }

    fun spent(txs: List<Transaction>) = txs.filter { it.direction == Direction.OUT }.sumOf { it.amount + it.fee }
    fun earned(txs: List<Transaction>) = txs.filter { it.direction == Direction.IN }.sumOf { it.amount }

    fun byCategory(txs: List<Transaction>): List<Slice> {
        val map = mutableMapOf<Category, Double>()
        txs.filter { it.direction == Direction.OUT }.forEach { t ->
            map.merge(t.category, t.amount, Double::plus)
            if (t.fee > 0) map.merge(Category.FEES, t.fee, Double::plus)
        }
        return map.entries.map { Slice(it.key, it.value) }.sortedByDescending { it.value }
    }

    fun topCounterparties(txs: List<Transaction>, n: Int = 5): List<Pair<String, Double>> =
        txs.filter { it.direction == Direction.OUT }
            .groupBy { it.counterparty }
            .map { (k, v) -> k to v.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(n)

    /** Spending for each of the last 7 days, oldest first, plus short weekday labels. */
    fun last7Days(txs: List<Transaction>): Pair<List<Double>, List<String>> {
        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        val today = dayKey(System.currentTimeMillis())
        val days = (6 downTo 0).map { back ->
            Calendar.getInstance().apply { timeInMillis = today; add(Calendar.DAY_OF_YEAR, -back) }.timeInMillis
        }
        val values = days.map { d ->
            val end = Calendar.getInstance().apply { timeInMillis = d; add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            spent(inRange(txs, d, end))
        }
        return values to days.map { fmt.format(Date(it)).take(3) }
    }

    fun latestBalance(txs: List<Transaction>): Double? = txs.firstOrNull { it.balanceAfter != null }?.balanceAfter
}
