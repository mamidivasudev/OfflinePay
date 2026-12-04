package com.offlinepay.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppBackground(
    showSkyline: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AppColors.BgTop, AppColors.BgMid, AppColors.BgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft radial glow behind hero area
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AppColors.WaveLight.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.30f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.5f, h * 0.30f),
                radius = w * 0.72f
            )

            // Mid-screen flowing wave
            val midWave = Path().apply {
                moveTo(0f, h * 0.38f)
                cubicTo(w * 0.25f, h * 0.31f, w * 0.65f, h * 0.44f, w, h * 0.34f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = midWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AppColors.WaveLight.copy(alpha = 0.16f),
                        AppColors.WaveDeep.copy(alpha = 0.06f)
                    ),
                    startY = h * 0.31f,
                    endY = h * 0.65f
                )
            )

            // Bottom subtle wave
            val botWave = Path().apply {
                moveTo(0f, h * 0.94f)
                cubicTo(w * 0.3f, h * 0.90f, w * 0.7f, h * 0.97f, w, h * 0.92f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = botWave,
                color = AppColors.WaveLight.copy(alpha = 0.20f)
            )

            if (showSkyline) {
                val baseY = h * 0.96f
                val silColor = Color(0xFF432A8A).copy(alpha = 0.45f)
                val winColor = Color(0xFF6B4EC7).copy(alpha = 0.40f)

                // Left & right city buildings
                drawRect(silColor, Offset(w * 0.13f, baseY - 110f), Size(68f, 110f))
                drawRect(silColor, Offset(w * 0.20f, baseY - 82f), Size(48f, 82f))
                drawRect(silColor, Offset(w * 0.74f, baseY - 95f), Size(54f, 95f))
                drawRect(silColor, Offset(w * 0.80f, baseY - 68f), Size(44f, 68f))

                // Small building windows
                for (row in 0..2) {
                    drawRect(winColor, Offset(w * 0.145f, baseY - 96f + row * 22f), Size(14f, 12f))
                    drawRect(winColor, Offset(w * 0.17f, baseY - 96f + row * 22f), Size(14f, 12f))
                    drawRect(winColor, Offset(w * 0.755f, baseY - 82f + row * 22f), Size(14f, 12f))
                }

                // Trees flanking shop
                drawRect(silColor, Offset(w * 0.32f, baseY - 26f), Size(8f, 26f))
                drawCircle(silColor, radius = 26f, center = Offset(w * 0.324f, baseY - 46f))
                drawRect(silColor, Offset(w * 0.67f, baseY - 26f), Size(8f, 26f))
                drawCircle(silColor, radius = 26f, center = Offset(w * 0.674f, baseY - 46f))

                // Center shopfront
                val shopW = w * 0.22f
                val shopLeft = (w - shopW) / 2f
                val shopH = 92f
                drawRoundRect(
                    color = Color(0xFF4F32A3).copy(alpha = 0.65f),
                    topLeft = Offset(shopLeft, baseY - shopH),
                    size = Size(shopW, shopH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Awning stripes
                val awningH = 26f
                drawRoundRect(
                    color = Color(0xFF8E66FF).copy(alpha = 0.65f),
                    topLeft = Offset(shopLeft - 8f, baseY - shopH - 6f),
                    size = Size(shopW + 16f, awningH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Shop windows (warm glowing yellow-orange)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))),
                    topLeft = Offset(shopLeft + 14f, baseY - 50f),
                    size = Size(shopW / 2f - 20f, 34f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))),
                    topLeft = Offset(shopLeft + shopW / 2f + 6f, baseY - 50f),
                    size = Size(shopW / 2f - 20f, 34f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    fillColor: Color = AppColors.GlassFill,
    borderColor: Color = AppColors.GlassBorder,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .border(1.dp, borderColor, shape),
        content = content
    )
}

