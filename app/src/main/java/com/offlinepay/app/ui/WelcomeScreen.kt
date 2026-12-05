package com.offlinepay.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.offlinepay.app.UssdViewModel
import com.offlinepay.app.ussd.CarrierSupport
import com.offlinepay.app.ussd.OnboardingStore

private val WLightBg = Color(0xFFFAF9FF)
private val WLightCard = Color(0xFFF3F0FF)
private val WLightBorder = Color(0xFFE7E2F8)
private val WSelectedFill = Color(0xFFEDE7FF)
private val WInkDark = Color(0xFF1A1538)
private val WInkMuted = Color(0xFF5D5875)
private val WBrandPurple = Color(0xFF6B2CF5)
private val WWarnFill = Color(0xFFFEF3C7)
private val WWarnBorder = Color(0xFFFCD34D)
private val WWarnText = Color(0xFF92400E)

/**
 * First-run welcome: explains the app, asks for phone access, lets the user pick the SIM
 * linked to their bank, and warns (never blocks) if that SIM may not support *99#.
 */
@Composable
fun WelcomeScreen(vm: UssdViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val sims by vm.sims.collectAsStateWithLifecycle()
    var granted by remember { mutableStateOf(vm.hasPhoneStatePermission()) }
    var chosenSub by rememberSaveable { mutableStateOf<Int?>(null) }
    var showInfo by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        granted = ok
        vm.refreshSims()
    }
    LaunchedEffect(Unit) { vm.refreshSims() }

    // The first SIM is pre-selected, as in the design; with a single SIM there is nothing to pick.
    val chosen = sims.firstOrNull { it.subscriptionId == chosenSub } ?: sims.firstOrNull()
    val warn = chosen?.mayNotSupportBanking == true
    val single = sims.size == 1

    fun finish(saveChoice: Boolean) {
        if (saveChoice && chosen != null) vm.selectSim(chosen, remember = true)
        OnboardingStore.markDone(context)
        onDone()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WLightBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header: logo + wordmark + info button (same as Home)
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
                ) { QrScanIcon(color = Color.White, modifier = Modifier.size(18.dp)) }
                Text(wordmark(), fontSize = 22.sp)
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(WLightCard)
                    .border(1.dp, WLightBorder, CircleShape)
                    .clickable { showInfo = true },
                contentAlignment = Alignment.Center
            ) { InfoCircleIcon(color = WInkDark, modifier = Modifier.size(18.dp)) }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            // Hero: title + text on the left, SIM illustration on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = WInkDark)) { append("Welcome to\nOffline") }
                            withStyle(SpanStyle(color = WBrandPurple)) { append("Pay") }
                        },
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Bank payments without internet, using your bank-registered SIM. " +
                            "Your UPI PIN is only ever typed inside your phone's own USSD window.",
                        color = WInkMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                SimHeroIllustration(modifier = Modifier.size(112.dp))
            }

            // Feature strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(WLightCard)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeatureItem(Modifier.weight(1f), { SignalBarsIcon(modifier = Modifier.size(20.dp)) }, "Works on\nmobile network")
                Box(Modifier.width(1.dp).height(28.dp).background(WLightBorder))
                FeatureItem(Modifier.weight(1f), { ShieldCheckIcon(color = WBrandPurple, modifier = Modifier.size(20.dp)) }, "Bank-Grade\nSecurity")
                Box(Modifier.width(1.dp).height(28.dp).background(WLightBorder))
                FeatureItem(Modifier.weight(1f), { BoltIcon(color = WBrandPurple, modifier = Modifier.size(20.dp)) }, "No Internet\nNeeded")
            }

            // SIM selection card
            val cardShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color.White)
                    .border(1.dp, WLightBorder, cardShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconBox(size = 38) { SimCardIcon(color = WBrandPurple, modifier = Modifier.size(21.dp)) }
                    Column {
                        Text(
                            if (single) "Is this SIM linked to your bank?" else "Which SIM is linked to your bank?",
                            color = WInkDark,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (single) "Make sure it is registered with your bank account."
                            else "Select the SIM registered with your bank account.",
                            color = WInkMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                when {
                    !granted -> {
                        Text(
                            "Allow phone access so OfflinePay can see your SIM cards.",
                            color = WInkMuted,
                            fontSize = 13.sp
                        )
                        GradientButton("Allow phone access", enabled = true, showArrow = false) {
                            permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                        }
                    }
                    sims.isEmpty() -> Text(
                        "No SIM card detected. You can insert one later and choose it in the app any time.",
                        color = WInkMuted,
                        fontSize = 13.sp
                    )
                    else -> sims.forEach { sim ->
                        val selected = sim.subscriptionId == chosen?.subscriptionId
                        val shape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (selected) WSelectedFill else Color.White)
                                .border(1.dp, if (selected) WBrandPurple.copy(alpha = 0.45f) else WLightBorder, shape)
                                .clickable { chosenSub = sim.subscriptionId }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBox(size = 40) { SimCardIcon(color = WBrandPurple, modifier = Modifier.size(22.dp)) }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sim.slotLabel, color = WInkDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                Text(sim.carrier, color = WInkMuted, fontSize = 13.5.sp)
                                if (sim.mayNotSupportBanking) {
                                    Text(CarrierSupport.SHORT_WARNING, color = WWarnText, fontSize = 11.5.sp)
                                }
                            }
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = WBrandPurple,
                                    unselectedColor = WInkMuted
                                )
                            )
                        }
                    }
                }
            }

            if (warn) {
                val shape = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(WWarnFill)
                        .border(1.dp, WWarnBorder, shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("This SIM may not work", color = WWarnText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(CarrierSupport.LONG_WARNING, color = WWarnText, fontSize = 11.5.sp, lineHeight = 15.5.sp)
                    Text(CarrierSupport.ALTERNATIVE_HINT, color = WWarnText, fontSize = 11.5.sp, lineHeight = 15.5.sp)
                }
            }

            if (chosen != null) {
                GradientButton(
                    label = if (warn) "Continue anyway" else "Continue",
                    enabled = true,
                    showArrow = true
                ) { finish(saveChoice = true) }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .clickable { finish(saveChoice = false) }
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Skip for now", color = WBrandPurple, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            if (!granted) {
                val guideShape = RoundedCornerShape(16.dp)
                val steps = listOf(
                    "Choose Scan & Pay, Pay Mobile, Pay UPI ID, or Bank Transfer.",
                    "Verify recipient details and confirm before opening your bank's USSD menu.",
                    "Enter your UPI PIN only inside your phone's native USSD window.",
                    "If a shortcut isn't supported, use Main Menu (Call *99#)."
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(guideShape)
                        .background(Color.White)
                        .border(1.dp, WLightBorder, guideShape)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(WSelectedFill),
                            contentAlignment = Alignment.Center
                        ) {
                            InfoCircleIcon(color = WBrandPurple, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = WInkDark, fontWeight = FontWeight.ExtraBold)) { append("How Offline") }
                                withStyle(SpanStyle(color = WBrandPurple, fontWeight = FontWeight.ExtraBold)) { append("Pay") }
                                withStyle(SpanStyle(color = WInkDark, fontWeight = FontWeight.ExtraBold)) { append(" works") }
                            },
                            fontSize = 13.sp
                        )
                    }
                    steps.forEachIndexed { idx, text ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(WLightCard)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(WSelectedFill),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${idx + 1}",
                                    color = WBrandPurple,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text,
                                color = WInkDark,
                                fontSize = 11.sp,
                                lineHeight = 13.5.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(WLightCard)
                    .border(1.dp, WLightBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoCircleIcon(color = WBrandPurple, modifier = Modifier.size(20.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = WInkDark, fontWeight = FontWeight.Bold)) { append("Note: ") }
                        withStyle(SpanStyle(color = WInkMuted)) { append("You can change your preferred SIM anytime from the ") }
                        withStyle(SpanStyle(color = WBrandPurple, fontWeight = FontWeight.Bold)) { append("Bank SIM") }
                        withStyle(SpanStyle(color = WInkMuted)) { append(" card in the app.") }
                    },
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            }
        }
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            containerColor = Color.White,
            titleContentColor = WInkDark,
            textContentColor = WInkMuted,
            title = { Text("Why we ask for your SIM", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "OfflinePay opens your bank's *99# menu from the SIM registered with your bank. " +
                        "Knowing which SIM that is lets it dial from the right one. Only a SIM identifier " +
                        "is stored on this phone, never your number, PIN or account details."
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) {
                    Text("Got it", color = WBrandPurple, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun wordmark() = buildAnnotatedString {
    withStyle(SpanStyle(color = WInkDark, fontWeight = FontWeight.Bold)) { append("Offline") }
    withStyle(SpanStyle(color = WBrandPurple, fontWeight = FontWeight.Bold)) { append("Pay") }
}

@Composable
private fun FeatureItem(modifier: Modifier, icon: @Composable () -> Unit, label: String) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(label, color = WInkDark, fontSize = 10.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun IconBox(size: Int, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(WLightCard)
            .border(1.dp, WLightBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun GradientButton(label: String, enabled: Boolean, showArrow: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(23.dp))
            .background(Brush.horizontalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (showArrow) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 22.dp)) {
                ChevronRightIcon(color = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Two SIM cards on a soft circle with a bank badge, drawn in code (no image assets). */
@Composable
private fun SimHeroIllustration(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(WSelectedFill, radius = w * 0.46f, center = Offset(w * 0.48f, h * 0.52f))

            fun sim(left: Float, top: Float, sw: Float, sh: Float): Path {
                val cut = sw * 0.3f
                return Path().apply {
                    moveTo(left + sw * 0.1f, top)
                    lineTo(left + sw - cut, top)
                    lineTo(left + sw, top + cut)
                    lineTo(left + sw, top + sh - sw * 0.1f)
                    lineTo(left + sw - sw * 0.1f, top + sh)
                    lineTo(left + sw * 0.1f, top + sh)
                    lineTo(left, top + sh - sw * 0.1f)
                    lineTo(left, top + sw * 0.1f)
                    close()
                }
            }

            // Back (pale) SIM
            rotate(degrees = -10f, pivot = Offset(w * 0.30f, h * 0.60f)) {
                val l = w * 0.14f; val t = h * 0.40f; val sw = w * 0.34f; val sh = h * 0.46f
                drawPath(sim(l, t, sw, sh), Color(0xFFDDD3FA))
                drawRoundRect(
                    Color(0xFFF1DFA6), Offset(l + sw * 0.22f, t + sh * 0.40f),
                    Size(sw * 0.56f, sh * 0.34f), CornerRadius(w * 0.02f)
                )
            }
            // Front (purple) SIM
            rotate(degrees = 10f, pivot = Offset(w * 0.52f, h * 0.50f)) {
                val l = w * 0.34f; val t = h * 0.16f; val sw = w * 0.42f; val sh = h * 0.60f
                drawPath(sim(l, t, sw, sh), Brush.verticalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)))
                val cl = l + sw * 0.2f; val ct = t + sh * 0.36f; val cw = sw * 0.6f; val ch = sh * 0.38f
                drawRoundRect(AppColors.Gold, Offset(cl, ct), Size(cw, ch), CornerRadius(w * 0.025f))
                val line = Color(0xFFB8860B)
                val st = w * 0.008f
                drawLine(line, Offset(cl, ct + ch / 2), Offset(cl + cw, ct + ch / 2), strokeWidth = st)
                drawLine(line, Offset(cl + cw / 2, ct), Offset(cl + cw / 2, ct + ch), strokeWidth = st)
            }
            // Sparks
            val spark = AppColors.PurpleStart
            drawLine(spark, Offset(w * 0.78f, h * 0.08f), Offset(w * 0.76f, h * 0.18f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
            drawLine(spark, Offset(w * 0.86f, h * 0.14f), Offset(w * 0.80f, h * 0.22f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
            drawLine(spark, Offset(w * 0.92f, h * 0.26f), Offset(w * 0.82f, h * 0.28f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
        }
        // Bank badge with a green check
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 18.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)))
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) { BankBuildingIcon(color = Color.White, modifier = Modifier.size(28.dp)) }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 0.dp, bottom = 14.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(AppColors.Green)
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) { CheckIcon(color = Color.White, modifier = Modifier.size(10.dp)) }
    }
}
