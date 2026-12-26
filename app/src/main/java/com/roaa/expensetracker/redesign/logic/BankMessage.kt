package com.roaa.expensetracker.redesign.logic

import java.math.BigDecimal

/** A payment found in a bank message. [digits] are the last ones of the account or card, or empty. [shop] is the sender when it [isIncome]. */
data class BankPayment(val amount: BigDecimal, val shop: String, val digits: String, val isIncome: Boolean = false)

private val I = RegexOption.IGNORE_CASE
private const val MAX_SHORT_CODE = 8
private const val MAX_SHOP = 40
private const val MAX_ACCOUNT_DIGITS = 4

private val otpWarning = Regex("""(?:do not|don't|never|not to)\s+(?:share|disclose|reveal)[^.]*""", I)
private val otp = Regex("""\b(?:otp|one[ -]time password|verification code|passcode)\b""", I)
private val notPaid = Regex(
    """\b(?:declined|failed|unsuccessful|reversed|refund(?:ed)?|requested|request(?:ing)? money""" +
        """|(?:will|to|shall|would) be (?:auto[ -]?)?(?:debited|deducted|charged|paid)|pre-?approved|cashback offer|not (?:been )?(?:debited|processed))\b""", I
)
private val due = Regex("""\b(?:total due|minimum due|amount due|payment due|due (?:on|date)|overdue)\b""", I)
/** An instalment can name its due date after it was paid: "debited towards EMI due on 5 Jan". */
private val paidWhenDue = Regex("""\b(?:debited|deducted)\b[\s\S]*\bdue\b|\b(?:been|was|is) (?:debited|deducted)\b""", I)
private val paid = Regex("""\b(?:debited|deducted|spent|paid|sent|withdrawn|withdrawal|purchase|charged|dr)\b|\b(?:txn|transaction|payment) of\b""", I)
private val received = Regex("""\b(?:credited|received|deposited)\b""", I)
private val notReceived = Regex(
    """\b(?:declined|failed|unsuccessful|reversed|request(?:ed|ing)?|pre-?approved|offer|due|overdue|credit card|not (?:been )?(?:credited|received|processed)""" +
        """|(?:will|to|shall|would|can|may|could) be (?:auto[ -]?)?(?:credited|received|deposited))\b""", I
)
/** Someone confirms a payment. It is income only when it says into which account, and never when it paid a bill. */
private val paymentReceived = Regex("""\bpayment\b[^.\n]{0,60}?\breceived\b""", I)
private val bill = Regex("""\b(?:card|loan|bill|emi|premium|policy)\b""", I)
private val refund = Regex("""\brefund(?:ed)?\b""", I)
/** Some banks leave the currency out: "debited by 85.0". */
private val bareAmount = Regex("""\b(?:debited|credited) (?:by|for|with)\s+([\d,]*\d(?:\.\d{1,2})?)\b""", I)
private val balance = Regex("""(?:\bbal(?:ance)?|\blimit|\blmt|\bavl|\bavbl|\bavail(?:able)?)[^\d]{0,20}$""", I)
private val account = Regex(
    """\b(?:a/?c|acct|account|card)(?:\s*(?:no\.?|number|ending(?:\s+(?:with|in))?))?[\s.:\-]*[x*.]*\s*(\d{2,})(?![\d/-]*[/-]\d)""", I
)
private const val OWN = """(?:\byour\b|\b(?:a/?c|acct|account|card)\b)"""
/** Credited to the account of the person and not to a shop's. */
private val toOwnAccount = Regex(
    """\b(?:credited|received|deposited)\b(?:(?!\b(?:from|debited)\b)[\s\S]){0,40}?$OWN|$OWN(?:(?!\b(?:debited|from)\b)[\s\S]){0,40}?\bcredited\b""", I
)
private val intoAccount = Regex(
    """\breceived\b(?:(?!\bdebited\b)[\s\S]){0,80}?\b(?:in|into|to)\s+(?:your\s+)?(?:[a-z]+\s+){0,2}?(?:a/?c|acct|account)\b""", I
)
private const val END =
    """(?=\s+(?:on|via|ref\w*|using|from|avl|for|dated|through|is|has|was|upi|rrn|txn|bal|not|with|due|in(?:to)?\s+(?:your|a/?c|acct|account))\b|\.(?:\s|$)|[;,(\n]|\s-|$)"""
private val shops = listOf(
    Regex("""\bto\s+vpa\s+([^\s@]+)""", I),
    Regex("""\bat\s+([a-z][^\n]*?)$END""", I),
    Regex("""(?:;|\band\b)\s*(?!(?:a/?c|acct|account|your)\b)([a-z][^;\n]*?)\s+credited\b""", I),
    Regex("""\b(?:paid|sent|trf|transfer(?:red)?|towards|to)\s+(?:to\s+)?(?!(?:a/?c|acct|account|your|you|block|report|vpa|rs|inr)\b)([a-z][^\n]*?)$END""", I),
    Regex("""\binfo:?\s*([^\n]*?)$END""", I),
)
private val senders = listOf(
    Regex("""\b(?:from|by)\s+vpa\s+([^\s@(]+)""", I),
    Regex("""\b(?:from|by)\s+(?!(?:a/?c|acct|account|your|you|vpa|rs|inr|neft|imps|rtgs|upi|ach|cash|cheque|transfer|mobile)\b)([a-z][^\n]*?)$END""", I),
)
private val atm = Regex("""\b(?:atm|cash)\b""", I)
private val withdrawal = Regex("""\bwithdraw(?:n|al)\b""", I)

