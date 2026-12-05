package com.offlinepay.app.ussd

/**
 * Carriers that are known (or widely reported) not to support the NPCI *99# service.
 * Edit this one list to change which SIMs get the warning. Matching is a case-insensitive
 * "contains" on the carrier name, so "Jio", "JIO 4G" and "Reliance Jio" all match.
 *
 * This is a warning only. Support can change, so the user is never blocked.
 */
object CarrierSupport {
    private val mayNotSupport = listOf("jio")

    fun mayNotSupportUssdBanking(carrier: String): Boolean =
        mayNotSupport.any { carrier.contains(it, ignoreCase = true) }

    const val SHORT_WARNING = "*99# may not work on this SIM"

    const val LONG_WARNING =
        "Jio SIMs are widely reported not to support *99# offline banking, so the bank menu " +
            "may not open or may show an error."

    const val ALTERNATIVE_HINT =
        "If you have another SIM registered with your bank, choose that one. " +
            "Otherwise, UPI 123PAY (call-based UPI) works without internet."
}
