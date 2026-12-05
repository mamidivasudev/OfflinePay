package com.offlinepay.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.offlinepay.app.ussd.SimDecision
import com.offlinepay.app.ussd.SimOption
import com.offlinepay.app.ussd.UssdClient
import com.offlinepay.app.ussd.UssdCodeRegistry
import com.offlinepay.app.ussd.UssdFeature
import com.offlinepay.app.ussd.UssdLaunchResult
import com.offlinepay.app.ussd.UssdResponseHandler
import com.offlinepay.app.ussd.UssdService

private val callPermissions = arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE)

private fun Context.has(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Returns a launcher `(UssdFeature) -> Unit` that checks network readiness, works out which
 * SIM to use, and starts the USSD session via [UssdService] (USSD codes are never hardcoded
 * in UI screens).
 *
 * SIM handling:
 *  - single SIM: used silently.
 *  - dual SIM, choice remembered and that SIM is still inserted: used silently.
 *  - dual SIM, no (valid) remembered choice: the user is asked once; "Remember my choice"
 *    is on by default and the answer is shared with every other screen.
 *  - SIMs cannot be listed (permission denied): the system dialer opens and asks by itself.
 */
@Composable
fun rememberSimCaller(
    onLaunched: (UssdFeature) -> Unit = {},
    onBlocked: (String) -> Unit = {}
): (UssdFeature) -> Unit {
    val context = LocalContext.current
    val ussdService = remember(context) { UssdService(context) }
    var permissionFeature by remember { mutableStateOf<UssdFeature?>(null) }
    var dialogFeature by remember { mutableStateOf<UssdFeature?>(null) }
    var choices by remember { mutableStateOf<List<SimOption>>(emptyList()) }

    // Double-tap guard: a banking code must never be dialled twice by accident.
    var lastLaunchMs by remember { mutableStateOf(0L) }
    fun tooSoon(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastLaunchMs < 3_000L) return true
        lastLaunchMs = now
        return false
    }

    fun launchWithSim(feature: UssdFeature, sim: SimOption?) {
        if (tooSoon()) return
        when (val res = ussdService.launchInteractiveSession(feature, sim)) {
            is UssdLaunchResult.Launched -> onLaunched(feature)
            is UssdLaunchResult.Blocked -> {
                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                onBlocked(res.message)
            }
        }
    }

    fun proceed(feature: UssdFeature) {
        // Permissions may have just changed, so look at the SIMs again before deciding.
        ussdService.simManager.refreshSims()

        val blocking = ussdService.checkPreconditions()
        if (blocking != null) {
            val msg = UssdResponseHandler.messageFor(blocking)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            onBlocked(msg)
            return
        }
        if (!callPermissions.all { context.has(it) }) {
            // Without phone permissions we cannot see or pick a SIM; the system dialer will ask.
            if (tooSoon()) return
            UssdClient.openDialer(context, UssdCodeRegistry.getCode(feature))
            onLaunched(feature)
            return
        }
        when (val decision = ussdService.simManager.decide()) {
            is SimDecision.Use -> launchWithSim(feature, decision.sim)
            SimDecision.Unknown -> launchWithSim(feature, null)
            is SimDecision.Ask -> {
                choices = decision.options
                dialogFeature = feature
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val f = permissionFeature ?: return@rememberLauncherForActivityResult
        permissionFeature = null
        proceed(f)
    }

    val askFeature = dialogFeature
    if (askFeature != null && choices.isNotEmpty()) {
        SimPickerDialog(
            title = "Choose SIM for ${askFeature.title}",
            sims = choices,
            selectedSub = null,
            showRemember = true,
            onPick = { sim, remember ->
                choices = emptyList()
                dialogFeature = null
                ussdService.simManager.selectSim(sim, remember)
                launchWithSim(askFeature, sim)
            },
            onDismiss = {
                choices = emptyList()
                dialogFeature = null
            }
        )
    }

    return { feature ->
        if (callPermissions.all { context.has(it) }) {
            proceed(feature)
        } else {
            permissionFeature = feature
            launcher.launch(callPermissions)
        }
    }
}
