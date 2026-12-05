package com.offlinepay.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlinepay.app.UssdViewModel
import com.offlinepay.app.qr.UpiPayment
import com.offlinepay.app.ussd.UssdFeature

private fun copy(context: Context, label: String, value: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun PaymentScreen(payment: UpiPayment, vm: UssdViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var copied by rememberSaveable(payment.payeeId) { mutableStateOf(false) }
    var showConfirm by rememberSaveable(payment.payeeId) { mutableStateOf(false) }
    var onlinePaymentLaunched by rememberSaveable(payment.payeeId) { mutableStateOf(false) }
    var blockedError by rememberSaveable(payment.payeeId) { mutableStateOf<String?>(null) }

    val callUssd = rememberSimCaller(
        onLaunched = { feature ->
            blockedError = null
            vm.recordTransactionInitiated(feature, payment.payeeId, payment.amount)
        },
        onBlocked = { msg -> blockedError = msg }
    )

    AppBackground(showSkyline = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    BackArrowIcon(color = Color.White, modifier = Modifier.size(20.dp))
                }
                Text(
                    "Payee from QR",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Middle content (compact, sits naturally above Call/Done without stretching a gap)
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BankSimSection(vm)

                // Payee Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    fillColor = AppColors.GlassCardDeep,
                    borderColor = Color(0x389D7BFF)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // UPI ID + Copy pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QrCheckBadgeIcon(modifier = Modifier.size(40.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("UPI ID", color = AppColors.TextSecondary, fontSize = 11.sp)
                                Text(
                                    payment.payeeId,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (copied) Color(0x3322C55E) else Color(0x1EFFFFFF))
                                    .border(
                                        1.dp,
                                        if (copied) Color(0x8822C55E) else Color(0x55FFFFFF),
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        copy(context, "UPI ID", payment.payeeId)
                                        copied = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (copied) {
                                    CheckIcon(color = Color(0xFF86EFAC), modifier = Modifier.size(13.dp))
                                } else {
                                    CopyIcon(color = Color.White, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    if (copied) "Copied" else "Copy",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (payment.payeeName != null || payment.amount != null || payment.note != null || payment.reference != null) {
                            HorizontalDivider(color = Color(0x22FFFFFF))
                        }

                        payment.payeeName?.let { name ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PersonAvatarIcon(modifier = Modifier.size(32.dp))
                                Column {
                                    Text(
                                        "Name in QR (not bank-verified)",
                                        color = AppColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        payment.amount?.let { amt -> ExtraField("Amount in QR (enter this in *99#)", "₹$amt") }
                        payment.note?.let { ExtraField("Note", it) }
                        payment.reference?.let { ExtraField("Reference", it) }
                    }
                }

                // Warning Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x38D97706))
                        .border(1.dp, Color(0x66F59E0B), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShieldWarningIcon(modifier = Modifier.size(24.dp))
                    Text(
                        "Payee details are read from the QR and are not verified. Check the recipient in your " +
                            "bank's *99# window before entering your PIN.",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }

                // How to pay
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BookGuideIcon(color = Color.White, modifier = Modifier.size(18.dp))
                    Text("How to pay", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    StepRow(1, isLast = false) {
                        Text(
                            buildAnnotatedString {
                                append("Tap ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append("Copy") }
                                append(" next to the UPI ID.")
                            },
                            color = AppColors.TextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                    StepRow(2, isLast = false) {
                        Text(
                            buildAnnotatedString {
                                append("Tap ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append("Call *99#") }
                                append(".")
                            },
                            color = AppColors.TextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                    StepRow(3, isLast = false) {
                        Text(
                            buildAnnotatedString {
                                append("The phone's window should open ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append("Send Money to UPI ID") }
                                append(". If it shows the main menu instead, choose ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append("Send Money") }
                                append(", then ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append("UPI ID") }
                                append(".")
                            },
                            color = AppColors.TextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                    StepRow(4, isLast = false) {
                        Text(
                            "When it asks for the UPI ID, long-press the box and paste.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                    StepRow(5, isLast = true) {
                        Text(
                            "Enter the amount and your UPI PIN in that window.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Operator note card
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InfoCircleIcon(color = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                        Text(
                            "The menu can differ by bank and operator, so follow what it shows.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                blockedError?.let { err ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        fillColor = Color(0x28FF5252),
                        borderColor = Color(0x55FF8A80)
                    ) {
                        Text(err, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                    }
                }

                if (onlinePaymentLaunched) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        fillColor = Color(0x14FFFFFF),
                        borderColor = Color(0x33FFFFFF)
                    ) {
                        Text(
                            "Check your UPI app or bank SMS to confirm the payment.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Pinned Bottom Action Buttons (always visible without scrolling)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)))
                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
                        .clickable {
                            if (!copied) {
                                copy(context, "UPI ID", payment.payeeId)
                                copied = true
                            }
                            showConfirm = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PhoneIcon(color = Color.White, modifier = Modifier.size(18.dp))
                        Text("Call *99#", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x14FFFFFF))
                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
                        .clickable {
                            if (UpiAppLauncher.payWithUpiIntent(context, payment)) {
                                onlinePaymentLaunched = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Pay with a UPI app (needs internet)",
                        color = AppColors.TextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CheckIcon(color = Color.White, modifier = Modifier.size(16.dp))
                        Text("Done", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = Color(0xFF1B164A),
            titleContentColor = Color.White,
            textContentColor = AppColors.TextSecondary,
            title = { Text("Confirm Payment Initiation", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Payee UPI ID: ${payment.payeeId}", color = Color.White)
                    payment.payeeName?.let { Text("Name in QR: $it", color = Color.White) }
                    payment.amount?.let { Text("Amount in QR: ₹$it", color = AppColors.Gold, fontWeight = FontWeight.Bold) }
                    Text(
                        "Verify the bank-registered recipient name and enter your UPI PIN only inside your phone's native USSD window.",
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    callUssd(UssdFeature.SCAN_AND_PAY)
                }) { Text("Proceed to Pay", color = AppColors.AccentLavender, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel", color = Color.White) }
            }
        )
    }
}

@Composable
private fun StepRow(number: Int, isLast: Boolean, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(AppColors.AccentLavender, AppColors.PurpleStart))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(number.toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color(0x448B3DFF))
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(top = 1.dp, bottom = if (isLast) 0.dp else 8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ExtraField(label: String, value: String) {
    Column {
        Text(label, color = AppColors.TextSecondary, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
