// visit scoring: category -> points, rank aggregation. category is picked manually at
// End tour (no more auto-derivation from dates). pure kotlin, no android deps.
package bd.sicip.qavisit.domain

// fixed points scale per category.
val POINTS: Map<String, Int> = mapOf(
    "A***" to 116,
    "A**+" to 112,
    "A**" to 100,
    "A++*" to 96,
    "A++" to 84,
    "A+*" to 80,
    "A+" to 68,
    "A*" to 64,
    "A" to 52,
    "B+" to 48,
    "B" to 36,
    "C+" to 32,
    "C" to 20,
    "D+" to 16,
    "D" to 4,
    "E" to 1,
    "N/A" to 0,
)

// D and E mean "back the same day": no night away. a visit that takes several such days keeps
// its code and carries a day count instead of a new category.
fun isSameDayCategory(category: String): Boolean = category == "D" || category == "E"

// days only counts for D / E. every other category already has its span in the code -- this
// also makes a count left behind by a later category change harmless.
fun scoredDays(category: String, days: Int): Int = if (isSameDayCategory(category)) days else 1

fun points(category: String, days: Int = 1): Int = (POINTS[category] ?: 0) * scoredDays(category, days)

// short form for lists: "D × 3 days" when a same-day visit took more than one day.
fun categoryWithDays(category: String, days: Int): String =
    if (scoredDays(category, days) > 1) "$category × $days days" else category

// category -> (days, nights) span it represents. single source for bill allowances: nights-away
// and food-days are both derived from this, not stored/edited separately -- see suggestedNights/
// suggestedFood below and CATEGORIES.md at repo root for the full table + formula.
val CATEGORY_SPANS: Map<String, Pair<Int, Int>> = mapOf(
    "A***" to (8 to 7),
    "A**+" to (7 to 7),
    "A**" to (7 to 6),
    "A++*" to (6 to 6),
    "A++" to (6 to 5),
    "A+*" to (5 to 5),
    "A+" to (5 to 4),
    "A*" to (4 to 4),
    "A" to (4 to 3),
    "B+" to (3 to 3),
    "B" to (3 to 2),
    "C+" to (2 to 2),
    "C" to (2 to 1),
    "D+" to (1 to 1),
    "D" to (1 to 0),
    "E" to (0 to 0),
    "N/A" to (0 to 0),
)

// accommodation nights = the category's night count, flat.
fun suggestedNights(category: String): Int = CATEGORY_SPANS[category]?.second ?: 0

// food-days = every night full + a half-day for each day beyond the last night (the day-1
// morning-out and the final travel-home day), same shape as BillMath's old span-default rule,
// now keyed off the category instead of raw dates. a D visit over several days gets its half
// food-day once per day.
fun suggestedFood(category: String, days: Int = 1): Double {
    val (d, n) = CATEGORY_SPANS[category] ?: (0 to 0)
    return (n + 0.5 * (d - n)) * scoredDays(category, days)
}

// full explanation shown wherever the user picks/reads a category (dropdowns); stored value stays
// the bare code (POINTS key) -- this map is display-only.
val CATEGORY_LABELS: Map<String, String> = mapOf(
    "A***" to "8D7N (116 pts, A***)",
    "A**+" to "7D7N (112 pts, A**+)",
    "A**" to "7D6N (100 pts, A**)",
    "A++*" to "6D6N (96 pts, A++*)",
    "A++" to "6D5N (84 pts, A++)",
    "A+*" to "5D5N (80 pts, A+*)",
    "A+" to "5D4N (68 pts, A+)",
    "A*" to "4D4N (64 pts, A*)",
    "A" to "4D3N (52 pts, A)",
    "B+" to "3D3N (48 pts, B+)",
    "B" to "3D2N (36 pts, B)",
    "C+" to "2D2N (32 pts, C+)",
    "C" to "2D1N (20 pts, C)",
    "D+" to "1D1N (16 pts, D+)",
    "D" to "1 day / Dhaka non-metro (4 pts, D)",
    "E" to "Dhaka metro (1 pt, E)",
    "N/A" to "Additional (0 pts, N/A)",
)

// minimal shape scoring needs from a visit; keeps this file free of Room/android deps.
// done = visit.status == "done" -- only finished visits score, scheduled ones are worth 0.
data class VisitScore(val officerId: String, val category: String, val deleted: Boolean = false, val done: Boolean = true, val days: Int = 1)

fun totalPoints(visits: List<VisitScore>): Int =
    visits.filter { !it.deleted && it.done }.sumOf { points(it.category, it.days) }

// officers ranked by summed points, lowest first (fewer points = better rank, see DECISIONS.md)
fun rank(visits: List<VisitScore>): List<Pair<String, Int>> =
    visits.filter { !it.deleted && it.done }
        .groupBy { it.officerId }
        .mapValues { (_, v) -> v.sumOf { points(it.category, it.days) } }
        .entries.sortedBy { it.value }
        .map { it.key to it.value }

// visits within a calendar month, for the home dashboard's "this month: n visits · m pts" line.
data class MonthVisit(val startDate: String, val category: String, val deleted: Boolean = false, val done: Boolean = true, val days: Int = 1)

// yearMonth as "yyyy-MM" (java.time.YearMonth.toString() shape); startDate compared by its
// first 7 chars so this stays a plain string op, no date parsing needed.
fun monthSummary(visits: List<MonthVisit>, yearMonth: String): Pair<Int, Int> {
    val inMonth = visits.filter { !it.deleted && it.done }.filter { it.startDate.take(7) == yearMonth }
    return inMonth.size to inMonth.sumOf { points(it.category, it.days) }
}
