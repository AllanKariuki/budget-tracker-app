package com.allankariuki.budgettracker.data

enum class Direction { IN, OUT }

/** How the money moved. Drives both parsing and the default category guess. */
enum class Channel {
    SEND_MONEY, PAYBILL, BUY_GOODS, WITHDRAW, DEPOSIT, AIRTIME, RECEIVED,
    LOAN_REPAYMENT, SAVINGS_DEPOSIT, SAVINGS_WITHDRAWAL, REVERSAL, BANK, CARD, MANUAL, OTHER
}

enum class Category(val label: String, val isIncome: Boolean = false) {
    FOOD("Food & Dining"),
    GROCERIES("Groceries"),
    TRANSPORT("Transport"),
    UTILITIES("Bills & Utilities"),
    AIRTIME_DATA("Airtime & Data"),
    RENT("Rent & Housing"),
    SHOPPING("Shopping"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health"),
    EDUCATION("Education"),
    FAMILY("Family & Friends"),
    CASH("Cash Withdrawal"),
    SAVINGS("Savings"),
    LOANS("Loans & Fuliza"),
    FEES("Fees & Charges"),
    SALARY("Salary", isIncome = true),
    BUSINESS("Business Income", isIncome = true),
    GIFTS_IN("Money Received", isIncome = true),
    REFUND("Refunds & Reversals", isIncome = true),
    OTHER("Other");

    companion object {
        val expense = entries.filter { !it.isIncome }
        val income = entries.filter { it.isIncome }
    }
}

enum class Source { MPESA, BANK, OTHER_SMS, MANUAL }

data class Transaction(
    val id: String,
    /** Provider reference, e.g. the M-Pesa code. Used for de-duplication. */
    val reference: String?,
    val amount: Double,
    val fee: Double = 0.0,
    val direction: Direction,
    val channel: Channel,
    val counterparty: String,
    val account: String? = null,
    val balanceAfter: Double? = null,
    val category: Category,
    /** 0..1 — how sure the categorizer is. Below the review threshold the user is asked. */
    val confidence: Float,
    val needsReview: Boolean,
    val source: Source,
    val timestamp: Long,
    val sender: String,
    val rawMessage: String,
    val note: String? = null,
)
