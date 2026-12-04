package com.offlinepay.app.ussd

enum class UssdErrorKind {
    NO_SIM,
    AIRPLANE_MODE,
    NO_MOBILE_NETWORK,
    UNSUPPORTED_CODE,
    TIMEOUT,
    CANCELLED,
    OPERATOR_ERROR,
    INSUFFICIENT_BALANCE,
    UNSUPPORTED_BANK,
    PERMISSION_DENIED,
    STATUS_UNAVAILABLE
}

sealed interface UssdClassification {
    data class VerifiedFailure(val kind: UssdErrorKind, val message: String) : UssdClassification
    data class StatusUnverified(val message: String) : UssdClassification
}

/**
 * Classifies USSD failures and network messages safely.
 * Never marks a payment as successful simply because a USSD session ran or closed.
 */
object UssdResponseHandler {
    const val UNVERIFIED_STATUS_MESSAGE =
        "Status unverified — check your bank transaction history."

    fun messageFor(kind: UssdErrorKind): String = when (kind) {
        UssdErrorKind.NO_SIM ->
            "No SIM card detected. Insert your bank-registered SIM and try again."
        UssdErrorKind.AIRPLANE_MODE ->
            "Airplane mode is on. Turn it off so your phone can reach your mobile network."
        UssdErrorKind.NO_MOBILE_NETWORK ->
            "No mobile network signal. Move to an area with coverage and try again."
        UssdErrorKind.UNSUPPORTED_CODE ->
            "This shortcut is not supported by your operator or bank. Use the main *99# menu instead."
        UssdErrorKind.TIMEOUT ->
            "The USSD request timed out. No automatic retry was sent. Check your bank history or try *99#."
        UssdErrorKind.CANCELLED ->
            "USSD session cancelled. $UNVERIFIED_STATUS_MESSAGE"
        UssdErrorKind.OPERATOR_ERROR ->
            "Mobile operator error. Please try again or dial *99# directly."
        UssdErrorKind.INSUFFICIENT_BALANCE ->
            "Bank reported insufficient balance for this transaction."
        UssdErrorKind.UNSUPPORTED_BANK ->
            "Your bank or mobile operator may not support *99# on this SIM."
        UssdErrorKind.PERMISSION_DENIED ->
            "Phone permission was denied. Allow it in Settings or use the phone dialer with *99#."
        UssdErrorKind.STATUS_UNAVAILABLE ->
            UNVERIFIED_STATUS_MESSAGE
    }

    fun classifyReplyText(rawText: String): UssdClassification {
        val lower = rawText.lowercase()
        return when {
            "insufficient" in lower || "low balance" in lower ->
                UssdClassification.VerifiedFailure(
                    UssdErrorKind.INSUFFICIENT_BALANCE,
                    messageFor(UssdErrorKind.INSUFFICIENT_BALANCE)
                )
            "invalid mmi" in lower || "connection problem" in lower || "unknown application" in lower ->
                UssdClassification.VerifiedFailure(
                    UssdErrorKind.UNSUPPORTED_CODE,
                    messageFor(UssdErrorKind.UNSUPPORTED_CODE)
                )
            "not supported" in lower || "bank not" in lower || "service unavailable" in lower ->
                UssdClassification.VerifiedFailure(
                    UssdErrorKind.UNSUPPORTED_BANK,
                    messageFor(UssdErrorKind.UNSUPPORTED_BANK)
                )
            "cancel" in lower ->
                UssdClassification.VerifiedFailure(
                    UssdErrorKind.CANCELLED,
                    messageFor(UssdErrorKind.CANCELLED)
                )
            else -> UssdClassification.StatusUnverified(UNVERIFIED_STATUS_MESSAGE)
        }
    }
}
