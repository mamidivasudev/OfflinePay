package com.offlinepay.app.ussd

data class UssdMenuItem(val number: String, val label: String)

/**
 * Parses numbered menu lines such as "1. Send Money" or "3) Check Balance"
 * out of a USSD response. Nothing is assumed about which number means what;
 * the numbers always come from the live response.
 */
object UssdMenuParser {
    private val line = Regex("""^\s*(\d{1,2})\s*[.):\-]\s*(.+?)\s*$""")

    fun parse(response: String): List<UssdMenuItem> =
        response.lineSequence()
            .mapNotNull { line.matchEntire(it) }
            .map { UssdMenuItem(it.groupValues[1], it.groupValues[2]) }
            .toList()

    /** The menu entry whose label mentions "balance", if the live menu has one. */
    fun findBalance(items: List<UssdMenuItem>): UssdMenuItem? =
        items.firstOrNull { it.label.contains("balance", ignoreCase = true) }
}
