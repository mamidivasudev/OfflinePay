package com.offlinepay.app.qr

import java.math.BigDecimal
import java.net.URLDecoder

data class UpiPayment(
    val payeeId: String,
    val payeeName: String?,
    val amount: String?,
    val currency: String,
    val reference: String?,
    val note: String?,
)

sealed interface UpiParseResult {
    data class Ok(val payment: UpiPayment) : UpiParseResult
    data class Invalid(val reason: String) : UpiParseResult
}

/** Parses upi://pay?... QR text. All input is treated as untrusted. */
object UpiQrParser {
    private val vpa = Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9]{1,63}$")
    private val amountFormat = Regex("^(?:0|[1-9]\\d{0,7})(?:\\.\\d{1,2})?$")
    private const val PREFIX = "upi://pay?"

    fun isValidAmount(s: String): Boolean =
        amountFormat.matches(s) && BigDecimal(s).signum() > 0

    fun parse(raw: String): UpiParseResult {
        val text = raw.trim()
        if (text.length > 2000) return UpiParseResult.Invalid("QR code is too long to be a payment code.")
        if (!text.startsWith(PREFIX, ignoreCase = true)) {
            return UpiParseResult.Invalid("This is not a UPI payment QR code.")
        }

        val params = HashMap<String, String>()
        for (part in text.substring(PREFIX.length).split('&')) {
            if (part.isEmpty()) continue
            val eq = part.indexOf('=')
            if (eq <= 0) return UpiParseResult.Invalid("The QR code data is malformed.")
            val key = part.substring(0, eq).lowercase()
            val value = try {
                URLDecoder.decode(part.substring(eq + 1), "UTF-8")
            } catch (e: IllegalArgumentException) {
                return UpiParseResult.Invalid("The QR code data is malformed.")
            }
            if (params.containsKey(key)) {
                return UpiParseResult.Invalid("The QR code repeats a field, so it was rejected.")
            }
            params[key] = value.trim()
        }

        val pa = params["pa"].orEmpty()
        if (pa.isEmpty()) return UpiParseResult.Invalid("The QR code has no UPI ID.")
        if (!vpa.matches(pa)) return UpiParseResult.Invalid("The UPI ID in the QR code is not valid.")

        val currency = params["cu"]?.uppercase().takeUnless { it.isNullOrEmpty() } ?: "INR"
        if (currency != "INR") return UpiParseResult.Invalid("Only INR payments are supported.")

        // A zero amount means "payer enters the amount", so treat it as missing.
        val am = params["am"].takeUnless { it.isNullOrEmpty() || it.matches(Regex("^0+(\\.0+)?$")) }
        if (am != null) {
            if (!isValidAmount(am)) {
                return UpiParseResult.Invalid("The amount in the QR code is not valid.")
            }
        }

        fun clean(s: String?, max: Int) =
            s?.filter { !it.isISOControl() && it.category != CharCategory.FORMAT }?.trim()?.take(max)?.takeIf { it.isNotEmpty() }

        return UpiParseResult.Ok(
            UpiPayment(
                payeeId = pa,
                payeeName = clean(params["pn"], 100),
                amount = am,
                currency = currency,
                reference = clean(params["tr"], 35),
                note = clean(params["tn"], 80),
            )
        )
    }
}
