package com.allankariuki.budgettracker.export

import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Channel
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Source
import com.allankariuki.budgettracker.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExportTest {

    private fun tx(who: String = "SHOP", ts: Long = 1_000_000L, bal: Double? = 10.0, note: String? = null, amt: Double = 5.0) = Transaction(
        id = "i$ts", reference = "R$ts", amount = amt, direction = Direction.OUT, channel = Channel.BUY_GOODS,
        counterparty = who, balanceAfter = bal, category = Category.FOOD, confidence = 1f, needsReview = false,
        source = Source.MPESA, timestamp = ts, sender = "MPESA", rawMessage = "", note = note,
    )

    private fun lines(txs: List<Transaction>) = CsvExport.build(txs).removePrefix("\uFEFF").split("\r\n")

    @Test fun header() {
        assertEquals("Date,Reference,Counterparty,Category,Type,Amount,Fee,Balance,Source,Note", lines(emptyList())[0])
    }

    @Test fun quotesCommaAndQuote() {
        assertTrue(lines(listOf(tx(who = "A, \"B\"")))[1].contains(",\"A, \"\"B\"\"\","))
    }

    @Test fun formulaPrefixed() {
        assertTrue(lines(listOf(tx(note = "=1+1")))[1].endsWith(",'=1+1"))
    }

    @Test fun nullBalanceEmpty() {
        assertTrue(lines(listOf(tx(bal = null)))[1].contains(",5.00,0.00,,MPESA,"))
    }

    @Test fun oldestFirst() {
        val l = lines(listOf(tx("NEW", 2_000_000_000L), tx("OLD", 1_000_000L)))
        assertTrue(l[1].contains("OLD") && l[2].contains("NEW"))
    }

    @Test fun keepsPrecision() {
        assertTrue(lines(listOf(tx(amt = 1.999)))[1].contains(",Out,1.999,"))
        assertTrue(lines(listOf(tx(amt = 1500.0)))[1].contains(",Out,1500.00,"))
    }
}
