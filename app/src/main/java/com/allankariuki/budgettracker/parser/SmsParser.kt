package com.allankariuki.budgettracker.parser

import com.allankariuki.budgettracker.data.Channel
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Source

/** What could be read out of a message, before any categorisation. */
data class ParsedSms(
    val reference: String?,
    val amount: Double,
    val fee: Double,
    val direction: Direction,
    val channel: Channel,
    val counterparty: String,
    val account: String?,
    val balanceAfter: Double?,
    val source: Source,
    /** How confident the parser is that this really is a transaction it understood. */
    val parseConfidence: Float,
)

/**
 * Turns SMS text into a [ParsedSms]. Pure Kotlin so it can be unit tested without a device.
 * M-Pesa messages get dedicated patterns; everything else goes through a keyword heuristic.
 */
object SmsParser {

    private const val AMT = """([\d,]+(?:\.\d{1,2})?)"""
    private const val KSH = """(?:Ksh|KES|Kshs)\.?\s?"""
    private const val PHONE = """(?:\+?254|0)\d{9}"""
    private val IC = setOf(RegexOption.IGNORE_CASE)

    private val mpesaCode = Regex("""^\s*([A-Z0-9]{10})\s+Confirmed""")
    private val mpesaFee = Regex("""Transaction cost,?\s*$KSH$AMT""", IC)
    private val mpesaBalance = Regex("""M-?PESA balance is\s*$KSH$AMT""", IC)

    private val fulizaRepay = Regex("""$KSH$AMT from your M-?PESA has been used to (?:fully|partially) pay your outstanding Fuliza""", IC)
    private val savingsTo = Regex("""$KSH$AMT transferred to (M-?Shwari|Lock Savings|KCB M-?PESA)""", IC)
    private val savingsFrom = Regex("""$KSH$AMT transferred from (M-?Shwari|Lock Savings|KCB M-?PESA)""", IC)
    private val reversal = Regex("""revers(?:al|ed)[^.]*?$KSH$AMT|$KSH$AMT[^.]*?revers""", IC)
    private val received = Regex("""received\s*$KSH$AMT from (.+?)(?:\s+$PHONE)?\s+on \d""", IC)
    private val withdraw = Regex("""Withdraw\s*$KSH$AMT from (.+?)\s*New M-?PESA""", IC)
    private val withdrawAlt = Regex("""$KSH$AMT withdrawn from (.+?)\s+on \d""", IC)
    private val deposit = Regex("""Give\s*$KSH$AMT cash to (.+?)\s*New M-?PESA""", IC)
    private val airtime = Regex("""bought\s*$KSH$AMT of airtime""", IC)
    private val paybill = Regex("""$KSH$AMT sent to (.+?) for account (.+?) on \d""", IC)
    private val sendMoney = Regex("""$KSH$AMT sent to (.+?)(?:\s+($PHONE))?\s+on \d""", IC)
    private val buyGoods = Regex("""$KSH$AMT paid to (.+?)\.?\s+on \d""", IC)

    private val mpesaIgnore = listOf(
        "failed", "insufficient", "your m-pesa balance was", "fuliza m-pesa amount is",
        "wrong pin", "you have entered", "cancelled",
    )

    // ---- generic (banks, Airtel Money, cards) ----
    private val anyAmount = Regex("""(?:$KSH|USD\s?|\$\s?)$AMT""", IC)
    private val genericBalance = Regex("""(?:avail(?:able)?\.?\s*bal(?:ance)?|a/c bal(?:ance)?|bal(?:ance)?)\s*(?:is|:)?\s*$KSH$AMT""", IC)
    private val genericRef = Regex("""(?:Ref(?:erence)?|Txn|Trans(?:action)?\s?ID|TID)[\s:.#]*(?:no\.?)?\s*([A-Z0-9]{6,})""", IC)
    private val genericCounterparty = Regex("""\b(?:at|to|from)\s+([A-Za-z][A-Za-z0-9 &'.\-]{1,40}?)(?=\s+(?:on|ref|via|at|for)\b|[.,;]|\s*$)""", IC)

    private val outWords = listOf("debited", "debit of", "spent", "paid", "payment of", "purchase", "withdrawn", "withdrawal", "sent", "transferred to", "charged")
    private val inWords = listOf("credited", "credit of", "received", "deposited", "deposit of", "refund", "reversed")
    private val spamWords = listOf(
        "otp", "verification code", "one time", "one-time", "do not share", "password", "pin is",
        "offer", "win ", "promo", "dial *", "bonga", "congratulations", "loan limit", "qualify",
    )
    private val bankSenders = listOf("EQUITY", "KCB", "COOP", "CO-OP", "NCBA", "ABSA", "STANBIC", "DTB", "I&M", "IMBANK", "FAMILY", "STANCHART", "SCB", "BANK", "SIDIAN", "GTBANK", "PRIME", "HFC")

    // shortcut: matched against the common "Ziidi ... balance ... Ksh" wordings, extend when a new format shows up.
    private val ziidiBalance = Regex("""Ziidi(?: (?:MMF|Money Market Fund|account|fund)){0,2}\s+bal(?:ance)?\.?\s*(?:is|of|:)?\s*$KSH$AMT|balance\s+(?:in|on|of|for)\s+(?:your\s+)?Ziidi[^.]{0,40}?$KSH$AMT""", IC)