/** Banks write from a name such as VM-HDFCBK or from a short number. People write from a full phone number. */
fun isBankSender(sender: String) = sender.any { it.isLetter() } || sender.count { it.isDigit() } in 1..MAX_SHORT_CODE

/**
 * Finds the payment in [message], or null when it is about anything else: a code, a bill that is due,
 * a payment that failed or an amount in another currency.
 */
fun findPayment(message: String, currencyCode: String, currencySymbol: String): BankPayment? {
    if (otp.containsMatchIn(message.replace(otpWarning, ""))) return null
    val isIntoAccount = intoAccount.containsMatchIn(message)
    if (paymentReceived.containsMatchIn(message) && (!isIntoAccount || bill.containsMatchIn(message))) return null
    val out = paid.find(message)?.range?.first ?: Int.MAX_VALUE
    val into = received.find(message)?.range?.first ?: Int.MAX_VALUE
    val isRefund = refund.containsMatchIn(message)
    // "Debited from yours and credited to theirs" is an expense, the other way around is income
    val isIncome = into < Int.MAX_VALUE && (into < out || isRefund || isIntoAccount) && (isIntoAccount || toOwnAccount.containsMatchIn(message))
    if (isIncome) {
        // A refund may go to a credit card, but any other money there pays its bill
        if (notReceived.findAll(message).any { !isRefund || !it.value.equals("credit card", ignoreCase = true) }) return null
    } else {
        if (out == Int.MAX_VALUE || notPaid.containsMatchIn(message)) return null
        if (due.containsMatchIn(message) && !paidWhenDue.containsMatchIn(message)) return null
    }

    val names = setOf(currencyCode, currencySymbol) + if (currencyCode == "INR") setOf("Rs.", "Rs", "₹") else emptySet()
    val name = names.filter { it.isNotBlank() }.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
    val amount = Regex("""(?<![a-z])(?:$name)\s*([\d,]*\d(?:\.\d{1,2})?)""", I).findAll(message)
        .firstOrNull { !balance.containsMatchIn(message.substring(0, it.range.first)) }
        .let { it ?: bareAmount.find(message) }?.groupValues?.get(1)?.replace(",", "")?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return null

    val digits = account.find(message)?.groupValues?.get(1)?.takeLast(MAX_ACCOUNT_DIGITS).orEmpty()
    // Without an account this is more likely an advert or a shop's own receipt
    if (digits.isEmpty() && !message.contains("UPI", ignoreCase = true)) return null
    fun name(places: List<Regex>) = places.firstNotNullOfOrNull { it.find(message)?.groupValues?.get(1)?.let(::tidy)?.takeIf(String::isNotEmpty) }
    if (isIncome) return BankPayment(amount, name(senders) ?: if (isRefund) "Refund" else MONEY_RECEIVED, digits, true)
    val shop = if (withdrawal.containsMatchIn(message) && atm.containsMatchIn(message)) "Cash withdrawal"
    else name(shops) ?: "Bank payment"
    return BankPayment(amount, shop, digits)
}

/** For income when the message does not say who sent it. */
const val MONEY_RECEIVED = "Money received"

/** "CITY  CAFE" becomes "City Cafe". Names that already have small letters stay as they are. */
private fun tidy(shop: String): String {
    val clean = shop.replace(Regex("""[*_\s]+"""), " ").trim(' ', '.', '-', ':').take(MAX_SHOP).trim()
    if (clean.any { it.isLowerCase() } && clean.any { it.isUpperCase() }) return clean
    return clean.lowercase().split(' ').joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
}

/** Words in a shop's name that tell which of the first categories it belongs to. */
private val hints = listOf(
    "Food & Drinks" to "cafe|coffee|restaurant|pizza|burger|food|bakery|swiggy|zomato|domino|starbucks|kfc|mcdonald|hotel|dhaba|biryani|tea|juice",
    "Groceries" to "mart|grocer|supermarket|bigbasket|blinkit|zepto|instamart|kirana|dmart|fresh|vegetable|dairy|milk",
    "Transportation" to "uber|ola|rapido|metro|irctc|railway|petrol|fuel|indian ?oil|hpcl|bpcl|shell|parking|fastag|toll|cab|taxi|bus",
    "Entertainment" to "netflix|spotify|hotstar|prime|pvr|inox|cinema|movie|bookmyshow|youtube|game",
    "Health" to "pharma|medic|hospital|clinic|apollo|1mg|netmeds|chemist|health|dental|lab|gym|fitness",
    "Bills" to "electric|power|water|gas|broadband|airtel|jio|vodafone|bsnl|recharge|insurance|bill",
    "Education" to "school|college|book|course|udemy|coursera|tuition|academy|university",
    "EMI" to "emi|loan|finance",
    "Housing" to "rent|housing|society|maintenance",
).map { (category, words) -> category to Regex("""\b(?:$words)""", I) }

fun categoryHint(shop: String): String? = hints.firstOrNull { it.second.containsMatchIn(shop) }?.first
