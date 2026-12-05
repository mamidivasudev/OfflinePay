package com.offlinepay.app.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
    AVAILABLE,
    NO_SCREEN_LOCK,
    UNAVAILABLE
}

/**
 * Manages App Lock state and device authentication (biometric or device PIN/pattern/password).
 * Keeps the unlocked state in plain process memory so process death always restarts locked.
 */
object AppLockManager {
    const val LOCK_GRACE_MS = 60_000L

    private const val PREFS = "offlinepay_lock"
    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_NO_LOCK_BANNER_DISMISSED = "no_lock_banner_dismissed"
    private const val ALLOWED_AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** Plain in-memory state; intentionally never saved in SavedState / Bundle. */
    var isUnlocked by mutableStateOf(false)
        private set

    var isLocked by mutableStateOf(false)
        private set

    var lastStopElapsedMs: Long? = null

    fun isLockEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_APP_LOCK_ENABLED, true)

    fun setLockEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    fun isNoScreenLockBannerDismissed(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_NO_LOCK_BANNER_DISMISSED, false)

    fun dismissNoScreenLockBanner(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_NO_LOCK_BANNER_DISMISSED, true).apply()
    }

    /** Pure locking decision for unit testing and lifecycle checks. */
    fun shouldLock(
        enabled: Boolean,
        onboardingDone: Boolean,
        unlockedFlag: Boolean,
        lastStopMs: Long?,
        nowMs: Long,
        graceMs: Long = LOCK_GRACE_MS
    ): Boolean {
        if (!enabled || !onboardingDone) return false
        if (!unlockedFlag) return true
        return lastStopMs != null && (nowMs - lastStopMs) > graceMs
    }

    fun canAuthenticate(context: Context): BiometricAvailability {
        return try {
            when (BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)) {
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NO_SCREEN_LOCK
                else -> BiometricAvailability.UNAVAILABLE
            }
        } catch (_: Exception) {
            BiometricAvailability.UNAVAILABLE
        }
    }

    /** Evaluates whether the app should lock on foregrounding and updates [isLocked]/[isUnlocked]. */
    fun evaluateOnStart(
        context: Context,
        onboardingDone: Boolean,
        nowMs: Long
    ): BiometricAvailability {
        val availability = canAuthenticate(context)
        val lockNeeded = shouldLock(
            enabled = isLockEnabled(context),
            onboardingDone = onboardingDone,
            unlockedFlag = isUnlocked,
            lastStopMs = lastStopElapsedMs,
            nowMs = nowMs
        )
        if (!lockNeeded || availability != BiometricAvailability.AVAILABLE) {
            isLocked = false
            isUnlocked = true
        } else {
            isUnlocked = false
            isLocked = true
        }
        return availability
    }

    fun markUnlocked() {
        isUnlocked = true
        isLocked = false
    }

    fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val message = when (errorCode) {
                        BiometricPrompt.ERROR_LOCKOUT ->
                            "Too many failed attempts. Wait 30 seconds and tap Unlock."
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                            "Too many attempts. Biometric unlock is disabled; tap Unlock to use your phone PIN or password."
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON ->
                            "Authentication cancelled. Tap Unlock to continue."
                        else ->
                            errString.toString().ifBlank { "Unable to unlock. Tap Unlock to try again." }
                    }
                    onError(message)
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock OfflinePay")
            .setSubtitle("Use fingerprint, face or phone PIN")
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        prompt.authenticate(promptInfo)
    }
}
