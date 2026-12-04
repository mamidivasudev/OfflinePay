package com.offlinepay.app.ussd

import android.content.Context
import android.provider.Settings
import android.telephony.TelephonyManager
import kotlinx.coroutines.flow.StateFlow

data class NetworkReadiness(
    val isAirplaneMode: Boolean,
    val hasSimCard: Boolean,
    val hasMobileNetwork: Boolean
) {
    val firstBlockingError: UssdErrorKind?
        get() = when {
            isAirplaneMode -> UssdErrorKind.AIRPLANE_MODE
            !hasSimCard -> UssdErrorKind.NO_SIM
            !hasMobileNetwork -> UssdErrorKind.NO_MOBILE_NETWORK
            else -> null
        }
}

/**
 * SIM discovery, the user's remembered "bank SIM", and cellular readiness checks.
 * The selection itself lives in [SimSelectionStore] so every screen shares one truth.
 */
class SimSelectionManager(private val context: Context) {
    private val client = UssdClient(context)

    init {
        SimSelectionStore.init(context)
    }

    val sims: StateFlow<List<SimOption>> = SimSelectionStore.sims
    val selectedSub: StateFlow<Int?> = SimSelectionStore.selectedSub

    fun refreshSims() {
        val list = client.activeSims()
        SimSelectionStore.update(context, list.orEmpty(), authoritative = list != null)
    }

    /** Saves the user's SIM choice. [remember] keeps it across app restarts. */
    fun selectSim(sim: SimOption?, remember: Boolean = true) =
        SimSelectionStore.select(context, sim, remember)

    /** Use the remembered SIM, the only SIM, or ask. Call [refreshSims] first. */
    fun decide(): SimDecision =
        SimSelectionLogic.decide(SimSelectionStore.saved(), sims.value, client.hasPhoneStatePermission())

    fun hasCallPermission(): Boolean = client.hasCallPermission()

    fun hasPhoneStatePermission(): Boolean = client.hasPhoneStatePermission()

    fun checkNetworkReadiness(): NetworkReadiness {
        refreshSims() // never judge readiness from a stale SIM list (SIM swapped, permission changed)
        val airplane = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        } catch (_: Exception) {
            false
        }
        val tm = context.getSystemService(TelephonyManager::class.java)
        val active = sims.value

        // The default TelephonyManager only describes slot 0, so a dual-SIM phone with its only
        // SIM in slot 2 used to be reported as "No SIM". Trust the active-SIM list first.
        val hasSim = active.isNotEmpty() || anySimInserted(tm)

        val chosen = selectedSub.value
        val subs = when {
            chosen != null -> listOf(chosen)
            else -> active.map { it.subscriptionId }
        }
        val hasService = when {
            subs.isEmpty() -> tm.hasService()
            else -> subs.any { id -> tm?.createForSubscriptionId(id).hasService() }
        }
        return NetworkReadiness(
            isAirplaneMode = airplane,
            hasSimCard = hasSim,
            hasMobileNetwork = !airplane && hasSim && hasService
        )
    }

    @Suppress("DEPRECATION")
    private fun anySimInserted(tm: TelephonyManager?): Boolean {
        if (tm == null) return false
        val slots = maxOf(1, tm.phoneCount)
        return (0 until slots).any { slot ->
            val state = try {
                tm.getSimState(slot)
            } catch (_: Exception) {
                TelephonyManager.SIM_STATE_UNKNOWN
            }
            state != TelephonyManager.SIM_STATE_ABSENT && state != TelephonyManager.SIM_STATE_UNKNOWN
        }
    }

    /**
     * networkType needs READ_PHONE_STATE on Android 11+ and throws without it, which used to
     * crash the app before the permission prompt; fall back to the operator name instead.
     */
    private fun TelephonyManager?.hasService(): Boolean {
        if (this == null) return false
        val type = try {
            networkType
        } catch (_: SecurityException) {
            TelephonyManager.NETWORK_TYPE_UNKNOWN
        }
        return type != TelephonyManager.NETWORK_TYPE_UNKNOWN || networkOperatorName.orEmpty().isNotBlank()
    }
}
