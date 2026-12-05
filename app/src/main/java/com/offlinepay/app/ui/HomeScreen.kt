package com.offlinepay.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.offlinepay.app.UssdUiState
import com.offlinepay.app.UssdViewModel
import com.offlinepay.app.lock.AppLockManager
import com.offlinepay.app.lock.BiometricAvailability
import com.offlinepay.app.ussd.SimOption
import com.offlinepay.app.ussd.UssdFeature

private val LightBg = Color(0xFFFAF9FF)
private val LightCard = Color(0xFFF3F0FF)
private val LightTile = Color(0xFFF7F5FF)
private val LightBorder = Color(0xFFE7E2F8)
private val InkDark = Color(0xFF1A1538)
private val InkMuted = Color(0xFF5D5875)
private val BrandPurple = Color(0xFF6B2CF5)

@Composable
fun HomeScreen(
    vm: UssdViewModel,
    showNoScreenLockBanner: Boolean = false,
    onDismissNoScreenLockBanner: () -> Unit = {},
    onScan: () -> Unit,
    onOpenPayFlow: (PayFlowMode) -> Unit,
    onOpenServices: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val sims by vm.sims.collectAsStateWithLifecycle()
    val selectedSub by vm.selectedSub.collectAsStateWithLifecycle()

    var showHowItWorks by remember { mutableStateOf(false) }
    var blockedError by remember { mutableStateOf<String?>(null) }
    var showSimPicker by remember { mutableStateOf(false) }
    var openMenuAfterPick by remember { mutableStateOf(false) }
    var phoneStateGranted by remember { mutableStateOf(vm.hasPhoneStatePermission()) }
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    var installedUpiApps by remember { mutableStateOf(UpiAppLauncher.installedApps(context)) }
    var wasDialogOverMenu by remember { mutableStateOf(false) }

    LaunchedEffect(state, windowInfo.isWindowFocused) {
        if (state is UssdUiState.Menu) {
            if (!windowInfo.isWindowFocused) {
                wasDialogOverMenu = true
            } else if (wasDialogOverMenu) {
                wasDialogOverMenu = false
                vm.reset()
            }
        } else {
            wasDialogOverMenu = false
        }
    }

    val callUssd = rememberSimCaller(
        onLaunched = { feature ->
            blockedError = null
            vm.recordTransactionInitiated(feature, feature.title, null)
        },
        onBlocked = { msg -> blockedError = msg }
    )

    fun openMenuWithSim() {
        if (vm.needsSimChoice()) {
            openMenuAfterPick = true
            showSimPicker = true
        } else {
            vm.openMenu()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        phoneStateGranted = vm.hasPhoneStatePermission()
        vm.refreshSims()
        if (vm.hasCallPermission()) openMenuWithSim() else vm.onCallPermissionDenied()
    }

    val phoneStateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        phoneStateGranted = granted
        if (granted && vm.needsSimChoice()) showSimPicker = true
    }

    LaunchedEffect(Unit) {
        vm.refreshSims()
        phoneStateGranted = vm.hasPhoneStatePermission()
        if (!vm.simPromptShown) {
            if (!phoneStateGranted) {
                vm.simPromptShown = true
                phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            } else if (vm.needsSimChoice()) {
                vm.simPromptShown = true
                showSimPicker = true
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                phoneStateGranted = vm.hasPhoneStatePermission()
                vm.refreshSims()
                installedUpiApps = UpiAppLauncher.installedApps(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HomeLightContent(
            modifier = Modifier.fillMaxSize(),
            state = state,
            sims = sims,
            selectedSub = selectedSub,
            phoneStateGranted = phoneStateGranted,
            blockedError = blockedError,
            showNoScreenLockBanner = showNoScreenLockBanner,
            onDismissNoScreenLockBanner = onDismissNoScreenLockBanner,
            installedUpiApps = installedUpiApps,
            onOpenUpiApp = { app -> UpiAppLauncher.openApp(context, app) },
            onOpenInfo = { showHowItWorks = true },
            onScan = onScan,
            onOpenServices = onOpenServices,
            onChooseSim = { sim -> vm.selectSim(sim, remember = true) },
            onAllowPhone = {
                phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            },
            onCallFeature = callUssd,
            onCallMainMenu = {
                if (vm.hasCallPermission() && vm.hasPhoneStatePermission()) {
                    openMenuWithSim()
                } else {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE)
                    )
                }
            }
        )
    }

    if (showSimPicker && sims.size > 1) {
        SimPickerDialog(
            title = "Choose your bank SIM",
            sims = sims,
            selectedSub = selectedSub,
            showRemember = true,
            onPick = { sim, remember ->
                vm.selectSim(sim, remember)
                showSimPicker = false
                if (openMenuAfterPick) {
                    openMenuAfterPick = false
                    vm.openMenu()
                }
            },
            onDismiss = {
                showSimPicker = false
                openMenuAfterPick = false
            }
        )
    }

    if (showHowItWorks) {
        val availability = remember(showHowItWorks) { AppLockManager.canAuthenticate(context) }
        val hasDeviceLock = availability == BiometricAvailability.AVAILABLE
        var lockEnabled by remember(showHowItWorks) { mutableStateOf(AppLockManager.isLockEnabled(context)) }
        var lockToggleError by remember(showHowItWorks) { mutableStateOf<String?>(null) }
        val activity = context as? FragmentActivity

        AlertDialog(
            onDismissRequest = { showHowItWorks = false },
            containerColor = Color.White,
            titleContentColor = InkDark,
            textContentColor = InkMuted,
            title = { Text("How OfflinePay works", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "1. Choose Scan & Pay, Pay Mobile, Pay UPI ID, Bank Transfer, or a quick service.\n" +
                            "2. Verify recipient details and confirm before opening your bank's USSD menu.\n" +
                            "3. Enter your UPI PIN only inside your phone's native USSD window.\n" +
                            "4. OfflinePay works without internet, using your bank-registered SIM.\n" +
                            "5. If any direct shortcut is unsupported by your bank/operator, use Call *99# Main Menu."
                    )
                    HorizontalDivider(color = LightBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("App Lock", color = InkDark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (hasDeviceLock) "Ask for fingerprint, face or phone PIN on open"
                                else "Set a phone screen lock to manage App Lock.",
                                color = InkMuted,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Switch(
                            checked = if (hasDeviceLock) lockEnabled else true,
                            enabled = hasDeviceLock,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled) {
                                    AppLockManager.setLockEnabled(context, true)
                                    AppLockManager.markUnlocked()
                                    lockEnabled = true
                                    lockToggleError = null
                                } else if (activity != null) {
                                    AppLockManager.authenticate(
                                        activity = activity,
                                        onSuccess = {
                                            AppLockManager.setLockEnabled(context, false)
                                            lockEnabled = false
                                            lockToggleError = null
                                        },
                                        onError = { msg -> lockToggleError = msg }
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BrandPurple
                            )
                        )
                    }
                    lockToggleError?.let { err ->
                        Text(err, color = Color(0xFFB91C1C), fontSize = 11.5.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHowItWorks = false }) {
                    Text("Got it", color = BrandPurple, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HomeLightContent(
    modifier: Modifier = Modifier,
    state: UssdUiState,
    sims: List<SimOption>,
    selectedSub: Int?,
    phoneStateGranted: Boolean,
    blockedError: String?,
    showNoScreenLockBanner: Boolean,
    onDismissNoScreenLockBanner: () -> Unit,
    installedUpiApps: List<UpiApp>,
    onOpenUpiApp: (UpiApp) -> Unit,
    onOpenInfo: () -> Unit,
    onScan: () -> Unit,
    onOpenServices: () -> Unit,
    onChooseSim: (SimOption) -> Unit,
    onAllowPhone: () -> Unit,
    onCallFeature: (UssdFeature) -> Unit,
    onCallMainMenu: () -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Pinned Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    QrScanIcon(color = Color.White, modifier = Modifier.size(18.dp))
                }
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = InkDark, fontWeight = FontWeight.Bold)) { append("Offline") }
                        withStyle(SpanStyle(color = BrandPurple, fontWeight = FontWeight.Bold)) { append("Pay") }
                    },
                    fontSize = 22.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(LightCard)
                    .border(1.dp, LightBorder, CircleShape)
                    .clickable(onClick = onOpenInfo),
                contentAlignment = Alignment.Center
            ) {
                InfoCircleIcon(color = InkDark, modifier = Modifier.size(18.dp))
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {

        // Hero Row (Left text + Right phone illustration)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "No Internet.\nJust Pay.",
                    color = InkDark,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 26.sp
                )
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = InkMuted)) { append("Stay Connected. Pay Offline.\nUse your bank's ") }
                        withStyle(SpanStyle(color = InkDark, fontWeight = FontWeight.Bold)) { append("*99#") }
                        withStyle(SpanStyle(color = InkMuted)) { append(" (USSD).") }
                    },
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LightCard)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SignalBarsIcon(modifier = Modifier.size(14.dp))
                    Text(
                        "Works on mobile network",
                        color = BrandPurple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            LightHeroIllustration(modifier = Modifier.size(width = 120.dp, height = 108.dp))
        }

        // 3-Column Feature Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LightCard)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LightFeatureStripItem(
                modifier = Modifier.weight(1f),
                icon = { WifiOffIcon(color = BrandPurple, modifier = Modifier.size(17.dp)) },
                label = "No Internet\nNeeded"
            )
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(LightBorder))
            LightFeatureStripItem(
                modifier = Modifier.weight(1f),
                icon = { ShieldCheckIcon(color = BrandPurple, modifier = Modifier.size(17.dp)) },
                label = "Bank-Grade\nSecurity"
            )
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(LightBorder))
            LightFeatureStripItem(
                modifier = Modifier.weight(1f),
                icon = { BoltIcon(color = BrandPurple, modifier = Modifier.size(17.dp)) },
                label = "Fast &\nReliable"
            )
        }

        // Dual-SIM Inline Selector (if 2+ SIMs) or permission prompt
        if (sims.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LightCard)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Bank SIM",
                    color = InkDark,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sims.forEach { sim ->
                        val isSelected = sim.subscriptionId == selectedSub
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onChooseSim(sim) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) Modifier.background(BrandPurple)
                                        else Modifier.border(1.5.dp, InkMuted, CircleShape)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    CheckIcon(color = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                            Column {
                                Text(
                                    sim.slotLabel,
                                    color = InkDark,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    sim.carrier,
                                    color = InkMuted,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else if (!phoneStateGranted) {
            FilterChip(
                selected = false,
                onClick = onAllowPhone,
                label = { Text("Using dual SIM? Allow phone access to choose SIM", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(containerColor = LightCard, labelColor = InkDark)
            )
        }

        // Subtle theme-matched divider line above Banking Services
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0xFFD8CEFF), Color.Transparent)
                    )
                )
        )

        // Banking Services Header (no All Services link)
        if (showNoScreenLockBanner) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFFBEB))
                    .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Set a screen lock on your phone to protect OfflinePay.",
                    color = Color(0xFF92400E),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Dismiss",
                    color = BrandPurple,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onDismissNoScreenLockBanner)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Banking Services", color = InkDark, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        // 3x3 Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightServiceTile(
                title = "Check\nBank Balance",
                modifier = Modifier.weight(1f),
                icon = { BalanceWalletIcon(color = Color(0xFF16A34A), modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.CHECK_BALANCE) }
            )
            LightServiceTile(
                title = "Pay Mobile\nNumber",
                modifier = Modifier.weight(1f),
                icon = { MobilePayIcon(color = BrandPurple, modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.PAY_MOBILE) }
            )
            LightServiceTile(
                title = "Pay UPI ID",
                modifier = Modifier.weight(1f),
                icon = { UpiArrowIcon(modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.PAY_UPI_ID) }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightServiceTile(
                title = "Bank Transfer\n(A/c + IFSC)",
                modifier = Modifier.weight(1f),
                icon = { BankBuildingIcon(color = Color(0xFF2563EB), modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.BANK_TRANSFER) }
            )
            // Center Primary Gradient Scan & Pay Tile
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(Color(0xFFBAE6FD), Color(0xFF93C5FD), Color(0xFFE0F2FE))
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable(onClick = onScan)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                QrScanIcon(color = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    "Scan & Pay",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            LightServiceTile(
                title = "Transaction\nHistory",
                modifier = Modifier.weight(1f),
                icon = { HistoryClockIcon(color = BrandPurple, modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.TRANSACTION_HISTORY) }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightServiceTile(
                title = "Banking\nSettings",
                modifier = Modifier.weight(1f),
                icon = { GearIcon(color = Color(0xFF06B6D4), modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.BANKING_SETTINGS) }
            )
            LightServiceTile(
                title = "Manage\nUPI PIN",
                modifier = Modifier.weight(1f),
                icon = { PinLockIcon(color = Color(0xFFE11D48), modifier = Modifier.size(22.dp)) },
                onClick = { onCallFeature(UssdFeature.MANAGE_UPI_PIN) }
            )
            val isLoading = state is UssdUiState.Loading
            LightServiceTile(
                title = if (isLoading) "Calling *99#…" else "Main Menu\n(Call *99#)",
                modifier = Modifier.weight(1f),
                icon = { PhoneIcon(color = AppColors.Green, modifier = Modifier.size(22.dp)) },
                onClick = { if (!isLoading) onCallMainMenu() }
            )
        }

        // Open your UPI app row (shown only when at least one supported UPI app is installed)
        if (installedUpiApps.isNotEmpty()) {
            val activeSim = sims.firstOrNull { it.subscriptionId == selectedSub } ?: sims.singleOrNull()
            val showJioHint = activeSim?.mayNotSupportBanking == true
            val context = LocalContext.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (showJioHint) {
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFFFFBEB))
                                .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        } else {
                            Modifier
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showJioHint) {
                    Text(
                        "*99# may not work on your SIM. Use a UPI app when online.",
                        color = Color(0xFF92400E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Open your UPI app",
                            color = InkDark,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "(Internet required)",
                            color = Color(0xFFE11D48),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                val upiRowScroll = rememberScrollState()
                val scope = rememberCoroutineScope()
                val nudgeTransition = rememberInfiniteTransition(label = "upiSwipeHint")
                val nudgeDp by nudgeTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 4f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 650),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "upiChevronNudge"
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(upiRowScroll),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    installedUpiApps.forEach { app ->
                        val iconBitmap = remember(app.packageName) {
                            UpiAppLauncher.loadAppIcon(context, app.packageName)
                        }
                        Column(
                            modifier = Modifier
                                .width(80.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, LightBorder, RoundedCornerShape(16.dp))
                                .clickable { onOpenUpiApp(app) }
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.name,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LightCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        app.name.take(1),
                                        color = BrandPurple,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                app.name,
                                color = InkDark,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    }
                    if (upiRowScroll.canScrollBackward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.94f))
                                .border(1.dp, LightBorder, CircleShape)
                                .clickable { scope.launch { upiRowScroll.animateScrollBy(-220f) } },
                            contentAlignment = Alignment.Center
                        ) {
                            ChevronRightIcon(
                                color = BrandPurple,
                                modifier = Modifier
                                    .size(16.dp)
                                    .offset { IntOffset(-nudgeDp.dp.roundToPx(), 0) }
                                    .graphicsLayer { rotationZ = 180f }
                            )
                        }
                    }
                    if (upiRowScroll.canScrollForward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.94f))
                                .border(1.dp, LightBorder, CircleShape)
                                .clickable { scope.launch { upiRowScroll.animateScrollBy(220f) } },
                            contentAlignment = Alignment.Center
                        ) {
                            ChevronRightIcon(
                                color = BrandPurple,
                                modifier = Modifier
                                    .size(16.dp)
                                    .offset { IntOffset(nudgeDp.dp.roundToPx(), 0) }
                            )
                        }
                    }
                }
            }
        }

        // Important Note Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LightCard)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfoCircleIcon(color = InkDark, modifier = Modifier.size(18.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = InkDark, fontWeight = FontWeight.Bold)) { append("Important: ") }
                    withStyle(SpanStyle(color = InkMuted)) {
                        append("Complete the transaction on your phone's USSD screen and confirm the status with your bank.")
                    }
                },
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }

        blockedError?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFEE2E2))
                    .padding(12.dp)
            ) {
                Text(err, color = Color(0xFFB91C1C), fontSize = 12.sp)
            }
        }

        when (val s = state) {
            UssdUiState.Idle -> Unit
            UssdUiState.Loading -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightCard)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = BrandPurple)
                Text("Waiting for the network…", color = InkDark, fontSize = 13.sp)
            }
            is UssdUiState.Error -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFEE2E2))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(s.message, color = Color(0xFFB91C1C), fontSize = 12.sp)
                OutlinedButton(onClick = { onCallFeature(UssdFeature.MAIN_MENU) }) {
                    Text("Call *99# directly instead", color = InkDark)
                }
            }
            is UssdUiState.Menu -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightCard)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(s.rawText, color = InkDark, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            }
        }
            }
        }
    }
}

@Composable
private fun LightFeatureStripItem(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    label: String
) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(
            text = label,
            color = InkDark,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LightServiceTile(
    title: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val tileShape = RoundedCornerShape(16.dp)
    val shineBorder = Brush.linearGradient(
        listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE), Color(0xFF93C5FD))
    )
    Box(
        modifier = modifier
            .height(74.dp)
            .clip(tileShape)
            .background(LightTile)
            .border(1.3.dp, shineBorder, tileShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFFBBF24))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(badge, color = InkDark, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = InkDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
