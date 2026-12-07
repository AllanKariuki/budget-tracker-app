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

    fun latestBalance(txs: List<Transaction>): Double? = txs.firstOrNull { it.balanceAfter != null }?.balanceAfter
}

enum class ChartRange(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month"), YEAR("Year"), CUSTOM("Custom") }

/** Bar chart data: one value per bucket; [to] is exclusive, [highlight] is the bucket containing now (or -1). */
data class Series(val values: List<Double>, val labels: List<String>, val highlight: Int, val title: String, val from: Long, val to: Long)

fun Insights.series(
    txs: List<Transaction>, range: ChartRange, offset: Int, customFrom: Long = 0, customTo: Long = 0, now: Long = System.currentTimeMillis(),
): Series {
    fun cal(t: Long) = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY; timeInMillis = t }
    fun fmt(p: String, t: Long) = SimpleDateFormat(p, Locale.getDefault()).format(Date(t))
    fun step(t: Long, field: Int, n: Int) = cal(t).apply { add(field, n) }.timeInMillis
    val today = dayKey(now)
    val bounds: List<Long>
    val labels: List<String>
    val title: String
    when (range) {
        ChartRange.DAY -> {
            val d = step(today, Calendar.DAY_OF_YEAR, offset)
            val next = step(d, Calendar.DAY_OF_YEAR, 1)
            bounds = generateSequence(d) { step(it, Calendar.HOUR_OF_DAY, 1) }.takeWhile { it < next }.toList() + next // 23/24/25 buckets across DST
            val seen = mutableSetOf<Int>()
            labels = (0 until bounds.size - 1).map {
                val h = cal(bounds[it]).get(Calendar.HOUR_OF_DAY)
                if (seen.add(h)) mapOf(0 to "12a", 6 to "6a", 12 to "12p", 18 to "6p")[h] ?: "" else ""
            }
            title = when (offset) { 0 -> "Today"; -1 -> "Yesterday"; else -> fmt("EEE, d MMM", d) }
        }
        ChartRange.WEEK -> {
            val mon = cal(today).apply { add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7)); add(Calendar.WEEK_OF_YEAR, offset) }.timeInMillis
            bounds = (0..7).map { step(mon, Calendar.DAY_OF_YEAR, it) }
            labels = (0 until 7).map { fmt("EEE", bounds[it]).take(3) }
            title = when (offset) { 0 -> "This week"; -1 -> "Last week"; else -> "${fmt("d MMM", mon)} – ${fmt("d MMM", bounds[6])}" }
        }
        ChartRange.MONTH -> {
            val m = cal(today).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) }
            val n = m.getActualMaximum(Calendar.DAY_OF_MONTH)
            bounds = (0..n).map { step(m.timeInMillis, Calendar.DAY_OF_YEAR, it) }
            labels = (1..n).map { if (it in listOf(1, 8, 15, 22, 29)) "$it" else "" }
            title = fmt("MMMM yyyy", m.timeInMillis)
        }
        ChartRange.YEAR -> {
            val y = cal(today).apply { set(Calendar.MONTH, 0); set(Calendar.DAY_OF_MONTH, 1); add(Calendar.YEAR, offset) }.timeInMillis
            bounds = (0..12).map { step(y, Calendar.MONTH, it) }
            labels = (0 until 12).map { fmt("MMM", bounds[it]).take(1) }
            title = fmt("yyyy", y)
        }
        ChartRange.CUSTOM -> {
            val from = dayKey(customFrom)
            val last = maxOf(dayKey(customTo), from)
            val end = step(last, Calendar.DAY_OF_YEAR, 1)
            val days = generateSequence(from) { step(it, Calendar.DAY_OF_YEAR, 1) }.take(32).takeWhile { it < end }.toList()
            val f = cal(from); val l = cal(last)
            val months = (l.get(Calendar.YEAR) - f.get(Calendar.YEAR)) * 12 + l.get(Calendar.MONTH) - f.get(Calendar.MONTH) + 1
            if (days.size <= 31) {
                bounds = days + end
                labels = days.indices.map { if (it % 7 == 0) fmt("d", days[it]) else "" }
            } else if (months <= 24) {
                val first = cal(from).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
                val starts = generateSequence(step(first, Calendar.MONTH, 1)) { step(it, Calendar.MONTH, 1) }.takeWhile { it < end }.toList()
                bounds = listOf(from) + starts + end
                labels = (0 until bounds.size - 1).map { fmt("MMM", bounds[it]).take(1) }
            } else {
                val jan = cal(from).apply { set(Calendar.MONTH, 0); set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
                val starts = generateSequence(step(jan, Calendar.YEAR, 1)) { step(it, Calendar.YEAR, 1) }.takeWhile { it < end }.toList()
                bounds = listOf(from) + starts + end
                labels = (0 until bounds.size - 1).map { "'" + fmt("yy", bounds[it]) }
            }
            title = "${fmt("d MMM", from)} – ${fmt("d MMM yyyy", last)}"
        }
    }
    val sums = DoubleArray(bounds.size - 1)
    for (t in txs) {
        if (t.direction != Direction.OUT || t.timestamp < bounds.first() || t.timestamp >= bounds.last()) continue
        val i = bounds.binarySearch(t.timestamp).let { if (it >= 0) it else -it - 2 }
        sums[i] += t.amount + t.fee
    }
    val values = sums.toList()
    val hi = if (now >= bounds.first() && now < bounds.last()) bounds.indexOfLast { it <= now } else -1
    return Series(values, labels, hi, title, bounds.first(), bounds.last())
}
