package com.allankariuki.budgettracker.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val whole = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }
private val cents = NumberFormat.getNumberInstance(Locale.US).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }

fun formatKsh(amount: Double, showCents: Boolean = false): String {
    val f = if (showCents || amount % 1.0 != 0.0) cents else whole
    return "KSh ${f.format(amount)}"
}

fun formatCompact(amount: Double): String = when {
    amount >= 1_000_000 -> String.format(Locale.US, "%.1fM", amount / 1_000_000)
    amount >= 1_000 -> String.format(Locale.US, "%.1fK", amount / 1_000).replace(".0K", "K")
    else -> whole.format(amount)
}

fun formatTime(ts: Long): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ts))

fun formatDayHeader(ts: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ts }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    fun Calendar.sameDay(o: Calendar) = get(Calendar.YEAR) == o.get(Calendar.YEAR) && get(Calendar.DAY_OF_YEAR) == o.get(Calendar.DAY_OF_YEAR)
    return when {
        c.sameDay(today) -> "Today"
        c.sameDay(yesterday) -> "Yesterday"
        else -> SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(ts))
    }
}

fun dayKey(ts: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ts
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun monthStart(offset: Int = 0): Long = Calendar.getInstance().apply {
    add(Calendar.MONTH, offset)
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun monthLabel(offset: Int): String = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(monthStart(offset)))
