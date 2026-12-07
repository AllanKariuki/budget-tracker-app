package com.allankariuki.budgettracker.parser

import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Channel
import com.allankariuki.budgettracker.data.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {

    private fun mpesa(body: String) = SmsParser.parse("MPESA", body)!!

    @Test fun sendMoneyToPerson() {
        val p = mpesa("TK21ABC3DE Confirmed. Ksh1,500.00 sent to JOHN DOE 0712345678 on 2/11/26 at 10:15 AM. New M-PESA balance is Ksh3,200.50. Transaction cost, Ksh23.00. Amount you can transact within the day is 498,500.00.")
        assertEquals("TK21ABC3DE", p.reference)
        assertEquals(1500.0, p.amount, 0.0)
        assertEquals(23.0, p.fee, 0.0)
        assertEquals(3200.5, p.balanceAfter!!, 0.0)
        assertEquals(Channel.SEND_MONEY, p.channel)
        assertEquals("JOHN DOE", p.counterparty)
        assertEquals("0712345678", p.account)
        assertEquals(Direction.OUT, p.direction)
    }

    @Test fun paybill() {
        val p = mpesa("TK22XYZ9QW Confirmed. Ksh2,000.00 sent to KPLC PREPAID for account 54412345678 on 2/11/26 at 8:01 PM New M-PESA balance is Ksh1,200.00. Transaction cost, Ksh0.00.")
        assertEquals(Channel.PAYBILL, p.channel)
        assertEquals("KPLC PREPAID", p.counterparty)
        assertEquals("54412345678", p.account)
        val g = Categorizer.categorize(p, emptyMap())
        assertEquals(Category.UTILITIES, g.category)
        assertTrue(g.confidence >= Categorizer.REVIEW_THRESHOLD)
    }

    @Test fun buyGoods() {
        val p = mpesa("TK23LMN4OP Confirmed. Ksh350.00 paid to NAIVAS SUPERMARKET WESTLANDS. on 2/11/26 at 6:40 PM.New M-PESA balance is Ksh850.00. Transaction cost, Ksh0.00.")
        assertEquals(Channel.BUY_GOODS, p.channel)
        assertEquals("NAIVAS SUPERMARKET WESTLANDS", p.counterparty)
        assertEquals(Category.GROCERIES, Categorizer.categorize(p, emptyMap()).category)
    }

    @Test fun unknownBuyGoodsNeedsReview() {
        val p = mpesa("TK24AAA1BB Confirmed. Ksh120.00 paid to MAMA WANJIKU. on 2/11/26 at 1:00 PM.New M-PESA balance is Ksh730.00. Transaction cost, Ksh0.00.")
        assertTrue(Categorizer.categorize(p, emptyMap()).confidence < Categorizer.REVIEW_THRESHOLD)
    }

    @Test fun learnedRuleWins() {
        val p = mpesa("TK24AAA1BB Confirmed. Ksh120.00 paid to MAMA WANJIKU. on 2/11/26 at 1:00 PM.New M-PESA balance is Ksh730.00. Transaction cost, Ksh0.00.")
        val g = Categorizer.categorize(p, mapOf(Categorizer.key("MAMA WANJIKU") to Category.FOOD))
        assertEquals(Category.FOOD, g.category)
        assertTrue(g.confidence >= Categorizer.REVIEW_THRESHOLD)
    }

    @Test fun received() {
        val p = mpesa("TK25QWE8RT Confirmed.You have received Ksh5,000.00 from JANE WAMBUI 0722000111 on 2/11/26 at 9:12 AM  New M-PESA balance is Ksh8,200.00.")
        assertEquals(Direction.IN, p.direction)
        assertEquals(Channel.RECEIVED, p.channel)
        assertEquals("JANE WAMBUI", p.counterparty)
        assertEquals(5000.0, p.amount, 0.0)
    }

    @Test fun withdraw() {
        val p = mpesa("TK26ZXC5VB Confirmed.on 2/11/26 at 3:30 PMWithdraw Ksh2,000.00 from 123456 - BAHATI AGENCIES KAWANGWARE New M-PESA balance is Ksh1,000.00. Transaction cost, Ksh29.00.")
        assertEquals(Channel.WITHDRAW, p.channel)
        assertEquals("BAHATI AGENCIES KAWANGWARE", p.counterparty)
        assertEquals(Category.CASH, Categorizer.categorize(p, emptyMap()).category)
    }

    @Test fun airtime() {
        val p = mpesa("TK27POI0UY confirmed.You bought Ksh100.00 of airtime on 2/11/26 at 7:00 AM.New M-PESA balance is Ksh900.00. Transaction cost, Ksh0.00.")
        assertEquals(Channel.AIRTIME, p.channel)
        assertEquals(100.0, p.amount, 0.0)
    }

    @Test fun fulizaRepayment() {
        val p = mpesa("TK28MNB7VC Confirmed. Ksh 50.00 from your M-PESA has been used to fully pay your outstanding Fuliza M-PESA. Available Fuliza M-PESA limit is Ksh 1,000.00.")
        assertEquals(Channel.LOAN_REPAYMENT, p.channel)
        assertEquals(50.0, p.amount, 0.0)
    }

    @Test fun mshwariDeposit() {
        val p = mpesa("TK29HGF6DS Confirmed.Ksh1,000.00 transferred to M-Shwari account on 2/11/26 at 2:00 PM. M-PESA balance is Ksh500.00 .New M-Shwari saving account balance is Ksh3,000.00.")
        assertEquals(Channel.SAVINGS_DEPOSIT, p.channel)
        assertEquals(Category.SAVINGS, Categorizer.categorize(p, emptyMap()).category)
    }

    @Test fun ignoresFailedAndPromo() {
        assertNull(SmsParser.parse("MPESA", "Failed. Insufficient funds in your M-PESA account to send Ksh5,000.00."))
        assertNull(SmsParser.parse("Safaricom", "Win Ksh 100,000 this weekend! Dial *444# to enter offer."))
        assertNull(SmsParser.parse("EQUITYBANK", "Your OTP is 448812. Do not share it with anyone."))
    }

    @Test fun bankDebit() {
        val p = SmsParser.parse("EQUITYBANK", "Dear Customer, KES 3,450.00 has been debited from your account 0123***890 at CARREFOUR TRM on 02-11-2026. Ref: FT26306ABCD. Available balance KES 12,300.00")!!
        assertEquals(Direction.OUT, p.direction)
        assertEquals(3450.0, p.amount, 0.0)
        assertEquals(12300.0, p.balanceAfter!!, 0.0)
        assertEquals("CARREFOUR TRM", p.counterparty)
        assertEquals("FT26306ABCD", p.reference)
        assertEquals(Category.GROCERIES, Categorizer.categorize(p, emptyMap()).category)
    }

    @Test fun bankSalaryCredit() {
        val p = SmsParser.parse("KCB", "Your account has been credited with KES 85,000.00 from ACME LTD SALARY on 31/10/2026. Bal: KES 90,500.00")!!
        assertEquals(Direction.IN, p.direction)
        assertEquals(85000.0, p.amount, 0.0)
        assertEquals(Category.SALARY, Categorizer.categorize(p, emptyMap()).category)
    }

    @Test fun keywordNeedsWholeWord() {
        val p = mpesa("TK30AAA1BB Confirmed. Ksh500.00 sent to ELIZABETH ANYANGO 0711111111 on 2/11/26 at 1:00 PM. New M-PESA balance is Ksh730.00. Transaction cost, Ksh7.00.")
        assertEquals(Category.FAMILY, Categorizer.categorize(p, emptyMap()).category)
    }

    @Test fun ziidiBalance() {
        assertEquals(5200.0, SmsParser.ziidiBalance("MPESA", "TL1ABC2DEF Confirmed. Ksh1,000.00 invested in Ziidi MMF on 3/12/26. Your Ziidi balance is Ksh5,200.00. New M-PESA balance is Ksh800.00.")!!, 0.0)
        assertEquals(12500.5, SmsParser.ziidiBalance("MPESA", "Your balance in Ziidi MMF is KES 12,500.50 as at 01/12/2026.")!!, 0.0)
        assertEquals(3000.0, SmsParser.ziidiBalance("MPESA", "Ziidi MMF balance: Ksh 3,000.00")!!, 0.0)
        assertNull(SmsParser.ziidiBalance("MPESA", "TL1ABC2DEF Confirmed. Ksh1,000.00 invested in Ziidi MMF New M-PESA balance is Ksh900.00"))
        assertNull(SmsParser.ziidiBalance("0712345678", "TL1ABC2DEF Confirmed. Ksh1,000.00 invested in Ziidi MMF on 3/12/26. Your Ziidi balance is Ksh5,200.00. New M-PESA balance is Ksh800.00."))
        assertNull(SmsParser.ziidiBalance("MPESA", "TK21ABC3DE Confirmed. Ksh1,500.00 sent to JOHN DOE on 2/11/26. New M-PESA balance is Ksh3,200.50."))
    }
}
