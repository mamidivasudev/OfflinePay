package com.offlinepay.app.ussd

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.core.content.ContextCompat

sealed interface UssdResult {
    data class Reply(val text: String) : UssdResult
    data class Failure(val message: String) : UssdResult
}

/**
 * Thin wrapper over the public Android USSD API.
 *
 * TelephonyManager.sendUssdRequest() sends ONE request and returns ONE reply.
 * It gives no session handle, so a follow-up answer (menu choice, PIN) cannot
 * be sent into the same session from an app. See FEASIBILITY.md.
 */
class UssdClient(private val context: Context) {

    fun hasCallPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED

    fun hasPhoneStatePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Active SIMs ordered by slot, or null when they cannot be read (no permission / no service).
     * Null is different from an empty list: "unknown" must not erase the user's remembered SIM.
     */
    @SuppressLint("MissingPermission")
    fun activeSims(): List<SimOption>? {
        if (!hasPhoneStatePermission()) return null
        return try {
            val sm = context.getSystemService(SubscriptionManager::class.java) ?: return null
            sm.activeSubscriptionInfoList.orEmpty()
                .map {
                    SimOption(
                        subscriptionId = it.subscriptionId,
                        slotIndex = it.simSlotIndex,
                        carrier = it.carrierName?.toString()?.takeIf { name -> name.isNotBlank() }
                            ?: "Unknown carrier"
                    )
                }
                .sortedBy { it.slotIndex }
        } catch (e: SecurityException) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun send(code: String, subscriptionId: Int?, onResult: (UssdResult) -> Unit) {
        if (!hasCallPermission()) {
            onResult(UssdResult.Failure("Phone permission is needed to send the *99# request."))
            return
        }
        try {
            val base = context.getSystemService(TelephonyManager::class.java)
            val tm = if (subscriptionId != null) base.createForSubscriptionId(subscriptionId) else base
            tm.sendUssdRequest(code, object : TelephonyManager.UssdResponseCallback() {
                override fun onReceiveUssdResponse(
                    telephonyManager: TelephonyManager,
                    request: String,
                    response: CharSequence
                ) {
                    onResult(UssdResult.Reply(response.toString()))
                }

                override fun onReceiveUssdResponseFailed(
                    telephonyManager: TelephonyManager,
                    request: String,
                    failureCode: Int
                ) {
                    val msg = when (failureCode) {
                        TelephonyManager.USSD_ERROR_SERVICE_UNAVAIL ->
                            "USSD service is unavailable on this SIM or network right now."
                        TelephonyManager.USSD_RETURN_FAILURE ->
                            "The network rejected or could not complete the request."
                        else ->
                            "The phone or operator did not allow this request (code $failureCode)."
                    }
                    onResult(UssdResult.Failure(msg))
                }
            }, Handler(Looper.getMainLooper()))
        } catch (e: SecurityException) {
            onResult(UssdResult.Failure("Permission denied by the system."))
        } catch (e: Exception) {
            onResult(UssdResult.Failure("Could not send the request: ${e.javaClass.simpleName}"))
        }
    }

    companion object {
        /**
         * Finds the Telecom account (the thing ACTION_CALL needs) that belongs to [sim].
         * Returns null when it cannot be matched with confidence. The caller then dials
         * without a handle so Telecom chooses or asks, rather than guessing a SIM.
         */
        @SuppressLint("MissingPermission")
        fun callHandleFor(context: Context, sim: SimOption, activeSims: List<SimOption>): PhoneAccountHandle? {
            return try {
                val telecom = context.getSystemService(TelecomManager::class.java) ?: return null
                val all = telecom.callCapablePhoneAccounts.orEmpty()
                val simAccounts = all.filter { handle ->
                    telecom.getPhoneAccount(handle)
                        ?.hasCapabilities(PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION) == true
                }.ifEmpty { all }

                // 1) Ask the platform which subscription each account belongs to.
                val tm = context.getSystemService(TelephonyManager::class.java)
                if (tm != null) {
                    simAccounts.firstOrNull { handle -> subscriptionIdOf(tm, handle) == sim.subscriptionId }
                        ?.let { return it }
                }
                // 2) Many devices use the subscription id as the telephony account id.
                simAccounts.firstOrNull { it.id == sim.subscriptionId.toString() }?.let { return it }

                // 3) Account label equals the carrier name. Only when exactly one account AND
                //    exactly one inserted SIM carry that name, so it cannot be ambiguous.
                if (activeSims.count { it.carrier.equals(sim.carrier, ignoreCase = true) } == 1) {
                    simAccounts.filter { handle ->
                        telecom.getPhoneAccount(handle)?.label?.toString()
                            ?.equals(sim.carrier, ignoreCase = true) == true
                    }.singleOrNull()?.let { return it }
                }

                // 4) Accounts normally come in slot order; only trust that when the counts agree.
                val ordered = activeSims.sortedBy { it.slotIndex }
                if (simAccounts.size == ordered.size) {
                    val rank = ordered.indexOfFirst { it.subscriptionId == sim.subscriptionId }
                    if (rank >= 0) return simAccounts[rank]
                }
                null
            } catch (e: SecurityException) {
                null
            }
        }

        @SuppressLint("MissingPermission")
        private fun subscriptionIdOf(tm: TelephonyManager, handle: PhoneAccountHandle): Int? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                tm.getSubscriptionId(handle).takeIf { it != SubscriptionManager.INVALID_SUBSCRIPTION_ID }
                    ?: tm.createForPhoneAccountHandle(handle)?.subscriptionId
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }

        /**
         * Dials immediately; the user already tapped an explicit button in the app.
         *
         * [sim] is the exact Telecom account to dial from. When it is null but [slotIndex] is
         * known, slot hints are added for dialers that honour them. If neither selects a SIM on
         * a phone set to "Ask each time", Telecom shows its own small SIM chooser and then dials
         * directly. The keypad never opens and a wrong SIM is never used silently.
         */
        fun callNow(
            context: Context,
            code: String,
            sim: PhoneAccountHandle? = null,
            slotIndex: Int? = null
        ) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                openDialer(context, code)
                return
            }
            val uri = Uri.parse("tel:" + Uri.encode(code))

