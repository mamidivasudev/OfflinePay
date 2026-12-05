package com.offlinepay.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LockBg = Color(0xFFFAF9FF)
private val LockCard = Color(0xFFF3F0FF)
private val LockBorder = Color(0xFFE7E2F8)
private val LockInkDark = Color(0xFF1A1538)
private val LockInkMuted = Color(0xFF5D5875)
private val LockBrandPurple = Color(0xFF6B2CF5)

@Composable
fun LockScreen(
    statusMessage: String?,
    onRequestUnlock: () -> Unit,
    onExit: () -> Unit
) {
    var autoPrompted by remember { mutableStateOf(false) }

    BackHandler(onBack = onExit)

    LaunchedEffect(Unit) {
        if (!autoPrompted) {
            autoPrompted = true
            onRequestUnlock()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LockBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand Header matching HomeScreen
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    withStyle(SpanStyle(color = LockInkDark, fontWeight = FontWeight.Bold)) { append("Offline") }
                    withStyle(SpanStyle(color = LockBrandPurple, fontWeight = FontWeight.Bold)) { append("Pay") }
                },
                fontSize = 22.sp
            )
        }

        // Center Lock Card
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(LockCard)
                    .border(1.dp, LockBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PinLockIcon(color = LockBrandPurple, modifier = Modifier.size(32.dp))
            }

            Text(
                "OfflinePay is locked",
                color = LockInkDark,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Text(
                statusMessage ?: "Use your fingerprint, face, or phone screen lock to continue.",
                color = if (statusMessage != null) Color(0xFFB91C1C) else LockInkMuted,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )
        }

        // Bottom Unlock Button matching WelcomeScreen Continue button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(Brush.horizontalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)))
                    .clickable(onClick = onRequestUnlock),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Unlock",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