    /** The Ziidi money-market balance a message reports, if any. Separate from [parse]: balance-only messages are not transactions. */
    fun ziidiBalance(sender: String, body: String): Double? {
        val s = sender.replace("-", "").replace(" ", "")
        if (!s.contains("MPESA", ignoreCase = true) && !s.contains("ZIIDI", ignoreCase = true)) return null
        val m = ziidiBalance.find(body.replace(Regex("""\s+"""), " ")) ?: return null
        return m.groupValues[1].ifEmpty { m.groupValues[2] }.toAmount()
    }

    fun parse(sender: String, body: String): ParsedSms? {
        val text = body.replace(Regex("""\s+"""), " ").trim()
        if (text.isEmpty()) return null
        val isMpesa = sender.replace("-", "").contains("MPESA", ignoreCase = true) || mpesaCode.containsMatchIn(text)
        return if (isMpesa) parseMpesa(text) ?: parseGeneric(sender, text) else parseGeneric(sender, text)
    }

    private fun parseMpesa(text: String): ParsedSms? {
        val lower = text.lowercase()
        if (mpesaIgnore.any { lower.contains(it) } && fulizaRepay.find(text) == null) return null

        val code = mpesaCode.find(text)?.groupValues?.get(1)
        val fee = mpesaFee.find(text)?.groupValues?.get(1)?.toAmount() ?: 0.0
        val balance = mpesaBalance.find(text)?.groupValues?.get(1)?.toAmount()

        fun build(amount: String, dir: Direction, ch: Channel, who: String, account: String? = null, conf: Float = 0.95f) =
            ParsedSms(code, amount.toAmount(), fee, dir, ch, who.cleanName(), account?.trim(), balance, Source.MPESA, conf)

        fulizaRepay.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.LOAN_REPAYMENT, "Fuliza M-PESA") }
        savingsTo.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.SAVINGS_DEPOSIT, it.groupValues[2]) }
        savingsFrom.find(text)?.let { return build(it.groupValues[1], Direction.IN, Channel.SAVINGS_WITHDRAWAL, it.groupValues[2]) }
        reversal.find(text)?.let {
            val amt = it.groupValues[1].ifEmpty { it.groupValues[2] }
            return build(amt, Direction.IN, Channel.REVERSAL, "M-PESA Reversal")
        }
        received.find(text)?.let { return build(it.groupValues[1], Direction.IN, Channel.RECEIVED, it.groupValues[2]) }
        withdraw.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.WITHDRAW, it.groupValues[2].substringAfter(" - ")) }
        withdrawAlt.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.WITHDRAW, it.groupValues[2].substringAfter(" - ")) }
        deposit.find(text)?.let { return build(it.groupValues[1], Direction.IN, Channel.DEPOSIT, it.groupValues[2].substringAfter(" - ")) }
        airtime.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.AIRTIME, "Safaricom Airtime") }
        paybill.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.PAYBILL, it.groupValues[2], it.groupValues[3]) }
        sendMoney.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.SEND_MONEY, it.groupValues[2], it.groupValues[3].ifEmpty { null }) }
        buyGoods.find(text)?.let { return build(it.groupValues[1], Direction.OUT, Channel.BUY_GOODS, it.groupValues[2]) }
        return null
    }

    private fun parseGeneric(sender: String, text: String): ParsedSms? {
        val lower = text.lowercase()
        if (spamWords.any { lower.contains(it) }) return null

        // Strip the balance phrase first so it is not mistaken for the transaction amount.
        val balanceMatch = genericBalance.find(text)
        val withoutBalance = balanceMatch?.let { text.removeRange(it.range) } ?: text
        val amount = anyAmount.find(withoutBalance)?.groupValues?.get(1)?.toAmount() ?: return null
        if (amount <= 0.0) return null

        val outIdx = outWords.mapNotNull { w -> lower.indexOf(w).takeIf { it >= 0 } }.minOrNull()
        val inIdx = inWords.mapNotNull { w -> lower.indexOf(w).takeIf { it >= 0 } }.minOrNull()
        val direction = when {
            outIdx == null && inIdx == null -> return null
            inIdx == null -> Direction.OUT
            outIdx == null -> Direction.IN
            else -> if (outIdx <= inIdx) Direction.OUT else Direction.IN
        }

        val upperSender = sender.uppercase()
        val source = if (bankSenders.any { upperSender.contains(it) }) Source.BANK else Source.OTHER_SMS
        val counterparty = genericCounterparty.findAll(withoutBalance)
            .map { it.groupValues[1].cleanName() }
            .firstOrNull { it.length >= 2 && !it.equals("your", true) && !it.startsWith("your ", true) && !it.contains("account", true) }
            ?: sender.ifBlank { "Unknown" }

        return ParsedSms(
            reference = genericRef.find(text)?.groupValues?.get(1),
            amount = amount,
            fee = 0.0,
            direction = direction,
            channel = if (lower.contains("card")) Channel.CARD else Channel.BANK,
            counterparty = counterparty,
            account = null,
            balanceAfter = balanceMatch?.groupValues?.get(1)?.toAmount(),
            source = source,
            parseConfidence = 0.6f,
        )
    }

    private fun String.toAmount(): Double = replace(",", "").trimEnd('.').toDoubleOrNull() ?: 0.0

    private fun String.cleanName(): String =
        trim().trimEnd('.', ',').replace(Regex("""\s+"""), " ")
}