@Composable
fun AppHeaderLogo(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Phone body
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.22f, h * 0.12f),
                size = Size(w * 0.56f, h * 0.76f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                style = Stroke(width = w * 0.06f)
            )
            // Swooshing ring
            rotate(-24f) {
                drawArc(
                    brush = Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF4081))),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(w * 0.04f, h * 0.26f),
                    size = Size(w * 0.92f, h * 0.48f),
                    style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            "*99#",
            color = Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun HeroIllustration(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(width = 250.dp, height = 165.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Glowing oval platform ring under the phone
            drawOval(
                color = AppColors.PurpleStart.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.14f, h * 0.78f),
                size = Size(w * 0.72f, h * 0.18f),
                style = Stroke(width = 6f)
            )
            drawOval(
                color = AppColors.AccentLavender.copy(alpha = 0.75f),
                topLeft = Offset(w * 0.16f, h * 0.79f),
                size = Size(w * 0.68f, h * 0.16f),
                style = Stroke(width = 2.5f)
            )

            // QR Card peeking behind left
            rotate(degrees = -12f, pivot = Offset(w * 0.30f, h * 0.52f)) {
                val qrLeft = w * 0.12f
                val qrTop = h * 0.26f
                val qrSize = h * 0.56f
                drawRoundRect(
                    color = Color(0xFFF2F1FA),
                    topLeft = Offset(qrLeft, qrTop),
                    size = Size(qrSize, qrSize),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                val dark = Color(0xFF1A1542)
                val pad = qrSize * 0.16f
                val cell = (qrSize - pad * 2) / 5f
                // 3 QR finder squares
                fun finder(x: Float, y: Float) {
                    drawRoundRect(dark, Offset(x, y), Size(cell * 1.7f, cell * 1.7f), CornerRadius(4f, 4f), Stroke(4.5f))
                    drawRect(dark, Offset(x + cell * 0.45f, y + cell * 0.45f), Size(cell * 0.8f, cell * 0.8f))
                }
                finder(qrLeft + pad, qrTop + pad)
                finder(qrLeft + qrSize - pad - cell * 1.7f, qrTop + pad)
                finder(qrLeft + pad, qrTop + qrSize - pad - cell * 1.7f)
                // Random QR modules
                drawRect(dark, Offset(qrLeft + pad + cell * 2.2f, qrTop + pad + cell * 0.4f), Size(cell * 0.7f, cell * 0.7f))
                drawRect(dark, Offset(qrLeft + pad + cell * 2.1f, qrTop + pad + cell * 2.1f), Size(cell * 0.9f, cell * 0.9f))
                drawRect(dark, Offset(qrLeft + pad + cell * 3.5f, qrTop + pad + cell * 3.1f), Size(cell * 0.9f, cell * 0.9f))
                drawRect(dark, Offset(qrLeft + pad + cell * 2.3f, qrTop + pad + cell * 3.7f), Size(cell * 0.8f, cell * 0.8f))
            }

            // Tilted smartphone
            rotate(degrees = -7f, pivot = Offset(w * 0.52f, h * 0.50f)) {
                val pW = w * 0.36f
                val pH = h * 0.88f
                val pL = w * 0.36f
                val pT = h * 0.06f
                drawRoundRect(
                    color = Color(0xFFE7DEFF),
                    topLeft = Offset(pL - 5f, pT - 5f),
                    size = Size(pW + 10f, pH + 10f),
                    cornerRadius = CornerRadius(34f, 34f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF4B2CE0), Color(0xFF28127A))),
                    topLeft = Offset(pL, pT),
                    size = Size(pW, pH),
                    cornerRadius = CornerRadius(30f, 30f)
                )
                // Speaker notch
                drawRoundRect(
                    color = Color(0xFF1A0D4A),
                    topLeft = Offset(pL + pW * 0.34f, pT + 12f),
                    size = Size(pW * 0.32f, 7f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Green call circle
                val callC = Offset(pL + pW * 0.5f, pT + pH * 0.68f)
                val callR = pW * 0.21f
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF10B981))),
                    radius = callR,
                    center = callC
                )
                // White phone handset inside green circle
                val hs = callR * 0.55f
                val handset = Path().apply {
                    moveTo(callC.x - hs * 0.6f, callC.y - hs * 0.55f)
                    cubicTo(
                        callC.x - hs * 0.8f, callC.y + hs * 0.2f,
                        callC.x - hs * 0.2f, callC.y + hs * 0.8f,
                        callC.x + hs * 0.55f, callC.y + hs * 0.6f
                    )
                }
                drawPath(handset, Color.White, style = Stroke(width = 7f, cap = StrokeCap.Round))
            }

            // Spark rays top right
            val sparkColor = AppColors.Gold
            drawLine(sparkColor, Offset(w * 0.74f, h * 0.22f), Offset(w * 0.77f, h * 0.11f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(sparkColor, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.84f, h * 0.21f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(sparkColor, Offset(w * 0.79f, h * 0.35f), Offset(w * 0.86f, h * 0.34f), strokeWidth = 6f, cap = StrokeCap.Round)

            // Gold Rupee Coin bottom-right
            val coinCenter = Offset(w * 0.73f, h * 0.64f)
            val coinR = h * 0.22f
            drawCircle(Color(0xFFD97706), radius = coinR + 3f, center = Offset(coinCenter.x + 2f, coinCenter.y + 4f))
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))),
                radius = coinR,
                center = coinCenter
            )
            drawCircle(Color(0xFFFEF08A), radius = coinR * 0.82f, center = coinCenter, style = Stroke(width = 3f))
        }

        // *99# label inside phone
        Text(
            text = "*99#",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 36.dp, start = 14.dp)
        )

        // ₹ symbol inside coin
        Text(
            text = "₹",
            color = Color(0xFF92400E),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 56.dp, bottom = 42.dp)
        )
    }
}

