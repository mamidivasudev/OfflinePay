package com.offlinepay.app.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.offlinepay.app.ussd.UssdFeature
import com.offlinepay.app.ussd.UssdResponseHandler

@Composable
fun BankingServicesScreen(
    vm: UssdViewModel,
    onOpenPayFlow: (PayFlowMode) -> Unit,
    onBack: () -> Unit
) {
    val lastStatus by vm.lastTransaction.collectAsStateWithLifecycle()
    var shortcutHelpFeature by remember { mutableStateOf<UssdFeature?>(null) }
    var blockedError by remember { mutableStateOf<String?>(null) }

    val callUssd = rememberSimCaller(
        onLaunched = { feature ->
            blockedError = null
            vm.recordTransactionInitiated(feature, feature.title, null)
            if (feature == UssdFeature.TRANSACTION_HISTORY) {
                shortcutHelpFeature = feature
            }
        },
        onBlocked = { msg -> blockedError = msg }
    )

    AppBackground(showSkyline = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Text("Offline Banking Services", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("No internet required. Mobile network required.", color = AppColors.TextSecondary, fontSize = 11.5.sp)
                }
            }

            BankSimSection(vm)

            blockedError?.let { err ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = Color(0x28FF5252),
                    borderColor = Color(0x55FF8A80)
                ) {
                    Text(err, color = Color(0xFFFFB4AB), fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                }
            }

            lastStatus?.let { status ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = Color(0x28F59E0B),
                    borderColor = Color(0x55F59E0B)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${status.feature.title}: ${status.maskedTarget}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(UssdResponseHandler.UNVERIFIED_STATUS_MESSAGE, color = Color(0xFFFDE68A), fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Open Main Menu",
                                color = AppColors.AccentLavender,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { callUssd(UssdFeature.MAIN_MENU) }
                            )
                            Text(
                                "Dismiss",
                                color = AppColors.TextSecondary,
                                fontSize = 12.5.sp,
                                modifier = Modifier.clickable { vm.clearLastTransaction() }
                            )
                        }
                    }
                }
            }

            Text("Send & Request Money", color = AppColors.AccentLavender, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

            ServiceRow(
                title = "Pay Mobile Number",
                subtitle = "Send money using a 10-digit mobile number",
                icon = { MobilePayIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.PAY_MOBILE) }
            )
            ServiceRow(
                title = "Pay UPI ID",
                subtitle = "Send money directly to a UPI ID (VPA)",
                icon = { AtSignIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.PAY_UPI_ID) }
            )
            ServiceRow(
                title = "Bank Transfer",
                subtitle = "Transfer using account number and IFSC",
                icon = { BankBuildingIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.BANK_TRANSFER) }
            )
            ServiceRow(
                title = "Request Money",
                subtitle = "Request payment through your bank's offline menu",
                icon = { RequestArrowIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.REQUEST_MONEY) }
            )

            Spacer(Modifier.height(4.dp))
            Text("Account & Security", color = AppColors.AccentLavender, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

            ServiceRow(
                title = "Check Bank Balance",
                subtitle = "Authenticate with your UPI PIN in the bank window",
                icon = { BalanceWalletIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.CHECK_BALANCE) }
            )
            ServiceRow(
                title = "Transaction History",
                subtitle = "View recent offline UPI transactions (operator dependent)",
                icon = { HistoryClockIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.TRANSACTION_HISTORY) }
            )
            ServiceRow(
                title = "Manage UPI PIN",
                subtitle = "Set, reset, or change your UPI PIN",
                icon = { PinLockIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.MANAGE_UPI_PIN) }
            )
            ServiceRow(
                title = "Banking Settings",
                subtitle = "Manage bank account, language, and profile",
                icon = { GearIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.BANKING_SETTINGS) }
            )
            ServiceRow(
                title = "Main Banking Menu",
                subtitle = "Fallback menu when direct shortcuts are not supported",
                icon = { PhoneIcon(color = Color.White) },
                onClick = { callUssd(UssdFeature.MAIN_MENU) }
            )

            Spacer(Modifier.height(12.dp))
        }
    }

    shortcutHelpFeature?.let { feature ->
        AlertDialog(
            onDismissRequest = { shortcutHelpFeature = null },
            containerColor = Color(0xFF1B164A),
            titleContentColor = Color.White,
            textContentColor = AppColors.TextSecondary,
            title = { Text(feature.title, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "If your bank or operator does not support this direct shortcut, tap Main Banking Menu below and select Transactions from your bank's menu."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    shortcutHelpFeature = null
                    callUssd(UssdFeature.MAIN_MENU)
                }) { Text("Open Main Menu", color = AppColors.AccentLavender) }
            },
            dismissButton = {
                TextButton(onClick = { shortcutHelpFeature = null }) { Text("Close", color = Color.White) }
            }
        )
    }
}

@Composable
private fun ServiceRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x288B3DFF))
                        .border(1.dp, Color(0x44B388FF), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = AppColors.TextSecondary, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            ChevronRightIcon(color = AppColors.TextSecondary)
        }
    }
}
