package com.offlinepay.app.ussd

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide holder of the SIM list and the user's chosen "bank SIM".
 *
 * There used to be one selection per [SimSelectionManager] instance, so the SIM chips on the
 * Home screen and the SIM pop-up used by every other button never knew about each other, and
 * nothing survived a restart. This single store is shared by all of them, and the choice is
 * saved in SharedPreferences when the user asks to remember it.
 *
 * Only a SIM *identifier* is stored. Never a number, PIN or account detail.
 */
object SimSelectionStore {
    private const val PREFS = "offlinepay_sim_prefs"
    private const val KEY_SUB = "bank_sub_id"
    private const val KEY_SLOT = "bank_slot"
    private const val KEY_CARRIER = "bank_carrier"

    private val lock = Any()
    private var prefs: SharedPreferences? = null

    /** The user's choice, possibly not persisted (when "remember" was off). */
    private var current: SavedSim? = null

    private val _sims = MutableStateFlow<List<SimOption>>(emptyList())
    val sims: StateFlow<List<SimOption>> = _sims.asStateFlow()

    /** Subscription id of the chosen SIM, only while that SIM is actually inserted. */
    private val _selectedSub = MutableStateFlow<Int?>(null)
    val selectedSub: StateFlow<Int?> = _selectedSub.asStateFlow()

    fun init(context: Context) = synchronized(lock) {
        if (prefs != null) return@synchronized
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        if (p.contains(KEY_SUB)) {
            current = SavedSim(
                subscriptionId = p.getInt(KEY_SUB, -1),
                slotIndex = p.getInt(KEY_SLOT, -1),
                carrier = p.getString(KEY_CARRIER, "").orEmpty()
            )
        }
    }

    fun saved(): SavedSim? = synchronized(lock) { current }

    /**
     * Publishes a fresh SIM list. [authoritative] is false when the list could not be read
     * (permission missing): in that case the remembered choice is left alone instead of being
     * wiped just because we could not see the SIMs.
     */
    fun update(context: Context, active: List<SimOption>, authoritative: Boolean) = synchronized(lock) {
        init(context)
        _sims.value = active
        if (!authoritative) return@synchronized

        val cur = current
        val match = SimSelectionLogic.match(cur, active)
        when {
            match == null -> {
                if (cur != null) { // the remembered SIM was removed or swapped: forget it, ask again
                    current = null
                    clearPrefs()
                }
                _selectedSub.value = null
            }
            else -> {
                if (cur != null && cur.subscriptionId != match.subscriptionId) {
                    current = match.toSaved() // same SIM, new subscription id
                    if (prefs?.contains(KEY_SUB) == true) writePrefs(match.toSaved())
                }
                _selectedSub.value = match.subscriptionId
            }
        }
    }

    /** Records the user's choice. With [remember] it survives app restarts. */
    fun select(context: Context, sim: SimOption?, remember: Boolean) = synchronized(lock) {
        init(context)
        if (sim == null) {
            current = null
            clearPrefs()
            _selectedSub.value = null
            return@synchronized
        }
        current = sim.toSaved()
        _selectedSub.value = sim.subscriptionId
        if (remember) writePrefs(sim.toSaved()) else clearPrefs()
    }

    private fun writePrefs(s: SavedSim) {
        prefs?.edit()
            ?.putInt(KEY_SUB, s.subscriptionId)
            ?.putInt(KEY_SLOT, s.slotIndex)
            ?.putString(KEY_CARRIER, s.carrier)
            ?.apply()
    }

    private fun clearPrefs() {
        prefs?.edit()?.remove(KEY_SUB)?.remove(KEY_SLOT)?.remove(KEY_CARRIER)?.apply()
    }
}
