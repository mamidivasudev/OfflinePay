package com.offlinepay.app.ussd

import android.content.Context

/** Remembers that the first-run welcome screen has been completed or skipped. */
object OnboardingStore {
    private const val PREFS = "offlinepay_onboarding"
    private const val KEY_DONE = "welcome_done"

    fun isDone(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DONE, false)

    fun markDone(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DONE, true).apply()
    }
}
