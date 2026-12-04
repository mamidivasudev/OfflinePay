package com.offlinepay.app.ussd

/**
 * Supported NPCI *99# banking features.
 * Direct shortcut codes (like *99*1*3#) are configurable and treated as
 * unverified shortcuts — operators/banks may require falling back to *99#.
 */
enum class UssdFeature(
    val title: String,
    val defaultCode: String,
    val isShortcut: Boolean,
    val isPayment: Boolean
) {
    SCAN_AND_PAY("Scan & Pay", "*99*1*3#", isShortcut = true, isPayment = true),
    PAY_MOBILE("Pay Mobile Number", "*99*1*1#", isShortcut = true, isPayment = true),
    PAY_UPI_ID("Pay UPI ID", "*99*1*3#", isShortcut = true, isPayment = true),
    BANK_TRANSFER("Bank Transfer", "*99*1*5#", isShortcut = true, isPayment = true),
    CHECK_BALANCE("Check Bank Balance", "*99*3#", isShortcut = true, isPayment = false),
    TRANSACTION_HISTORY("Transaction History", "*99*6*1#", isShortcut = true, isPayment = false),
    REQUEST_MONEY("Request Money", "*99*2#", isShortcut = true, isPayment = false),
    MANAGE_UPI_PIN("Manage UPI PIN", "*99*7#", isShortcut = true, isPayment = false),
    BANKING_SETTINGS("Banking Settings", "*99*4#", isShortcut = true, isPayment = false),
    MAIN_MENU("Main Banking Menu", "*99#", isShortcut = false, isPayment = false);
}

/**
 * Centralized registry for USSD codes with runtime configurability and *99# fallback.
 */
object UssdCodeRegistry {
    const val FALLBACK_MENU_CODE = "*99#"
    private val overrides = mutableMapOf<UssdFeature, String>()

    fun getCode(feature: UssdFeature): String = overrides[feature] ?: feature.defaultCode

    fun setOverride(feature: UssdFeature, code: String) {
        val trimmed = code.trim()
        require(trimmed.startsWith("*") && trimmed.endsWith("#")) {
            "USSD code must start with * and end with #"
        }
        overrides[feature] = trimmed
    }

    fun clearOverrides() {
        overrides.clear()
    }

    /** Encodes USSD special characters (especially '#') into a tel: URI string. */
    fun encodeTelUri(code: String): String =
        "tel:" + code.trim().replace("#", "%23")
}
