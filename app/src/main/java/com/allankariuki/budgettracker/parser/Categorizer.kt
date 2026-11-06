package com.allankariuki.budgettracker.parser

import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Channel
import com.allankariuki.budgettracker.data.Direction

data class CategoryGuess(val category: Category, val confidence: Float)

/**
 * Labels a parsed transaction. Order of evidence:
 *  1. what the user taught us before (learned rules, keyed by counterparty),
 *  2. the channel when it is unambiguous (withdrawal, airtime, Fuliza…),
 *  3. a merchant keyword dictionary tuned for Kenya,
 *  4. a weak channel-based fallback that will be sent to end-of-day review.
 */
object Categorizer {

    const val REVIEW_THRESHOLD = 0.7f

    fun key(counterparty: String): String =
        counterparty.uppercase().replace(Regex("""[^A-Z0-9 ]"""), " ").replace(Regex("""\s+"""), " ").trim()

    private val keywordTable: List<Pair<Category, List<String>>> = listOf(
        Category.GROCERIES to listOf("NAIVAS", "CARREFOUR", "QUICKMART", "QUICK MART", "CHANDARANA", "CLEANSHELF", "MAJID", "TUSKYS", "MAGUNAS", "EASTMATT", "GREENSPOON", "SUPERMARKET", "MINIMART", "MINI MART", "GROCER", "BUTCHERY", "MILK", "DUKA"),
        Category.FOOD to listOf("JAVA", "KFC", "ARTCAFFE", "CHICKEN INN", "PIZZA", "DOMINOS", "GALITOS", "BURGER", "CAFE", "COFFEE", "RESTAURANT", "HOTEL", "EATERY", "KITCHEN", "GLOVO", "UBER EATS", "BOLT FOOD", "MCDONALD", "CJ S", "KILIMANJARO", "SIMBISSS", "BAKERY"),
        Category.UTILITIES to listOf("KPLC", "KENYA POWER", "WATER", "NAIROBI CITY", "ZUKU", "SAFARICOM HOME", "FAIBA", "POA INTERNET", "JTL", "WI FI", "WIFI", "STARLINK", "GAS", "K GAS", "PRO GAS", "TOTAL GAS", "NCWSC"),
        Category.TRANSPORT to listOf("UBER", "BOLT", "LITTLE CAB", "FARAS", "SGR", "KENYA RAILWAYS", "MATATU", "SACCO", "SHELL", "TOTAL", "TOTALENERGIES", "RUBIS", "VIVO ENERGY", "PETROL", "FUEL", "PARKING", "NTSA", "KQ", "KENYA AIRWAYS", "JAMBOJET", "EASY COACH", "MASH"),
        Category.AIRTIME_DATA to listOf("AIRTIME", "SAFARICOM DATA", "DATA BUNDLE", "BUNDLES", "AIRTEL", "TELKOM"),
        Category.RENT to listOf("RENT", "APARTMENT", "APARTMENTS", "REALTORS", "PROPERTIES", "PROPERTY", "ESTATE", "HOUSING", "LANDLORD"),
        Category.ENTERTAINMENT to listOf("NETFLIX", "SHOWMAX", "DSTV", "GOTV", "MULTICHOICE", "SPOTIFY", "YOUTUBE", "APPLE COM", "GOOGLE", "CINEMA", "IMAX", "CENTURY", "BOOMPLAY", "STARTIMES", "SPORTPESA", "BETIKA", "ODIBETS", "MOZZART", "SHABIKI"),
        Category.HEALTH to listOf("PHARMACY", "CHEMIST", "HOSPITAL", "CLINIC", "MEDICAL", "AGA KHAN", "NAIROBI HOSPITAL", "MP SHAH", "GOODLIFE", "HAPPY HEARTS", "NHIF", "SHA", "SOCIAL HEALTH", "DENTAL", "LABORATORY", "LANCET", "GYM"),
        Category.EDUCATION to listOf("SCHOOL", "ACADEMY", "UNIVERSITY", "COLLEGE", "HELB", "FEES", "UDEMY", "COURSERA", "BOOKSHOP", "TEXT BOOK", "KCSE"),
        Category.SHOPPING to listOf("JUMIA", "KILIMALL", "MALL", "SHOP", "SHOPS", "SHOPPERS", "STORE", "STORES", "BOUTIQUE", "FASHION", "HOTPOINT", "SAMSUNG", "PHONE", "HARDWARE", "LC WAIKIKI", "MR PRICE", "DECATHLON", "BATA", "AMAZON", "ALIEXPRESS", "TEMU", "SHEIN"),
        Category.SAVINGS to listOf("M SHWARI", "MSHWARI", "LOCK SAVINGS", "ZIIDI", "MMF", "MONEY MARKET", "CIC", "SANLAM", "BRITAM", "ETICA", "CYTONN", "SACCO DEPOSIT", "CHAMA", "HUSTLER FUND SAVINGS"),
        Category.LOANS to listOf("FULIZA", "TALA", "BRANCH INTERNATIONAL", "ZASH", "OKASH", "HUSTLER FUND", "KCB M PESA LOAN", "LOAN", "REPAYMENT"),
        Category.SALARY to listOf("SALARY", "PAYROLL", "WAGES", "STIPEND"),
    )

