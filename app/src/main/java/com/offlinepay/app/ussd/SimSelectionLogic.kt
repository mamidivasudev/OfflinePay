package com.offlinepay.app.ussd

/** One active SIM as reported by the platform. */
data class SimOption(val subscriptionId: Int, val slotIndex: Int, val carrier: String) {
    /** "SIM 1", "SIM 2" or "eSIM" when the SIM is not in a physical slot. */
    val slotLabel: String get() = if (slotIndex >= 0) "SIM ${slotIndex + 1}" else "eSIM"

    val label: String get() = "$slotLabel · $carrier"

    /** True for carriers reported not to support *99# (see [CarrierSupport]). Warning only. */
    val mayNotSupportBanking: Boolean get() = CarrierSupport.mayNotSupportUssdBanking(carrier)

    fun toSaved() = SavedSim(subscriptionId, slotIndex, carrier)
}

/** What we remember about the SIM the user picked as "linked to my bank". */
data class SavedSim(val subscriptionId: Int, val slotIndex: Int, val carrier: String)

sealed interface SimDecision {
    /** SIMs cannot be listed (no phone-state permission, or none active): let the system dialer decide. */
    data object Unknown : SimDecision

    /** Exactly one SIM, or the user's remembered choice is still inserted. */
    data class Use(val sim: SimOption) : SimDecision

    /** More than one SIM and no valid remembered choice: the user must pick. */
    data class Ask(val options: List<SimOption>) : SimDecision
}

/** Pure (Android-free) rules for matching a remembered SIM against the SIMs inserted now. */
object SimSelectionLogic {

    /**
     * Finds the remembered SIM among [active], or null if it is gone.
     * A banking app must never guess, so a changed carrier means "not the same SIM".
     */
    fun match(saved: SavedSim?, active: List<SimOption>): SimOption? {
        if (saved == null) return null
        active.firstOrNull { it.subscriptionId == saved.subscriptionId }?.let { return it }
        // Subscription ids can change when a SIM is re-inserted or the phone is reset.
        // Same slot + same carrier (and unambiguous) is still the same SIM.
        return active
            .filter { it.slotIndex == saved.slotIndex && it.carrier == saved.carrier }
            .singleOrNull()
    }

    fun decide(saved: SavedSim?, active: List<SimOption>, canListSims: Boolean): SimDecision = when {
        !canListSims || active.isEmpty() -> SimDecision.Unknown
        active.size == 1 -> SimDecision.Use(active[0])
        else -> match(saved, active)?.let { SimDecision.Use(it) } ?: SimDecision.Ask(active)
    }
}
