package com.offlinepay.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlinepay.app.UssdViewModel
import com.offlinepay.app.ussd.UssdFeature
import com.offlinepay.app.ussd.UssdResponseHandler
import com.offlinepay.app.validation.InputValidator

enum class PayFlowMode(val feature: UssdFeature, val subtitle: String) {
    MOBILE(UssdFeature.PAY_MOBILE, "Send money to a 10-digit Indian mobile number via your bank's offline menu."),
    UPI_ID(UssdFeature.PAY_UPI_ID, "Send money to any UPI ID (VPA) via your bank's offline menu."),
    BANK_TRANSFER(UssdFeature.BANK_TRANSFER, "Transfer directly using bank account number and IFSC code.")
}

@Composable
fun PayTransferScreen(
    mode: PayFlowMode,
    vm: UssdViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var primaryInput by rememberSaveable(mode) { mutableStateOf("") }
    var confirmAccount by rememberSaveable(mode) { mutableStateOf("") }
    var ifsc by rememberSaveable(mode) { mutableStateOf("") }
    var amount by rememberSaveable(mode) { mutableStateOf("") }

    var showConfirm by rememberSaveable(mode) { mutableStateOf(false) }
    var initiatedOnce by rememberSaveable(mode) { mutableStateOf(false) }
    var blockedError by rememberSaveable(mode) { mutableStateOf<String?>(null) }

    val callUssd = rememberSimCaller(
        onLaunched = { feature ->
            initiatedOnce = true
            blockedError = null
            val masked = when (mode) {
                PayFlowMode.BANK_TRANSFER -> "${InputValidator.maskAccountNumber(primaryInput)} (${ifsc.trim().uppercase()})"
                PayFlowMode.MOBILE -> InputValidator.normalizeMobile(primaryInput)
                PayFlowMode.UPI_ID -> primaryInput.trim()
            }
            vm.recordTransactionInitiated(feature, masked, amount.trim())
        },
        onBlocked = { msg -> blockedError = msg }
    )

    val primaryValidation = when (mode) {
        PayFlowMode.MOBILE -> InputValidator.validateMobileNumber(primaryInput)
        PayFlowMode.UPI_ID -> InputValidator.validateUpiId(primaryInput)
        PayFlowMode.BANK_TRANSFER -> InputValidator.validateAccountNumber(primaryInput)
    }
    val confirmValidation = if (mode == PayFlowMode.BANK_TRANSFER) {
        InputValidator.validateConfirmAccountNumber(primaryInput, confirmAccount)
    } else null
    val ifscValidation = if (mode == PayFlowMode.BANK_TRANSFER) {
        InputValidator.validateIfsc(ifsc)
    } else null
    val amountValidation = InputValidator.validateAmount(amount)

    val allValid = primaryValidation.isValid &&
        amountValidation.isValid &&
        (confirmValidation?.isValid ?: true) &&
        (ifscValidation?.isValid ?: true)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = AppColors.AccentLavender,
        unfocusedBorderColor = Color(0x44FFFFFF),
        focusedLabelColor = AppColors.AccentLavender,
        unfocusedLabelColor = AppColors.TextSecondary,
        errorBorderColor = Color(0xFFFF8A80),
        errorLabelColor = Color(0xFFFF8A80),
        errorSupportingTextColor = Color(0xFFFFB4AB)
    )

    AppBackground(showSkyline = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    BackArrowIcon(color = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(mode.feature.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("No internet required. Mobile network required.", color = AppColors.TextSecondary, fontSize = 11.5.sp)
                }
            }

            BankSimSection(vm)

            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, fillColor = AppColors.GlassCardDeep) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(mode.subtitle, color = AppColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)

                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = { v ->
                            primaryInput = when (mode) {
                                PayFlowMode.MOBILE -> v.filter { it.isDigit() || it == '+' }.take(13)
                                PayFlowMode.BANK_TRANSFER -> v.filter { it.isDigit() }.take(18)
                                PayFlowMode.UPI_ID -> v.take(120)
                            }
                        },
                        label = {
                            Text(
                                when (mode) {
                                    PayFlowMode.MOBILE -> "10-digit Mobile Number"
                                    PayFlowMode.UPI_ID -> "Recipient UPI ID (e.g. name@bank)"
                                    PayFlowMode.BANK_TRANSFER -> "Bank Account Number"
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = when (mode) {
                                PayFlowMode.UPI_ID -> KeyboardType.Email
                                // Phone keypad also offers '+', which the mobile field accepts (+91...)
                                PayFlowMode.MOBILE -> KeyboardType.Phone
                                PayFlowMode.BANK_TRANSFER -> KeyboardType.Number
                            }
                        ),
                        isError = primaryInput.isNotEmpty() && !primaryValidation.isValid,
                        supportingText = {
                            if (primaryInput.isNotEmpty() && !primaryValidation.isValid) {
                                Text(primaryValidation.errorOrNull.orEmpty())
                            }
                        },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mode == PayFlowMode.BANK_TRANSFER) {
                        OutlinedTextField(
                            value = confirmAccount,
                            onValueChange = { v -> confirmAccount = v.filter { it.isDigit() }.take(18) },
                            label = { Text("Confirm Account Number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = confirmAccount.isNotEmpty() && !(confirmValidation?.isValid ?: true),
                            supportingText = {
                                if (confirmAccount.isNotEmpty() && !(confirmValidation?.isValid ?: true)) {
                                    Text(confirmValidation?.errorOrNull.orEmpty())
                                }
                            },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = ifsc,
                            onValueChange = { v -> ifsc = v.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(11) },
                            label = { Text("IFSC Code (e.g. SBIN0001234)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            isError = ifsc.isNotEmpty() && !(ifscValidation?.isValid ?: true),
                            supportingText = {
                                if (ifsc.isNotEmpty() && !(ifscValidation?.isValid ?: true)) {
                                    Text(ifscValidation?.errorOrNull.orEmpty())
                                }
                            },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { v -> if (v.length <= 11) amount = v.filter { it.isDigit() || it == '.' } },
                        label = { Text("Amount (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = amount.isNotEmpty() && !amountValidation.isValid,
                        supportingText = {
                            if (amount.isNotEmpty() && !amountValidation.isValid) {
                                Text(amountValidation.errorOrNull.orEmpty())
                            }
                        },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Copy helper so user can easily paste into the native USSD popup
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val copyText = when (mode) {
                            PayFlowMode.MOBILE -> InputValidator.normalizeMobile(primaryInput)
                            PayFlowMode.UPI_ID -> primaryInput.trim()
                            PayFlowMode.BANK_TRANSFER -> primaryInput.trim()
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x1EFFFFFF))
                                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
                                .clickable(enabled = primaryValidation.isValid) {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm.setPrimaryClip(ClipData.newPlainText("Recipient", copyText))
                                    Toast.makeText(context, "Recipient copied for pasting", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "Copy recipient",
                                color = if (primaryValidation.isValid) Color.White else Color(0x66FFFFFF),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            blockedError?.let { err ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = Color(0x28FF5252),
                    borderColor = Color(0x55FF8A80)
                ) {
                    Text(err, color = Color(0xFFFFB4AB), fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                }
            }

            if (initiatedOnce) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = Color(0x28F59E0B),
                    borderColor = Color(0x55F59E0B)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            UssdResponseHandler.UNVERIFIED_STATUS_MESSAGE,
                            color = Color(0xFFFDE68A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "If the direct shortcut did not work on your bank or operator, open the main banking menu instead.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(50))
                                .clickable { callUssd(UssdFeature.MAIN_MENU) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Open Main Banking Menu", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Explicit confirmation button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (allValid) Brush.horizontalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd))
                        else Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x22FFFFFF)))
                    )
                    .border(1.dp, if (allValid) Color(0x55FFFFFF) else Color(0x1EFFFFFF), RoundedCornerShape(50))
                    .clickable {
                        if (!allValid) {
                            Toast.makeText(context, "Complete all required fields first", Toast.LENGTH_SHORT).show()
                        } else {
                            showConfirm = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PhoneIcon(color = if (allValid) Color.White else Color(0x66FFFFFF), modifier = Modifier.size(18.dp))
                    Text(
                        "Review & Continue",
                        color = if (allValid) Color.White else Color(0x66FFFFFF),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showConfirm) {
        val maskedTarget = when (mode) {
            PayFlowMode.MOBILE -> InputValidator.normalizeMobile(primaryInput)
            PayFlowMode.UPI_ID -> primaryInput.trim()
            PayFlowMode.BANK_TRANSFER -> "${InputValidator.maskAccountNumber(primaryInput)} • ${ifsc.trim().uppercase()}"
        }
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = Color(0xFF1B164A),
            titleContentColor = Color.White,
            textContentColor = AppColors.TextSecondary,
            title = { Text("Confirm Payment Details", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Action: ${mode.feature.title}", color = Color.White)
                    Text("To: $maskedTarget", color = Color.White)
                    Text("Amount: ₹${amount.trim()}", color = AppColors.Gold, fontWeight = FontWeight.Bold)
                    Text(
                        "You will enter your UPI PIN only inside your phone's native USSD window. OfflinePay never sees or stores your PIN.",
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    callUssd(mode.feature)
                }) { Text("Proceed to Pay", color = AppColors.AccentLavender, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel", color = Color.White) }
            }
        )
    }
}
