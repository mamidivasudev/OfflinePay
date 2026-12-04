package com.offlinepay.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.offlinepay.app.qr.UpiParseResult
import com.offlinepay.app.qr.UpiPayment
import com.offlinepay.app.qr.UpiQrParser
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private class QrAnalyzer(private val onText: (String) -> Unit) : ImageAnalysis.Analyzer {
    // Bundled ML Kit model: works fully offline, no runtime download.
    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    )

    fun close() = scanner.close()

    override fun analyze(proxy: ImageProxy) {
        val media = proxy.image
        if (media == null) {
            proxy.close()
            return
        }
        val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { codes -> codes.firstNotNullOfOrNull { it.rawValue }?.let(onText) }
            .addOnCompleteListener { proxy.close() }
    }
}

@Composable
fun ScanScreen(onScanned: (UpiPayment) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    AppBackground(showSkyline = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    BackArrowIcon(color = Color.White, modifier = Modifier.size(22.dp))
                }
                QrScanIcon(color = Color.White, modifier = Modifier.size(22.dp))
                Text(
                    "Scan QR Code",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!granted) {
                Spacer(Modifier.weight(0.3f))
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QrScanIcon(color = AppColors.AccentLavender, modifier = Modifier.size(44.dp))
                        Text(
                            "Camera permission is needed to scan the shop's QR code. Nothing is uploaded; scanning happens on your phone.",
                            color = AppColors.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(AppColors.PurpleStart, AppColors.PurpleEnd))
                                )
                                .clickable { launcher.launch(Manifest.permission.CAMERA) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Allow Camera", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            } else {
                CameraPreview(
                    onScanned = onScanned,
                    modifier = Modifier.weight(1f)
                )
            }

            // Back pill button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(50))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BackArrowIcon(color = Color.White, modifier = Modifier.size(18.dp))
                    Text("Back", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CameraPreview(
    onScanned: (UpiPayment) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val handler = remember { Handler(Looper.getMainLooper()) }
    val done = remember { AtomicBoolean(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torch by remember { mutableStateOf(false) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val disposed = remember { AtomicBoolean(false) }
    val analyzers = remember { mutableListOf<QrAnalyzer>() }

    val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanY"
    )

    DisposableEffect(Unit) {
        onDispose {
            disposed.set(true)
            done.set(true)
            cameraProvider?.unbindAll() // releases the camera and torch
            executor.shutdown()
            analyzers.forEach { it.close() } // releases the ML Kit detector
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = error ?: "Point the camera at the shop's UPI QR code.",
            color = if (error != null) Color(0xFFFFB4AB) else Color.White.copy(alpha = 0.90f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        // Rounded camera viewfinder with corner brackets & glowing scan line
        val shape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(shape)
                .border(1.5.dp, Color(0x88FFFFFF), shape)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val future = ProcessCameraProvider.getInstance(ctx)
                    future.addListener({
                        if (disposed.get()) return@addListener // user already left
                        try {
                            val provider = future.get()
                            val preview = Preview.Builder().build()
                                .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also {
                                    val analyzer = QrAnalyzer { text ->
                                        if (done.get()) return@QrAnalyzer
                                        when (val r = UpiQrParser.parse(text)) {
                                            is UpiParseResult.Ok ->
                                                if (done.compareAndSet(false, true)) handler.post { onScanned(r.payment) }
                                            is UpiParseResult.Invalid -> handler.post { error = r.reason }
                                        }
                                    }
                                    analyzers += analyzer
                                    it.setAnalyzer(executor, analyzer)
                                }
                            provider.unbindAll()
                            camera = provider.bindToLifecycle(
                                lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis
                            )
                            cameraProvider = provider
                        } catch (e: Exception) {
                            error = "Could not start the camera. Close other camera apps and try again."
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Glowing horizontal scan line
                val lineY = h * scanProgress
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            AppColors.PurpleStart.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        startY = lineY - 36f,
                        endY = lineY + 36f
                    ),
                    topLeft = Offset(0f, lineY - 36f),
                    size = androidx.compose.ui.geometry.Size(w, 72f)
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.95f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.04f, lineY),
                    end = Offset(w * 0.96f, lineY),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )

                // Rounded white corner brackets
                val padX = w * 0.07f
                val padY = h * 0.14f
                val len = w * 0.13f
                val r = 24f
                val st = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)

                // Top-left
                drawPath(Path().apply {
                    moveTo(padX, padY + len)
                    lineTo(padX, padY + r)
                    quadraticTo(padX, padY, padX + r, padY)
                    lineTo(padX + len, padY)
                }, Color.White, style = st)

                // Top-right
                drawPath(Path().apply {
                    moveTo(w - padX - len, padY)
                    lineTo(w - padX - r, padY)
                    quadraticTo(w - padX, padY, w - padX, padY + r)
                    lineTo(w - padX, padY + len)
                }, Color.White, style = st)

                // Bottom-left
                drawPath(Path().apply {
                    moveTo(padX, h - padY - len)
                    lineTo(padX, h - padY - r)
                    quadraticTo(padX, h - padY, padX + r, h - padY)
                    lineTo(padX + len, h - padY)
                }, Color.White, style = st)

                // Bottom-right
                drawPath(Path().apply {
                    moveTo(w - padX - len, h - padY)
                    lineTo(w - padX - r, h - padY)
                    quadraticTo(w - padX, h - padY, w - padX, h - padY - r)
                    lineTo(w - padX, h - padY - len)
                }, Color.White, style = st)
            }
        }

        // Flashlight On/Off pill
        if (camera?.cameraInfo?.hasFlashUnit() == true) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (torch) AppColors.PurpleStart.copy(alpha = 0.75f)
                        else Color(0x554E2A9E)
                    )
                    .border(1.5.dp, AppColors.AccentLavender.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .clickable {
                        torch = !torch
                        camera?.cameraControl?.enableTorch(torch)
                    }
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlashlightIcon(color = Color.White, modifier = Modifier.size(18.dp))
                Text(
                    if (torch) "Flashlight Off" else "Flashlight On",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
