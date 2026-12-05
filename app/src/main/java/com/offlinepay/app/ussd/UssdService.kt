package com.offlinepay.app.ussd

import android.content.Context
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

sealed interface UssdLaunchResult {
    data class Launched(val code: String) : UssdLaunchResult
    data class Blocked(val kind: UssdErrorKind, val message: String) : UssdLaunchResult
}

/**
 * Centralized USSD service coordinating UssdCodeRegistry, SimSelectionManager,
 * UssdClient, and UssdResponseHandler.
 *
 * - Single-step queries (e.g. *99# menu) use TelephonyManager.sendUssdRequest().
 * - Interactive multi-step sessions use native ACTION_CALL / dialer intents
 *   with properly encoded USSD URIs.
 * - Never uses hidden APIs, root, or Accessibility automation.
 */
class UssdService(private val context: Context) {
    private val client = UssdClient(context)
    val simManager = SimSelectionManager(context)

    fun checkPreconditions(): UssdErrorKind? =
        simManager.checkNetworkReadiness().firstBlockingError

    /**
     * Initiates an interactive USSD session for [feature] via the native phone/dialer.
     * Checks airplane mode and SIM presence before launching; falls back to ACTION_DIAL
     * if CALL_PHONE permission is not granted.
     *
     * [sim] is the SIM the user chose as bank SIM (null when only one / unknown). If it cannot be
     * matched to a call account with certainty, we still use ACTION_CALL without a handle so the
     * system shows its SIM chooser and dials directly (no keypad). We never silently guess a SIM.
     */
    fun launchInteractiveSession(
        feature: UssdFeature,
        sim: SimOption? = null
    ): UssdLaunchResult {
        val blocking = checkPreconditions()
        if (blocking != null) {
            return UssdLaunchResult.Blocked(blocking, UssdResponseHandler.messageFor(blocking))
        }
        val code = UssdCodeRegistry.getCode(feature)
        val active = simManager.sims.value
        when {
            !simManager.hasCallPermission() -> UssdClient.openDialer(context, code)
            sim == null -> UssdClient.callNow(context, code, null)
            else -> {
                val defaultVoiceSub = SubscriptionManager.getDefaultVoiceSubscriptionId()
                if (sim.subscriptionId == defaultVoiceSub) {
                    // Already the system default voice SIM: omit EXTRA_PHONE_ACCOUNT_HANDLE
                    // so OEM dialers treat it identically to a single-SIM direct call.
                    UssdClient.callNow(context, code, null)
                } else {
                    // Never fall back to the keypad here: with a handle we dial from that SIM;
                    // without one we still ACTION_CALL (slot hints), so Telecom picks or asks.
                    val handle = UssdClient.callHandleFor(context, sim, active)
                    UssdClient.callNow(context, code, handle, sim.slotIndex)
                }
            }
        }
        return UssdLaunchResult.Launched(code)
    }

    /** Launches the universal *99# main USSD menu as a fallback when shortcuts fail. */
    fun launchMainMenuFallback(sim: SimOption? = null): UssdLaunchResult =
        launchInteractiveSession(UssdFeature.MAIN_MENU, sim)

    /**
     * Sends a single-step USSD request via TelephonyManager.sendUssdRequest()
     * and classifies any operator/network failure.
     */
    fun sendSingleStepRequest(
        feature: UssdFeature,
        subscriptionId: Int?,
        onResult: (UssdResult) -> Unit
    ) {
        val blocking = checkPreconditions()
        if (blocking != null) {
            onResult(UssdResult.Failure(UssdResponseHandler.messageFor(blocking)))
            return
        }
        val code = UssdCodeRegistry.getCode(feature)
        client.send(code, subscriptionId, onResult)
    }

    fun mapFailureCode(failureCode: Int): UssdErrorKind = when (failureCode) {
        TelephonyManager.USSD_ERROR_SERVICE_UNAVAIL -> UssdErrorKind.OPERATOR_ERROR
        TelephonyManager.USSD_RETURN_FAILURE -> UssdErrorKind.UNSUPPORTED_CODE
        else -> UssdErrorKind.UNSUPPORTED_BANK
    }
}