@Composable
fun GearIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.22f
        val outer = size.minDimension * 0.38f
        drawCircle(color, radius = r, center = c, style = Stroke(width = 4.2f))
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val x1 = c.x + (r * 1.15f) * kotlin.math.cos(angle).toFloat()
            val y1 = c.y + (r * 1.15f) * kotlin.math.sin(angle).toFloat()
            val x2 = c.x + outer * kotlin.math.cos(angle).toFloat()
            val y2 = c.y + outer * kotlin.math.sin(angle).toFloat()
            drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = 4.5f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun SignalBarsIcon(modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.16f
        val gap = w * 0.08f
        val heights = listOf(0.32f, 0.52f, 0.72f, 0.94f)
        heights.forEachIndexed { i, frac ->
            val left = i * (barW + gap) + w * 0.06f
            val barH = h * frac
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(AppColors.AccentLavender, AppColors.PurpleStart)),
                topLeft = Offset(left, h - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
fun QrScanIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(26.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cLen = w * 0.26f
        // 4 corners
        drawPath(Path().apply { moveTo(0f, cLen); lineTo(0f, 0f); lineTo(cLen, 0f) }, color, style = st)
        drawPath(Path().apply { moveTo(w - cLen, 0f); lineTo(w, 0f); lineTo(w, cLen) }, color, style = st)
        drawPath(Path().apply { moveTo(0f, h - cLen); lineTo(0f, h); lineTo(cLen, h) }, color, style = st)
        drawPath(Path().apply { moveTo(w - cLen, h); lineTo(w, h); lineTo(w, h - cLen) }, color, style = st)
        // Center scan line
        drawLine(color, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.86f, h * 0.5f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
    }
}

@Composable
fun QrCheckBadgeIcon(modifier: Modifier = Modifier.size(48.dp)) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
            val w = size.width
            val h = size.height
            val st = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val cLen = w * 0.24f
            val frameColor = Color(0xFFE0D7FF)
            drawPath(Path().apply { moveTo(0f, cLen); lineTo(0f, 0f); lineTo(cLen, 0f) }, frameColor, style = st)
            drawPath(Path().apply { moveTo(w - cLen, 0f); lineTo(w, 0f); lineTo(w, cLen) }, frameColor, style = st)
            drawPath(Path().apply { moveTo(0f, h - cLen); lineTo(0f, h); lineTo(cLen, h) }, frameColor, style = st)

            // Mini QR inside
            val m = w * 0.24f
            val s = w * 0.20f
            drawRect(frameColor, Offset(m, m), Size(s, s), style = Stroke(width = 3f))
            drawRect(frameColor, Offset(w - m - s, m), Size(s, s), style = Stroke(width = 3f))
            drawRect(frameColor, Offset(m, h - m - s), Size(s, s), style = Stroke(width = 3f))
            drawRect(frameColor, Offset(w * 0.54f, h * 0.54f), Size(s * 0.7f, s * 0.7f))
        }
        Box(
            modifier = Modifier
                .size(18.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(AppColors.Green),
            contentAlignment = Alignment.Center
        ) {
            CheckIcon(color = Color.White, modifier = Modifier.size(11.dp))
        }
    }
}