    /** Whole-word matching so "BET" never fires on "ELIZABETH". */
    private val keywords: List<Pair<Category, Regex>> = keywordTable.map { (cat, words) ->
        cat to Regex(words.joinToString("|", prefix = "\\b(?:", postfix = ")\\b") { Regex.escape(it) })
    }

    fun categorize(p: ParsedSms, learned: Map<String, Category>): CategoryGuess {
        val k = key(p.counterparty)
        learned[k]?.let { return CategoryGuess(it, 0.97f) }
        p.account?.let { acc -> learned[key("${p.counterparty} ${acc}")]?.let { return CategoryGuess(it, 0.97f) } }

        when (p.channel) {
            Channel.WITHDRAW -> return CategoryGuess(Category.CASH, 0.95f)
            Channel.AIRTIME -> return CategoryGuess(Category.AIRTIME_DATA, 0.97f)
            Channel.LOAN_REPAYMENT -> return CategoryGuess(Category.LOANS, 0.97f)
            Channel.SAVINGS_DEPOSIT -> return CategoryGuess(Category.SAVINGS, 0.95f)
            Channel.SAVINGS_WITHDRAWAL -> return CategoryGuess(Category.SAVINGS, 0.9f)
            Channel.REVERSAL -> return CategoryGuess(Category.REFUND, 0.95f)
            else -> Unit
        }

        val haystack = " $k ${p.account?.let { key(it) } ?: ""} "
        val hit = keywords.firstOrNull { (_, re) -> re.containsMatchIn(haystack) }
        if (hit != null) {
            val (cat, _) = hit
            // An income keyword on an outgoing payment (or vice versa) is suspicious — ask.
            val conf = if (cat.isIncome != (p.direction == Direction.IN)) 0.5f else 0.88f
            return CategoryGuess(cat, conf * p.parseConfidence.coerceAtLeast(0.85f))
        }

        // Nothing specific: fall back on what the channel suggests, with low confidence.
        return when (p.channel) {
            Channel.RECEIVED -> CategoryGuess(Category.GIFTS_IN, 0.55f)
            Channel.DEPOSIT -> CategoryGuess(Category.GIFTS_IN, 0.6f)
            Channel.SEND_MONEY -> CategoryGuess(Category.FAMILY, 0.5f)
            Channel.BUY_GOODS -> CategoryGuess(Category.SHOPPING, 0.45f)
            Channel.PAYBILL -> CategoryGuess(Category.UTILITIES, 0.4f)
            else -> if (p.direction == Direction.IN) CategoryGuess(Category.GIFTS_IN, 0.4f) else CategoryGuess(Category.OTHER, 0.3f)
        }
    }
}
