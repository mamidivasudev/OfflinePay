package com.offlinepay.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.offlinepay.app.UssdViewModel
import com.offlinepay.app.ussd.CarrierSupport
import com.offlinepay.app.ussd.SimOption
import kotlinx.coroutines.delay

/**
 * Dialog that asks which SIM is registered with the user's bank.
 * "Remember my choice" is on by default so the question is only asked once.
 */
@Composable
fun SimPickerDialog(
    title: String,
    sims: List<SimOption>,
    selectedSub: Int?,
    showRemember: Boolean,
    onPick: (sim: SimOption, remember: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var keepChoice by rememberSaveable { mutableStateOf(true) }
    var pickedSim by remember { mutableStateOf<SimOption?>(null) }

    LaunchedEffect(pickedSim) {
        val sim = pickedSim ?: return@LaunchedEffect
        delay(320)
        onPick(sim, keepChoice)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B164A),
        titleContentColor = Color.White,
        textContentColor = AppColors.TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "This phone has two SIMs. Pick the one registered with your bank. " +
                        "*99# banking only works on that SIM.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                sims.forEach { sim ->
                    val isJustPicked = pickedSim?.subscriptionId == sim.subscriptionId
                    val isSelected = isJustPicked || (pickedSim == null && sim.subscriptionId == selectedSub)
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                when {
                                    isJustPicked -> AppColors.Green.copy(alpha = 0.16f)
                                    isSelected -> Color(0x338B3DFF)
                                    else -> AppColors.GlassFill
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isJustPicked -> AppColors.Green
                                    isSelected -> AppColors.AccentLavender
                                    else -> AppColors.GlassBorder
                                },
                                shape
                            )
                            .clickable(enabled = pickedSim == null) { pickedSim = sim }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SimCardIcon(modifier = Modifier.size(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sim.carrier, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(sim.slotLabel, color = AppColors.TextSecondary, fontSize = 12.sp)
                            if (sim.mayNotSupportBanking) {
                                Text(CarrierSupport.SHORT_WARNING, color = Color(0xFFFDE68A), fontSize = 11.5.sp)
                            }
                        }
                        if (isJustPicked) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.Green),
                                contentAlignment = Alignment.Center
                            ) {
                                CheckIcon(color = Color.White, modifier = Modifier.size(12.dp))
                            }
                        } else if (isSelected) {
                            CheckIcon(color = AppColors.AccentLavender, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (showRemember) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { keepChoice = !keepChoice },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = keepChoice,
                            onCheckedChange = { keepChoice = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = AppColors.PurpleStart,
                                uncheckedColor = AppColors.TextSecondary,
                                checkmarkColor = Color.White
                            )
                        )
                        Text("Remember my choice", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White) }
        }
    )
}

/** Shows which SIM is used for banking and lets the user change it. Only meaningful with 2+ SIMs. */
@Composable
fun BankSimCard(
    sims: List<SimOption>,
    selectedSub: Int?,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = sims.firstOrNull { it.subscriptionId == selectedSub }
    val needsChoice = current == null
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onChoose),
        cornerRadius = 14.dp,
        fillColor = if (needsChoice) Color(0x28F59E0B) else AppColors.GlassFill,
        borderColor = if (needsChoice) Color(0x55F59E0B) else AppColors.GlassBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SimCardIcon(modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Bank SIM", color = AppColors.TextSecondary, fontSize = 11.sp)
                Text(
                    current?.label ?: "Choose the SIM linked to your bank",
                    color = if (needsChoice) Color(0xFFFDE68A) else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (current?.mayNotSupportBanking == true) {
                    Text(CarrierSupport.SHORT_WARNING, color = Color(0xFFFDE68A), fontSize = 11.5.sp)
                }
            }
            Text(
                if (needsChoice) "Choose" else "Change",
                color = AppColors.AccentLavender,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Asks for phone access, without which the app cannot see how many SIMs the phone has. */
@Composable
fun SimPermissionCard(onAllow: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onAllow),
        cornerRadius = 14.dp,
        fillColor = Color(0x28F59E0B),
        borderColor = Color(0x55F59E0B)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SimCardIcon(modifier = Modifier.size(22.dp))
            Text(
                "Allow phone access so OfflinePay can detect your SIM cards.",
                color = Color(0xFFFDE68A),
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f)
            )
            Text("Allow", color = AppColors.AccentLavender, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Self-contained "Bank SIM" row for screens other than Home: appears only on dual-SIM phones
 * and opens the picker itself. The choice is shared app-wide and remembered.
 */
@Composable
fun BankSimSection(vm: UssdViewModel, modifier: Modifier = Modifier) {
    val sims by vm.sims.collectAsStateWithLifecycle()
    val selectedSub by vm.selectedSub.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refreshSims() }

    if (sims.size > 1) {
        BankSimCard(sims = sims, selectedSub = selectedSub, onChoose = { showPicker = true }, modifier = modifier)
    }
    if (showPicker && sims.size > 1) {
        SimPickerDialog(
            title = "Choose your bank SIM",
            sims = sims,
            selectedSub = selectedSub,
            showRemember = true,
            onPick = { sim, remember ->
                vm.selectSim(sim, remember)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}