@Composable
fun PhoneIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.38f, h * 0.14f)
            lineTo(w * 0.44f, h * 0.34f)
            lineTo(w * 0.32f, h * 0.44f)
            cubicTo(w * 0.38f, h * 0.58f, w * 0.44f, h * 0.64f, w * 0.58f, h * 0.70f)
            lineTo(w * 0.68f, h * 0.58f)
            lineTo(w * 0.86f, h * 0.64f)
            lineTo(w * 0.86f, h * 0.82f)
            cubicTo(w * 0.86f, h * 0.88f, w * 0.78f, h * 0.90f, w * 0.72f, h * 0.88f)
            cubicTo(w * 0.32f, h * 0.80f, w * 0.12f, h * 0.54f, w * 0.14f, h * 0.24f)
            cubicTo(w * 0.14f, h * 0.18f, w * 0.18f, h * 0.14f, w * 0.24f, h * 0.14f)
            close()
        }
        drawPath(path, color, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ChevronRightIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.35f, h * 0.22f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.35f, h * 0.78f)
        }
        drawPath(path, color, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun BackArrowIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(w * 0.82f, h * 0.5f), Offset(w * 0.20f, h * 0.5f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.45f, h * 0.24f)
            lineTo(w * 0.18f, h * 0.50f)
            lineTo(w * 0.45f, h * 0.76f)
        }, color, style = st)
    }
}

@Composable
fun InfoCircleIcon(color: Color = AppColors.TextSecondary, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.42f
        drawCircle(color, radius = r, center = c, style = Stroke(width = size.minDimension * 0.08f))
        drawCircle(color, radius = size.minDimension * 0.055f, center = Offset(c.x, c.y - r * 0.38f))
        drawLine(
            color,
            Offset(c.x, c.y - r * 0.08f),
            Offset(c.x, c.y + r * 0.45f),
            strokeWidth = size.minDimension * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CopyIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.11f, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.30f, h * 0.10f), Size(w * 0.56f, h * 0.64f), CornerRadius(3f, 3f), style = st)
        drawRoundRect(color, Offset(w * 0.14f, h * 0.28f), Size(w * 0.56f, h * 0.64f), CornerRadius(3f, 3f), style = st)
    }
}

@Composable
fun CheckIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.18f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.76f)
                lineTo(w * 0.84f, h * 0.26f)
            },
            color,
            style = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun PersonAvatarIcon(modifier: Modifier = Modifier.size(34.dp)) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFFDCD3FF)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val c = Color(0xFF6B38FB)
            drawCircle(c, radius = w * 0.20f, center = Offset(w * 0.5f, h * 0.32f), style = Stroke(width = 3.5f))
            drawArc(
                color = c,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.56f),
                size = Size(w * 0.68f, h * 0.56f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun ShieldWarningIcon(modifier: Modifier = Modifier.size(32.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                lineTo(w * 0.86f, h * 0.22f)
                lineTo(w * 0.86f, h * 0.52f)
                cubicTo(w * 0.86f, h * 0.74f, w * 0.68f, h * 0.88f, w * 0.5f, h * 0.94f)
                cubicTo(w * 0.32f, h * 0.88f, w * 0.14f, h * 0.74f, w * 0.14f, h * 0.52f)
                lineTo(w * 0.14f, h * 0.22f)
                close()
            }
            drawPath(shield, Color(0xFFEA580C))
            drawLine(Color.White, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.56f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = 2.6f, center = Offset(w * 0.5f, h * 0.70f))
        }
    }
}

@Composable
fun BookGuideIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.12f, h * 0.18f), Size(w * 0.38f, h * 0.64f), CornerRadius(3f, 3f), style = st)
        drawRoundRect(color, Offset(w * 0.50f, h * 0.18f), Size(w * 0.38f, h * 0.64f), CornerRadius(3f, 3f), style = st)
    }
}

