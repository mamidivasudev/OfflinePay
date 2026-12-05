package com.offlinepay.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.offlinepay.app.qr.UpiPayment
import com.offlinepay.app.qr.UpiQrParser
import java.net.URLEncoder

data class UpiApp(
    val name: String,
    val packageName: String,
    val playStoreUrl: String
)

/**
 * Launches supported online UPI apps (PhonePe, Google Pay, Paytm, BHIM) or delegates
 * a `upi://pay` intent to the system chooser. Separate from the offline *99# USSD flow.
 */
object UpiAppLauncher {

    /** Supported UPI apps in one place for easy maintenance. */
    val supportedApps: List<UpiApp> = listOf(
        UpiApp(
            name = "PhonePe",
            packageName = "com.phonepe.app",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.phonepe.app"
        ),
        UpiApp(
            name = "Google Pay",
            packageName = "com.google.android.apps.nbu.paisa.user",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.google.android.apps.nbu.paisa.user"
        ),
        UpiApp(
            name = "Paytm",
            packageName = "net.one97.paytm",
            playStoreUrl = "https://play.google.com/store/apps/details?id=net.one97.paytm"
        ),
        UpiApp(
            name = "BHIM",
            packageName = "in.org.npci.upiapp",
            playStoreUrl = "https://play.google.com/store/apps/details?id=in.org.npci.upiapp"
        )
    )

    /** Returns only the supported UPI apps currently installed on this device. */
    fun installedApps(context: Context): List<UpiApp> {
        val pm = context.packageManager
        return supportedApps.filter { app -> isInstalled(pm, app.packageName) }
    }

    private fun isInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Launches [app] with [Intent.FLAG_ACTIVITY_NEW_TASK], or opens its Play Store page
     * (`market://` with an `https://` fallback) if it is not installed.
     */
    fun openApp(context: Context, app: UpiApp) {
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return
            }

            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=${app.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            try {
                context.startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(app.playStoreUrl)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(webIntent)
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open ${app.name}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Builds the ordered query parameters for `upi://pay`, omitting blank values and
     * invalid/blank amounts. Never includes a UPI PIN.
     */
    internal fun buildUpiQueryParams(payment: UpiPayment): List<Pair<String, String>> = buildList {
        add("pa" to payment.payeeId.trim())
        payment.payeeName?.trim()?.takeIf { it.isNotEmpty() }?.let { add("pn" to it) }
        payment.amount?.trim()?.takeIf { it.isNotEmpty() && UpiQrParser.isValidAmount(it) }?.let {
            add("am" to it)
        }
        add("cu" to payment.currency.trim().ifEmpty { "INR" })
        payment.note?.trim()?.takeIf { it.isNotEmpty() }?.let { add("tn" to it) }
    }

    /** Builds a `upi://pay?...` [Uri] using [Uri.Builder] so every parameter is encoded. */
    fun buildUpiUri(payment: UpiPayment): Uri {
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
        for ((key, value) in buildUpiQueryParams(payment)) {
            builder.appendQueryParameter(key, value)
        }
        return builder.build()
    }

    /** Pure-Kotlin `upi://pay?...` formatter sharing [buildUpiQueryParams] for JVM unit tests. */
    internal fun buildUpiUriString(payment: UpiPayment): String {
        val query = buildUpiQueryParams(payment).joinToString("&") { (key, value) ->
            val encoded = URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
            "$key=$encoded"
        }
        return "upi://pay?$query"
    }

    /**
     * Opens the Android app chooser for a `upi://pay` [Intent.ACTION_VIEW] so the user can
     * pay online with an installed UPI app. Returns `true` if a chooser was launched.
     */
    fun payWithUpiIntent(context: Context, payment: UpiPayment): Boolean {
        return try {
            val viewIntent = Intent(Intent.ACTION_VIEW, buildUpiUri(payment))
            val chooser = Intent.createChooser(viewIntent, "Pay with a UPI app").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            Toast.makeText(context, "No UPI app available to handle this payment", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
