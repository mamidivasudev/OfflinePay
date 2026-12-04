package com.offlinepay.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val BgTop = Color(0xFF0A0B26)
    val BgMid = Color(0xFF151240)
    val BgBottom = Color(0xFF281766)
    val WaveLight = Color(0xFF6B38FB)
    val WaveDeep = Color(0xFF3E1C96)

    val PurpleStart = Color(0xFF8B3DFF)
    val PurpleEnd = Color(0xFF6018E8)
    val AccentLavender = Color(0xFFB388FF)
    val Gold = Color(0xFFFFD54F)
    val Amber = Color(0xFFF59E0B)
    val Green = Color(0xFF22C55E)

    val GlassFill = Color(0x16FFFFFF)
    val GlassCardDeep = Color(0x2836257A)
    val GlassBorder = Color(0x28FFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFBDB7DC)
    val TextMuted = Color(0xFF8D87B3)

    val LightCardBg = Color(0xFFF3F1FF)
    val LightCardText = Color(0xFF1E164B)
}

private val OfflinePayDarkScheme = darkColorScheme(
    primary = AppColors.PurpleStart,
    onPrimary = Color.White,
    secondary = AppColors.AccentLavender,
    background = AppColors.BgTop,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.BgMid,
    onSurface = AppColors.TextPrimary,
    error = Color(0xFFFF6B6B),
)

@Composable
fun OfflinePayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = OfflinePayDarkScheme, content = content)
}
