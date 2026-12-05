package com.offlinepay.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.offlinepay.app.UssdViewModel
import com.offlinepay.app.ussd.CarrierSupport
import com.offlinepay.app.ussd.OnboardingStore

/**
 * First-run welcome: explains the app in one line, asks for phone access, lets the user pick
 * the SIM linked to their bank, and warns (never blocks) if that SIM may not support *99#.
 */
@Composable
fun WelcomeScreen(vm: UssdViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val sims by vm.sims.collectAsStateWithLifecycle()
    var granted by remember { mutableStateOf(vm.hasPhoneStatePermission()) }
    var chosenSub by rememberSaveable { mutableStateOf<Int?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        granted = ok
        vm.refreshSims()
    }
    LaunchedEffect(Unit) { vm.refreshSims() }

    // With a single SIM there is nothing to choose; it is simply the bank SIM.
    val chosen = sims.firstOrNull { it.subscriptionId == chosenSub } ?: sims.singleOrNull()
    val warn = chosen?.mayNotSupportBanking == true
    val hasOtherSim = warn && sims.size > 1

    fun finish(saveChoice: Boolean) {
        if (saveChoice && chosen != null) vm.selectSim(chosen, remember = true)
        OnboardingStore.markDone(context)
        onDone()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AppColors.BgTop, AppColors.BgMid, AppColors.BgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Welcome to OfflinePay", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(
            "Bank payments without internet, using your bank-registered SIM. " +
                "Your UPI PIN is only ever typed inside your phone's own USSD window.",
            color = AppColors.TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(4.dp))
        Text("Which SIM is linked to your bank?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)

        when {
            !granted -> {
                Text(
                    "Allow phone access so OfflinePay can see your SIM cards.",
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.PurpleStart),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Allow phone access", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            sims.isEmpty() -> Text(
                "No SIM card detected. You can insert one later; you can choose it in the app any time.",
                color = AppColors.TextSecondary,
                fontSize = 13.sp
            )
            else -> sims.forEach { sim ->
                val isChosen = sim.subscriptionId == chosen?.subscriptionId
                val shape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (isChosen) Color(0x338B3DFF) else AppColors.GlassFill)
                        .border(1.dp, if (isChosen) AppColors.AccentLavender else AppColors.GlassBorder, shape)
                        .clickable { chosenSub = sim.subscriptionId }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SimCardIcon(modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sim.carrier, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(sim.slotLabel, color = AppColors.TextSecondary, fontSize = 12.sp)
                    }
                    if (isChosen) CheckIcon(color = AppColors.AccentLavender, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (warn) {
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0x28F59E0B))
                    .border(1.dp, Color(0x55F59E0B), shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("This SIM may not work", color = Color(0xFFFDE68A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(CarrierSupport.LONG_WARNING, color = Color(0xFFFDE68A), fontSize = 12.5.sp, lineHeight = 18.sp)
                Text(CarrierSupport.ALTERNATIVE_HINT, color = Color(0xFFFDE68A), fontSize = 12.5.sp, lineHeight = 18.sp)
            }
        }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { finish(saveChoice = true) },
            enabled = chosen != null,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.PurpleStart),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                when {
                    !warn -> "Continue"
                    hasOtherSim -> "Continue with this SIM anyway"
                    else -> "Continue anyway"
                },
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        TextButton(onClick = { finish(saveChoice = false) }, modifier = Modifier.fillMaxWidth()) {
            Text("Skip for now", color = Color.White)
        }
    }
}
