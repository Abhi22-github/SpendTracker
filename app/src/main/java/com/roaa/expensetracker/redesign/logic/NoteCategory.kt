package com.roaa.expensetracker.redesign.logic

/** Words that say nothing about what the money was for. */
private val fillers = setOf("for", "the", "and", "with", "from", "off", "new", "one", "two", "some", "today")

private fun words(note: String): List<String> =
    note.lowercase().split(Regex("""[^\p{L}\p{M}\p{N}]+""")).filter { it.length > 2 && it !in fillers }.distinct()

/**
 * Finds what notes like [note] were filed under. [past] has the newest first, so after a correction the
 * same note gets the corrected answer. Null when nothing is close enough.
 */
fun <T> categoryOfPastNotes(note: String, past: List<Pair<String, T>>): T? {
    past.firstOrNull { it.first.trim().equals(note.trim(), ignoreCase = true) }?.let { return it.second }
    val new = words(note)
    if (new.isEmpty()) return null
    val votes = LinkedHashMap<T, Float>()
    past.forEach { (text, answer) ->
        val old = words(text)
        val shared = new.count { it in old }
        // Half of the words on both sides, so one word in a long note is not enough
        if (shared * 2 >= new.size && shared * 2 >= old.size && shared > 0) votes.merge(answer, shared.toFloat() / maxOf(new.size, old.size), Float::plus)
    }
    return votes.maxByOrNull { it.value }?.key
}

/** Whole words for each of the first categories, by the names they have in the database. */
private val expenseWords = wordTable(
    "Food & Drinks" to "tea coffee chai lunch dinner breakfast snack pizza burger biryani cafe food juice restaurant swiggy zomato dosa",
    "Groceries" to "grocery groceries milk vegetable vegetables veggies fruit rice bread egg kirana sabzi blinkit zepto bigbasket",
    "Transportation" to "uber ola cab taxi auto rickshaw metro bus train petrol diesel fuel parking flight airport toll rapido",
    "Bills" to "bill electricity recharge wifi internet water gas phone mobile dth broadband insurance",
    "Entertainment" to "movie cinema netflix spotify game concert party cricket",
    "Health" to "medicine doctor pharmacy hospital gym dentist clinic",
    "Education" to "book course class school college exam tuition",
    "Housing" to "rent maintenance plumber repair",
    "EMI" to "emi loan",
    "Personal" to "haircut salon clothes shoes",
)
private val incomeWords = wordTable(
    "Salary" to "salary payslip bonus",
    "Refunds" to "refund cashback returned",
    "Coupons" to "coupon voucher",
    "Awards" to "award prize",
    "Rent" to "rent tenant",
)

private fun wordTable(vararg rows: Pair<String, String>) =
    rows.map { (name, list) -> name to list.split(' ').flatMap { listOf(it, it + "s") }.toSet() }

/** Name of the category with the most known words in [note], or null when it has none. */
fun categoryOfWords(note: String, isIncome: Boolean): String? {
    val words = note.lowercase().split(Regex("""[^\p{L}\p{M}\p{N}]+""")).toSet()
    return (if (isIncome) incomeWords else expenseWords).map { (name, known) -> name to words.count { it in known } }
        .maxBy { it.second }.takeIf { it.second > 0 }?.first
}