@Composable
fun FlashlightIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val head = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            lineTo(w * 0.64f, h * 0.42f)
            lineTo(w * 0.36f, h * 0.42f)
            close()
        }
        drawPath(head, color)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.38f, h * 0.44f),
            size = Size(w * 0.24f, h * 0.44f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

@Composable
fun SignalTowerIcon(color: Color = AppColors.AccentLavender, modifier: Modifier = Modifier.size(30.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.40f
        val st = Stroke(width = w * 0.075f, cap = StrokeCap.Round)

        // Inner and outer signal arcs
        drawArc(color, 135f, 90f, false, Offset(cx - w * 0.26f, cy - w * 0.26f), Size(w * 0.52f, w * 0.52f), style = st)
        drawArc(color, -45f, 90f, false, Offset(cx - w * 0.26f, cy - w * 0.26f), Size(w * 0.52f, w * 0.52f), style = st)
        drawArc(color, 135f, 90f, false, Offset(cx - w * 0.42f, cy - w * 0.42f), Size(w * 0.84f, w * 0.84f), style = st)
        drawArc(color, -45f, 90f, false, Offset(cx - w * 0.42f, cy - w * 0.42f), Size(w * 0.84f, w * 0.84f), style = st)

        // Tower mast
        drawCircle(color, radius = w * 0.07f, center = Offset(cx, cy))
        drawLine(color, Offset(cx, cy), Offset(w * 0.34f, h * 0.88f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(color, Offset(cx, cy), Offset(w * 0.66f, h * 0.88f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.39f, h * 0.72f), Offset(w * 0.61f, h * 0.72f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    }
}

@Composable
fun MobilePayIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.24f, h * 0.10f), Size(w * 0.52f, h * 0.80f), CornerRadius(6f, 6f), style = st)
        drawLine(color, Offset(w * 0.42f, h * 0.78f), Offset(w * 0.58f, h * 0.78f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun AtSignIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        drawCircle(color, radius = w * 0.16f, center = c, style = st)
        drawArc(color, 0f, 305f, false, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), style = st)
    }
}

@Composable
fun BankBuildingIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val roof = Path().apply {
            moveTo(w * 0.12f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.34f)
            close()
        }
        drawPath(roof, color, style = st)
        drawLine(color, Offset(w * 0.24f, h * 0.38f), Offset(w * 0.24f, h * 0.76f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.50f, h * 0.38f), Offset(w * 0.50f, h * 0.76f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.38f), Offset(w * 0.76f, h * 0.76f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.12f, h * 0.84f), Offset(w * 0.88f, h * 0.84f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
    }
}

@Composable
fun BalanceWalletIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.085f, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.58f), CornerRadius(6f, 6f), style = st)
        drawRoundRect(color, Offset(w * 0.58f, h * 0.42f), Size(w * 0.30f, h * 0.18f), CornerRadius(4f, 4f), style = st)
    }
}

@Composable
fun HistoryClockIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color, radius = w * 0.36f, center = c, style = st)
        drawLine(color, c, Offset(c.x, h * 0.28f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(color, c, Offset(w * 0.68f, h * 0.58f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun RequestArrowIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(w * 0.74f, h * 0.24f), Offset(w * 0.26f, h * 0.72f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.26f, h * 0.44f)
            lineTo(w * 0.26f, h * 0.72f)
            lineTo(w * 0.54f, h * 0.72f)
        }, color, style = st)
    }
}

@Composable
fun PinLockIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.18f, h * 0.42f), Size(w * 0.64f, h * 0.44f), CornerRadius(6f, 6f), style = st)
        drawArc(color, 180f, 180f, false, Offset(w * 0.30f, h * 0.14f), Size(w * 0.40f, h * 0.56f), style = st)
    }
}

@Composable
fun BellIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bell = Path().apply {
            moveTo(w * 0.24f, h * 0.68f)
            lineTo(w * 0.28f, h * 0.42f)
            cubicTo(w * 0.28f, h * 0.24f, w * 0.38f, h * 0.16f, w * 0.50f, h * 0.16f)
            cubicTo(w * 0.62f, h * 0.16f, w * 0.72f, h * 0.24f, w * 0.72f, h * 0.42f)
            lineTo(w * 0.76f, h * 0.68f)
            close()
        }
        drawPath(bell, color, style = st)
        drawLine(color, Offset(w * 0.42f, h * 0.80f), Offset(w * 0.58f, h * 0.80f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun WifiOffIcon(color: Color = AppColors.AccentLavender, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        drawArc(color, 225f, 90f, false, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.72f), style = st)
        drawArc(color, 225f, 90f, false, Offset(w * 0.28f, h * 0.40f), Size(w * 0.44f, h * 0.44f), style = st)
        drawCircle(color, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.72f))
        drawLine(color, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun SimCardIcon(color: Color = AppColors.AccentLavender, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val sim = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.62f, h * 0.14f)
            lineTo(w * 0.78f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.86f)
            lineTo(w * 0.24f, h * 0.86f)
            close()
        }
        drawPath(sim, color, style = st)
        drawRoundRect(color, Offset(w * 0.36f, h * 0.46f), Size(w * 0.28f, h * 0.26f), CornerRadius(3f, 3f), style = st)
    }
}

