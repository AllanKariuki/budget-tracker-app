package com.allankariuki.budgettracker.export

import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Builds an Excel-friendly CSV (UTF-8 BOM, RFC 4180 quoting, formula-injection guard). */
object CsvExport {
    private const val HEADER = "Date,Reference,Counterparty,Category,Type,Amount,Fee,Balance,Source,Note"

    private fun field(s: String) =
        if (s.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    /** Text typed by users/senders: neutralise leading formula characters. */
    private fun text(s: String?): String {
        val v = s.orEmpty()
        return field(if (v.isNotEmpty() && v[0] in "=+-@\t") "'$v" else v)
    }

    private fun num(d: Double) = BigDecimal.valueOf(d).let { it.setScale(maxOf(2, it.stripTrailingZeros().scale())) }.toPlainString()

    fun build(txs: List<Transaction>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return buildString {
            append('\uFEFF').append(HEADER).append("\r\n")
            txs.sortedBy { it.timestamp }.forEach { t ->
                listOf(
                    fmt.format(Date(t.timestamp)), text(t.reference), text(t.counterparty), field(t.category.label),
                    if (t.direction == Direction.IN) "In" else "Out", num(t.amount), num(t.fee),
                    t.balanceAfter?.let(::num).orEmpty(), t.source.name, text(t.note),
                ).joinTo(this, ",")
                append("\r\n")
            }
        }
    }
}
