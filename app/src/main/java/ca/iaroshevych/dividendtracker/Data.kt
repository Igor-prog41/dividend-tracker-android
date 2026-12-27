package ca.iaroshevych.dividendtracker

/**
 * Data layer. The UI talks only to [DividendRepository]; today the
 * implementation serves hardcoded demo data, later the same interface
 * will call the Dividend Tracker API hosted on Render.
 */
data class Position(
    val symbol: String,
    val name: String,
    val quantity: Int,
    val price: Double,
    /** Date the price is actual for, e.g. "Dec 22". Per ticker: a partial
     * refresh (some prices fresh, some a week old) is normal and labelled. */
    val priceDate: String,
    val yieldPct: Double,
    /** Dividend per share for one payment. */
    val dividendPerPayment: Double,
    /** 1 = monthly, 3 = quarterly. */
    val frequencyMonths: Int,
    /** Month offset (0 = current month) of the next payout. */
    val nextPayoutMonth: Int,
    val payoutDay: Int,
    /** True when the next payout is declared, not estimated. */
    val nextDeclared: Boolean,
) {
    val value: Double get() = quantity * price
    val nextAmount: Double get() = quantity * dividendPerPayment
    val annualDividends: Double
        get() = quantity * dividendPerPayment * (12 / frequencyMonths)
}

data class Payout(
    val symbol: String,
    val monthOffset: Int,
    val day: Int,
    val amount: Double,
    val declared: Boolean,
)

interface DividendRepository {
    fun demoPositions(): List<Position>
}

class DemoRepository : DividendRepository {
    override fun demoPositions(): List<Position> = listOf(
        Position("TD.TO", "Toronto-Dominion Bank", 50, 112.40, "Dec 22", 4.1, 1.16, 3, 0, 31, true),
        Position("RY.TO", "Royal Bank of Canada", 40, 178.20, "Dec 22", 4.2, 1.89, 3, 1, 24, true),
        Position("NA.TO", "National Bank of Canada", 30, 138.50, "Dec 19", 4.1, 1.43, 3, 1, 1, true),
        Position("FTS.TO", "Fortis", 60, 68.90, "Dec 18", 3.9, 0.665, 3, 2, 1, true),
        Position("BMO.TO", "Bank of Montreal", 25, 145.00, "Dec 22", 4.5, 1.63, 3, 1, 26, false),
        Position("TRP.TO", "TC Energy", 45, 74.00, "Dec 15", 4.6, 0.85, 3, 0, 31, false),
        Position("GWO.TO", "Great-West Lifeco", 35, 52.00, "Dec 19", 4.7, 0.61, 3, 2, 31, false),
        Position("FTT.TO", "Finning International", 20, 52.00, "Dec 12", 3.4, 0.445, 3, 2, 12, false),
        Position("TQCD.TO", "TD Canadian Dividend ETF", 300, 29.10, "Dec 22", 2.9, 0.07, 1, 0, 8, false),
        Position("VDY.TO", "Vanguard FTSE Cdn High Div Yield", 100, 77.65, "Dec 20", 3.7, 0.24, 1, 0, 8, false),
    )
}

/** Pure forecast: one payout per payment, declared only when announced. */
fun forecastPayouts(positions: List<Position>, months: Int): List<Payout> {
    val result = mutableListOf<Payout>()
    for (p in positions) {
        if (p.quantity <= 0) continue
        var month = p.nextPayoutMonth
        var first = true
        while (month < months) {
            result += Payout(
                symbol = p.symbol,
                monthOffset = month,
                day = p.payoutDay,
                amount = p.quantity * p.dividendPerPayment,
                declared = first && p.nextDeclared,
            )
            first = false
            month += p.frequencyMonths
        }
    }
    return result.sortedWith(compareBy({ it.monthOffset }, { it.day }))
}

val MONTH_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)