@Composable
fun HomeTabIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.48f)
            lineTo(w * 0.76f, h * 0.48f)
            lineTo(w * 0.76f, h * 0.84f)
            lineTo(w * 0.58f, h * 0.84f)
            lineTo(w * 0.58f, h * 0.60f)
            lineTo(w * 0.42f, h * 0.60f)
            lineTo(w * 0.42f, h * 0.84f)
            lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.24f, h * 0.48f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun ListTabIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rows = listOf(0.28f, 0.50f, 0.72f)
        rows.forEach { y ->
            drawCircle(color, radius = w * 0.06f, center = Offset(w * 0.22f, h * y))
            drawLine(color, Offset(w * 0.36f, h * y), Offset(w * 0.82f, h * y), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun GridTabIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sz = w * 0.28f
        drawRoundRect(color, Offset(w * 0.16f, h * 0.16f), Size(sz, sz), CornerRadius(4f, 4f))
        drawRoundRect(color, Offset(w * 0.56f, h * 0.16f), Size(sz, sz), CornerRadius(4f, 4f))
        drawRoundRect(color, Offset(w * 0.16f, h * 0.56f), Size(sz, sz), CornerRadius(4f, 4f))
        drawRoundRect(color, Offset(w * 0.56f, h * 0.56f), Size(sz, sz), CornerRadius(4f, 4f))
    }
}

@Composable
fun UpiArrowIcon(modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val orange = Path().apply {
            moveTo(w * 0.30f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.30f, h * 0.84f)
            lineTo(w * 0.44f, h * 0.50f)
            close()
        }
        val green = Path().apply {
            moveTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.84f)
            lineTo(w * 0.62f, h * 0.50f)
            close()
        }
        drawPath(green, Color(0xFF16A34A))
        drawPath(orange, Color(0xFFF97316))
    }
}

@Composable
fun BoltIcon(color: Color = AppColors.PurpleStart, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.10f)
            lineTo(w * 0.24f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.90f)
            lineTo(w * 0.76f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.44f)
            close()
        }
        drawPath(bolt, color)
    }
}

@Composable
fun ShieldCheckIcon(color: Color = AppColors.PurpleStart, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.12f)
            lineTo(w * 0.84f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.52f)
            cubicTo(w * 0.84f, h * 0.72f, w * 0.68f, h * 0.86f, w * 0.5f, h * 0.92f)
            cubicTo(w * 0.32f, h * 0.86f, w * 0.16f, h * 0.72f, w * 0.16f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.24f)
            close()
        }
        drawPath(shield, color, style = st)
        drawPath(Path().apply {
            moveTo(w * 0.36f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.62f)
            lineTo(w * 0.66f, h * 0.40f)
        }, color, style = st)
    }
}

@Composable
fun LightHeroIllustration(modifier: Modifier = Modifier.size(width = 148.dp, height = 142.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft lavender blob behind phone
            drawCircle(
                color = Color(0xFFEDE7FE),
                radius = w * 0.42f,
                center = Offset(w * 0.56f, h * 0.52f)
            )

            // Signal arcs top-left
            val arcColor = Color(0xFF7C3AED).copy(alpha = 0.75f)
            drawArc(arcColor, 185f, 80f, false, Offset(w * 0.12f, h * 0.24f), Size(w * 0.26f, w * 0.26f), style = Stroke(5f, cap = StrokeCap.Round))
            drawArc(arcColor, 185f, 80f, false, Offset(w * 0.04f, h * 0.16f), Size(w * 0.40f, w * 0.40f), style = Stroke(5f, cap = StrokeCap.Round))

            // Tilted Phone
            rotate(degrees = 8f, pivot = Offset(w * 0.58f, h * 0.50f)) {
                val pW = w * 0.44f
                val pH = h * 0.80f
                val pL = w * 0.36f
                val pT = h * 0.10f
                drawRoundRect(
                    color = Color(0xFF4C1D95),
                    topLeft = Offset(pL - 4f, pT - 4f),
                    size = Size(pW + 8f, pH + 8f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(pL, pT),
                    size = Size(pW, pH),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                // Green checkmark circle inside phone
                val cc = Offset(pL + pW * 0.5f, pT + pH * 0.54f)
                drawCircle(Color(0xFF22C55E), radius = pW * 0.22f, center = cc)
                drawPath(
                    Path().apply {
                        moveTo(cc.x - 8f, cc.y)
                        lineTo(cc.x - 2f, cc.y + 6f)
                        lineTo(cc.x + 10f, cc.y - 6f)
                    },
                    Color.White,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Floating *99# purple pill bottom-left
            rotate(degrees = -10f, pivot = Offset(w * 0.34f, h * 0.74f)) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd)),
                    topLeft = Offset(w * 0.12f, h * 0.63f),
                    size = Size(w * 0.44f, h * 0.22f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }

        Text(
            "UPI",
            color = Color(0xFF1E164B),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 52.dp, start = 26.dp)
        )
        Text(
            "*99#",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 26.dp, bottom = 24.dp)
        )
    }
}