            // ACTION_CALL is handled directly by Android's system Telecom service (no chooser appears).
            // Do NOT setPackage(defaultDialerPackage) on ACTION_CALL, or it misses Telecom and falls back to ACTION_DIAL.
            try {
                context.startActivity(
                    Intent(Intent.ACTION_CALL, uri)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .apply {
                            if (sim != null) {
                                putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, sim)
                            } else if (slotIndex != null && slotIndex >= 0) {
                                // Widely supported OEM slot hints (AOSP phone app, Samsung, Xiaomi, etc.).
                                putExtra("com.android.phone.force.slot", true)
                                putExtra("com.android.phone.extra.slot", slotIndex)
                                putExtra("slot", slotIndex)
                                putExtra("simSlot", slotIndex)
                            }
                        }
                )
            } catch (e: Exception) {
                openDialer(context, code)
            }
        }

        /** Package name of the phone's default dialer, or null if it cannot be read. */
        private fun defaultDialerPackage(context: Context): String? =
            try {
                context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
            } catch (e: Exception) {
                null
            }

        /** Opens the system dialer pre-filled. The user presses call; the system USSD dialog handles any PIN. */
        fun openDialer(context: Context, code: String) {
            val uri = Uri.parse("tel:" + Uri.encode(code))
            val base = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                // Address the default dialer directly so Android does not show "Complete action using".
                val pkg = defaultDialerPackage(context)
                try {
                    context.startActivity(if (pkg != null) Intent(base).setPackage(pkg) else base)
                } catch (e: ActivityNotFoundException) {
                    if (pkg == null) throw e
                    context.startActivity(base) // default dialer did not handle it; let Android choose
                }
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "No phone dialer found on this device.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
