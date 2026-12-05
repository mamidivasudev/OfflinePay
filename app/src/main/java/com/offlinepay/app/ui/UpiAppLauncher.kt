package com.offlinepay.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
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
        ),
        UpiApp(
            name = "Amazon",
            packageName = "in.amazon.mShop.android.shopping",
            playStoreUrl = "https://play.google.com/store/apps/details?id=in.amazon.mShop.android.shopping"
        ),
        UpiApp(
            name = "CRED",
            packageName = "com.dreamplug.androidapp",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.dreamplug.androidapp"
        ),
        UpiApp(
            name = "WhatsApp",
            packageName = "com.whatsapp",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.whatsapp"
        ),
        UpiApp(
            name = "super.money",
            packageName = "money.super.payments",
            playStoreUrl = "https://play.google.com/store/apps/details?id=money.super.payments"
        ),
        UpiApp(
            name = "Navi",
            packageName = "com.naviapp",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.naviapp"
        ),
        UpiApp(
            name = "HDFC Bank",
            packageName = "com.hdfcbank.android.now",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.hdfcbank.android.now"
        ),
        UpiApp(
            name = "iMobile Pay",
            packageName = "com.csam.icici.bank.imobile",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.csam.icici.bank.imobile"
        ),
        UpiApp(
            name = "YONO SBI",
            packageName = "com.sbi.lotusintouch",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.sbi.lotusintouch"
        ),
        UpiApp(
            name = "Axis Mobile",
            packageName = "com.axis.mobile",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.axis.mobile"
        )
    )

    /** Returns installed UPI apps from [supportedApps] plus any other installed `upi://pay` handlers. */
    fun installedApps(context: Context): List<UpiApp> {
        val pm = context.packageManager
        val knownInstalled = supportedApps.filter { isInstalled(pm, it.packageName) }

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val knownOrder = supportedApps.withIndex().associate { (i, app) -> app.packageName to i }
        val knownNames = supportedApps.associate { it.packageName to it.name }

        val dynamicApps = resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val label = knownNames[pkg]
                ?: info.loadLabel(pm)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            UpiApp(
                name = label,
                packageName = pkg,
                playStoreUrl = "https://play.google.com/store/apps/details?id=$pkg"
            )
        }

        return (knownInstalled + dynamicApps)
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<UpiApp> { knownOrder[it.packageName] ?: Int.MAX_VALUE }
                    .thenBy { it.name.lowercase() }
            )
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

    /** Loads the installed app's launcher icon as an [ImageBitmap], or null if unavailable. */
    fun loadAppIcon(context: Context, packageName: String): ImageBitmap? {
        return try {
            context.packageManager.getApplicationIcon(packageName).toBitmap().asImageBitmap()
        } catch (_: Exception) {
            null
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
