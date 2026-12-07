package com.allankariuki.budgettracker.ui

import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Channel
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Source
import com.allankariuki.budgettracker.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class InsightsSeriesTest {

    private fun at(y: Int, m: Int, d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, 0) }.timeInMillis

    // Wednesday 2026-12-09
    private val now = at(2026, 12, 9)

    private fun tx(ts: Long, amount: Double = 100.0) = Transaction(
        id = "i$ts", reference = "R$ts", amount = amount, direction = Direction.OUT, channel = Channel.BUY_GOODS,
        counterparty = "SHOP", balanceAfter = null, category = Category.FOOD, confidence = 1f, needsReview = false,
        source = Source.MPESA, timestamp = ts, sender = "MPESA", rawMessage = "",
    )

    @Test fun weekStartsMondayAndBucketsTx() {
        val s = Insights.series(listOf(tx(at(2026, 12, 9))), ChartRange.WEEK, 0, now = now)
        assertEquals(7, s.values.size)
        assertEquals(at(2026, 12, 7, 0), s.from)
        assertEquals(100.0, s.values[2], 0.0)
        assertEquals(100.0, s.values.sum(), 0.0)
        assertEquals(2, s.highlight)
    }

    @Test fun monthBucketsMatchDaysInMonth() {
        assertEquals(28, Insights.series(emptyList(), ChartRange.MONTH, -10, now = now).values.size)
        assertEquals(31, Insights.series(emptyList(), ChartRange.MONTH, 0, now = now).values.size)
    }

    @Test fun yearHighlight() {
        val s = Insights.series(emptyList(), ChartRange.YEAR, 0, now = now)
        assertEquals(12, s.values.size)
        assertEquals(11, s.highlight)
        assertEquals(-1, Insights.series(emptyList(), ChartRange.YEAR, -1, now = now).highlight)
    }

    @Test fun dayHas24Buckets() {
        val s = Insights.series(listOf(tx(at(2026, 12, 9, 13))), ChartRange.DAY, 0, now = now)
        assertEquals(24, s.values.size)
        assertEquals(100.0, s.values[13], 0.0)
        assertEquals(12, s.highlight)
    }

    @Test fun customShortIsDailyLongIsMonthly() {
        assertEquals(10, Insights.series(emptyList(), ChartRange.CUSTOM, 0, at(2026, 12, 1), at(2026, 12, 10), now).values.size)
        val long = Insights.series(emptyList(), ChartRange.CUSTOM, 0, at(2026, 10, 1), at(2026, 12, 29), now)
        assertEquals(3, long.values.size)
        assertEquals(2, long.highlight)
    }
}
