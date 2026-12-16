package com.example.assistenteperitomobile.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.assistenteperitomobile.theme.AppSpacing
import com.example.assistenteperitomobile.theme.LocalPeritoSemanticColors
import com.example.assistenteperitomobile.theme.opticalTrim
import com.example.assistenteperitomobile.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun InAppCameraScannerSheet(
    onCaptureRealBitmap: (Bitmap, Int) -> Unit,
    onCaptureBurstFiles: ((List<File>) -> Unit)? = null,
    onOpenSystemCamera: () -> Unit,
    onPickFromGallery: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val semanticColors = LocalPeritoSemanticColors.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    var selectedScanMode by rememberSaveable { mutableIntStateOf(1) }
    var isBurstMode by rememberSaveable { mutableStateOf(false) }
    var burstFilePaths by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val burstFileList = remember(burstFilePaths) { burstFilePaths.map { File(it) } }
    var flashEnabled by rememberSaveable { mutableStateOf(true) }
    val shutterFlashAlpha = remember { Animatable(0f) }
    var isCapturing by remember { mutableStateOf(false) }
    var isSavingBurst by remember { mutableStateOf(false) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var isScannerDisposed by remember { mutableStateOf(false) }
    var burstShotCounter by rememberSaveable { mutableIntStateOf(0) }
    val activeBurstSaveJobs = remember { mutableListOf<Job>() }
    val scope = rememberCoroutineScope()
    var isLowLight by remember { mutableStateOf<Boolean?>(null) }
    var cameraErrorMessage by remember { mutableStateOf<String?>(null) }
    var cameraBindTrigger by remember { mutableIntStateOf(0) }

    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
    }

    DisposableEffect(Unit) {
        var lastAnalysisUpdateMs = 0L
        imageAnalysis.setAnalyzer(Dispatchers.Default.asExecutor()) { imageProxy ->
            try {
                if (isScannerDisposed) return@setAnalyzer
                val now = System.currentTimeMillis()
                if (now - lastAnalysisUpdateMs >= 400L) {
                    lastAnalysisUpdateMs = now
                    val yPlane = imageProxy.planes.firstOrNull()
                    if (yPlane != null) {
                        val buffer = yPlane.buffer
                        val startPos = buffer.position()
                        val limit = buffer.limit()
                        if (limit > startPos) {
                            var sum = 0L
                            var samples = 0
                            val step = 16
                            var idx = startPos
                            while (idx < limit) {
                                sum += (buffer.get(idx).toInt() and 0xFF)
                                samples++
                                idx += step
                            }
                            if (samples > 0) {
                                val avgLuma = sum.toFloat() / samples.toFloat()
                                val lowLight = avgLuma < 65f
                                scope.launch(Dispatchers.Main) {
                                    if (!isScannerDisposed) {
                                        isLowLight = lowLight
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                runCatching { imageProxy.close() }
            }
        }
        onDispose {
            isScannerDisposed = true
            runCatching { imageAnalysis.clearAnalyzer() }
            runCatching { cameraProviderRef?.unbindAll() }
            cameraProviderRef = null
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            try {
                camPermLauncher.launch(Manifest.permission.CAMERA)
            } catch (_: Throwable) {}
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    LaunchedEffect(flashEnabled) {
        imageCapture.flashMode = if (flashEnabled) {
            ImageCapture.FLASH_MODE_AUTO
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    val laserProgressValue: Float
    if (animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "scanner_laser_anim")
        val animatedLaserProgress by infiniteTransition.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "laser_y"
        )
        laserProgressValue = animatedLaserProgress
    } else {
        laserProgressValue = 0.5f
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val viewfinderHeight = (screenHeightDp * 0.38f).dp.coerceIn(240.dp, 360.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .background(semanticColors.scannerSurface)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight)
            .semantics { testTag = "in_app_camera_scanner_sheet" },
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
            ) {
                Surface(
                    shape = CircleShape,
                    color = semanticColors.scannerControl
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = semanticColors.scannerAccentGold,
                        modifier = Modifier
                            .padding(AppSpacing.Tight)
                            .size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scanner Peritale & OCR",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Fotocamera Live • ML Kit OCR On-Device",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val flashInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        flashEnabled = !flashEnabled
                    },
                    interactionSource = flashInteraction,
                    shape = RoundedCornerShape(50),
                    color = if (flashEnabled) semanticColors.scannerAccentGold else semanticColors.scannerControl,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(flashInteraction)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = "Flash",
                            tint = if (flashEnabled) semanticColors.scannerSurface else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(AppSpacing.Micro))
                        Text(
                            text = if (flashEnabled) "Auto" else "Off",
                            style = MaterialTheme.typography.labelSmall.opticalTrim(),
                            color = if (flashEnabled) semanticColors.scannerSurface else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                val closeInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        burstFileList.forEach { runCatching { it.delete() } }
                        burstFilePaths = emptyList()
                        onClose()
                    },
                    interactionSource = closeInteraction,
                    shape = CircleShape,
                    color = semanticColors.scannerControl,
                    modifier = Modifier
                        .size(48.dp)
                        .emilPressScale(closeInteraction)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Chiudi",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Mirino Live CameraX Reale + Guida Ottica CAD Leggera + ImageAnalysis Luminance Readiness
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(viewfinderHeight)
                .heightIn(min = 240.dp, max = 360.dp)
                .clip(RoundedCornerShape(AppSpacing.Medium))
                .background(semanticColors.scannerSurface)
                .border(
                    1.dp,
                    semanticColors.scannerAccentGold.copy(alpha = 0.45f),
                    RoundedCornerShape(AppSpacing.Medium)
                )
        ) {
            when {
                !hasCameraPermission -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(AppSpacing.Medium),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = semanticColors.scannerAccentGold,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(AppSpacing.Tight))
                        Text(
                            text = "Consenti l'accesso alla Fotocamera per inquadrare documenti e rilievi peritali dal vivo",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(AppSpacing.Default))
                        Button(
                            onClick = {
                                runCatching { camPermLauncher.launch(Manifest.permission.CAMERA) }.onFailure {
                                    Toast.makeText(context, "Impossibile richiedere il permesso fotocamera", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = semanticColors.scannerAccentGold,
                                contentColor = semanticColors.scannerSurface
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "Attiva Fotocamera Live",
                                color = semanticColors.scannerSurface,
                                style = MaterialTheme.typography.labelLarge.opticalTrim()
                            )
                        }
                    }
                }

                cameraErrorMessage != null -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(AppSpacing.Default),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(AppSpacing.Tight)
                    ) {
                        PeritoEmptyErrorState(
                            icon = Icons.Default.CameraAlt,
                            title = "Fotocamera non disponibile",
                            subtitle = cameraErrorMessage.orEmpty(),
                            isError = true,
                            actionLabel = "Riprova",
                            onAction = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                cameraErrorMessage = null
                                cameraBindTrigger += 1
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                else -> {
                    key(cameraBindTrigger) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val cameraProvider = cameraProviderFuture.get()
                                        if (isScannerDisposed) {
                                            cameraProvider.unbindAll()
                                            return@addListener
                                        }
                                        cameraProviderRef = cameraProvider
                                        val preview = Preview.Builder().build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }
                                        cameraProvider.unbindAll()
                                        try {
                                            cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageCapture,
                                                imageAnalysis
                                            )
                                            cameraErrorMessage = null
                                        } catch (_: Throwable) {
                                            try {
                                                cameraProvider.bindToLifecycle(
                                                    lifecycleOwner,
                                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                                    preview,
                                                    imageCapture
                                                )
                                                cameraErrorMessage = null
                                            } catch (_: Throwable) {
                                                try {
                                                    cameraProvider.bindToLifecycle(
                                                        lifecycleOwner,
                                                        CameraSelector.DEFAULT_FRONT_CAMERA,
                                                        preview,
                                                        imageCapture
                                                    )
                                                    cameraErrorMessage = null
                                                } catch (bindError: Throwable) {
                                                    cameraErrorMessage = bindError.localizedMessage
                                                        ?.takeIf { it.isNotBlank() }
                                                        ?: "Impossibile avviare la fotocamera. Verifica che non sia in uso da un'altra app."
                                                }
                                            }
                                        }
                                    } catch (providerError: Throwable) {
                                        cameraErrorMessage = providerError.localizedMessage
                                            ?.takeIf { it.isNotBlank() }
                                            ?: "Servizio fotocamera non disponibile su questo dispositivo."
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            }
                        )
                    }
                }
            }

            if (hasCameraPermission && cameraErrorMessage == null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val padX = w * 0.10f
                    val padY = h * 0.14f
                    val cornerLen = AppSpacing.Medium.toPx()
                    val strokeW = 3.dp.toPx()
                    val bracketColor = semanticColors.scannerAccentGold

                    drawLine(bracketColor, Offset(padX, padY), Offset(padX + cornerLen, padY), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(padX, padY), Offset(padX, padY + cornerLen), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, padY), Offset(w - padX - cornerLen, padY), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, padY), Offset(w - padX, padY + cornerLen), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(padX, h - padY), Offset(padX + cornerLen, h - padY), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(padX, h - padY), Offset(padX, h - padY - cornerLen), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, h - padY), Offset(w - padX - cornerLen, h - padY), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, h - padY), Offset(w - padX, h - padY - cornerLen), strokeW, StrokeCap.Round)

                    val laserY = h * laserProgressValue
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                semanticColors.scannerSuccess.copy(alpha = 0.85f),
                                semanticColors.scannerAccentGold,
                                semanticColors.scannerSuccess.copy(alpha = 0.85f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(padX, laserY),
                        end = Offset(w - padX, laserY),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Badge Superiore: Modalità Attiva
            val activeModeIndex = if (isBurstMode) 4 else selectedScanMode
            androidx.compose.animation.AnimatedVisibility(
                visible = hasCameraPermission && cameraErrorMessage == null,
                enter = if (animationsEnabled) {
                    fadeIn(PeritoMotionTokens.gentleFade) +
                        scaleIn(initialScale = 0.94f, animationSpec = PeritoMotionTokens.snappySpring)
                } else {
                    EnterTransition.None
                },
                exit = if (animationsEnabled) fadeOut(PeritoMotionTokens.gentleFade) else ExitTransition.None,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = AppSpacing.Tight, start = AppSpacing.Tight, end = AppSpacing.Tight)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = semanticColors.scannerSurface.copy(alpha = 0.84f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    AnimatedContent(
                        targetState = activeModeIndex,
                        transitionSpec = {
                            if (!animationsEnabled) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val forward = targetState > initialState
                                val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                                    durationMillis = PeritoMotionTokens.DIRECTIONAL_SLIDE_MS,
                                    easing = PeritoMotionTokens.DirectionalSlideEasing
                                )
                                (slideInHorizontally(animationSpec = slideSpec) { fullWidth ->
                                    if (forward) fullWidth else -fullWidth
                                } + fadeIn(PeritoMotionTokens.gentleFade)) togetherWith
                                    (slideOutHorizontally(animationSpec = slideSpec) { fullWidth ->
                                        if (forward) -fullWidth else fullWidth
                                    } + fadeOut(PeritoMotionTokens.gentleFade))
                            }
                        },
                        label = "scanner_mode_badge_slide"
                    ) { mode ->
                        Text(
                            text = when (mode) {
                                4 -> "⚡ Raffica Rilievi: scatta a ripetizione, poi premi “Salva Raffica”"
                                1 -> "📐 Inquadra Atto / Verbale CTU (OCR Automatico)"
                                2 -> "🔍 Inquadra Danno / Infiltrazione / Rilievo"
                                else -> "📐 Inquadra Planimetria / Computo Metrico"
                            },
                            style = MaterialTheme.typography.labelSmall.opticalTrim(),
                            color = semanticColors.scannerAccentGold,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Micro)
                        )
                    }
                }
            }

            // Badge Inferiore Readiness Luminanza (ImageAnalysis)
            androidx.compose.animation.AnimatedVisibility(
                visible = hasCameraPermission && cameraErrorMessage == null && isLowLight != null,
                enter = if (animationsEnabled) {
                    fadeIn(PeritoMotionTokens.gentleFade) +
                        scaleIn(initialScale = 0.92f, animationSpec = PeritoMotionTokens.snappySpring)
                } else {
                    EnterTransition.None
                },
                exit = if (animationsEnabled) fadeOut(PeritoMotionTokens.gentleFade) else ExitTransition.None,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AppSpacing.Tight)
                    .semantics { testTag = "scanner_readiness_badge" }
            ) {
                val lowLight = isLowLight == true
                Surface(
                    shape = RoundedCornerShape(50),
                    color = semanticColors.scannerSurface.copy(alpha = 0.84f),
                    border = BorderStroke(
                        0.8.dp,
                        if (lowLight) {
                            semanticColors.scannerAccentGold.copy(alpha = 0.75f)
                        } else {
                            semanticColors.scannerSuccess.copy(alpha = 0.75f)
                        }
                    )
                ) {
                    Text(
                        text = if (lowLight) "🌙 Luce bassa" else "☀️ Inquadratura nitida",
                        style = MaterialTheme.typography.labelSmall.opticalTrim(),
                        color = if (lowLight) semanticColors.scannerAccentGold else semanticColors.scannerSuccess,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Micro)
                    )
                }
            }

            if (shutterFlashAlpha.value > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = shutterFlashAlpha.value))
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
        ) {
            ScannerModePill(
                label = "⚖️ Verbale",
                selected = !isBurstMode && selectedScanMode == 1,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    isBurstMode = false
                    selectedScanMode = 1
                }
            )
            ScannerModePill(
                label = "🧱 Danni",
                selected = !isBurstMode && selectedScanMode == 2,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    isBurstMode = false
                    selectedScanMode = 2
                }
            )
            ScannerModePill(
                label = "📐 Misure",
                selected = !isBurstMode && selectedScanMode == 3,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    isBurstMode = false
                    selectedScanMode = 3
                }
            )
            ScannerModePill(
                label = if (burstFileList.isEmpty()) "⚡ Raffica" else "⚡ (${burstFileList.size})",
                selected = isBurstMode,
                modifier = Modifier.weight(1.15f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    isBurstMode = !isBurstMode
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.Tight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val galleryInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onPickFromGallery()
                },
                interactionSource = galleryInteraction,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .emilPressScale(galleryInteraction)
            ) {
                Text(
                    text = "🖼️ Galleria",
                    style = MaterialTheme.typography.labelMedium.opticalTrim(),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val shutterInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    if (isCapturing || cameraErrorMessage != null) return@Surface
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    scope.launch {
                        if (animationsEnabled) {
                            shutterFlashAlpha.snapTo(0.85f)
                            shutterFlashAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                            )
                        } else {
                            shutterFlashAlpha.snapTo(0f)
                        }
                    }
                    if (hasCameraPermission) {
                        isCapturing = true
                        imageCapture.takePicture(
                            Dispatchers.IO.asExecutor(),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    try {
                                        val finalBitmap = try {
                                            val rawBitmap = image.toBitmap()
                                            val rotation = image.imageInfo.rotationDegrees
                                            if (rotation != 0) {
                                                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                                                try {
                                                    Bitmap.createBitmap(
                                                        rawBitmap,
                                                        0,
                                                        0,
                                                        rawBitmap.width,
                                                        rawBitmap.height,
                                                        matrix,
                                                        true
                                                    )
                                                } finally {
                                                    runCatching { rawBitmap.recycle() }
                                                }
                                            } else {
                                                rawBitmap
                                            }
                                        } finally {
                                            runCatching { image.close() }
                                        }
                                        scope.launch(Dispatchers.Main) {
                                            isCapturing = false
                                            if (isScannerDisposed) {
                                                runCatching { finalBitmap.recycle() }
                                                return@launch
                                            }
                                            if (isBurstMode) {
                                                val shotIndex = ++burstShotCounter
                                                val saveJob = scope.launch(Dispatchers.IO) {
                                                    try {
                                                        val burstDir = File(context.cacheDir, "camera_burst").apply { mkdirs() }
                                                        val burstFile = File(burstDir, "burst_${System.currentTimeMillis()}_$shotIndex.jpg")
                                                        burstFile.outputStream().use { out ->
                                                            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                                                        }
                                                        finalBitmap.recycle()
                                                        withContext(Dispatchers.Main) {
                                                            if (isScannerDisposed) {
                                                                runCatching { burstFile.delete() }
                                                            } else {
                                                                burstFilePaths = burstFilePaths + burstFile.absolutePath
                                                                Toast.makeText(context, "📸 Foto #${burstFilePaths.size} acquisita!", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    } catch (_: Throwable) {
                                                        runCatching { finalBitmap.recycle() }
                                                        withContext(Dispatchers.Main) {
                                                            Toast.makeText(context, "Errore salvataggio foto raffica", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                }
                                                activeBurstSaveJobs.add(saveJob)
                                                saveJob.invokeOnCompletion {
                                                    scope.launch(Dispatchers.Main) {
                                                        activeBurstSaveJobs.remove(saveJob)
                                                    }
                                                }
                                            } else {
                                                onCaptureRealBitmap(finalBitmap, selectedScanMode)
                                            }
                                        }
                                    } catch (captureError: Throwable) {
                                        runCatching { image.close() }
                                        scope.launch(Dispatchers.Main) {
                                            isCapturing = false
                                            cameraErrorMessage = captureError.localizedMessage
                                                ?.takeIf { it.isNotBlank() }
                                                ?: "Errore durante lo scatto della fotocamera."
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    scope.launch(Dispatchers.Main) {
                                        isCapturing = false
                                        cameraErrorMessage = exception.localizedMessage
                                            ?.takeIf { it.isNotBlank() }
                                            ?: "Impossibile acquisire la foto dalla fotocamera."
                                    }
                                }
                            }
                        )
                    } else {
                        runCatching { camPermLauncher.launch(Manifest.permission.CAMERA) }.onFailure {
                            Toast.makeText(context, "Impossibile richiedere il permesso fotocamera", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                interactionSource = shutterInteraction,
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(4.dp, Color.White),
                modifier = Modifier
                    .size(72.dp)
                    .emilPressScale(shutterInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                    .semantics {
                        contentDescription = "Scatta scansione rilievo o documento"
                        testTag = "in_app_camera_shutter_button"
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AppSpacing.Micro)
                        .clip(CircleShape)
                        .background(semanticColors.scannerAccentGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = semanticColors.scannerSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            val systemCamInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onOpenSystemCamera()
                },
                interactionSource = systemCamInteraction,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .emilPressScale(systemCamInteraction)
            ) {
                Text(
                    text = "📷 Sistema",
                    style = MaterialTheme.typography.labelMedium.opticalTrim(),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(
            visible = isBurstMode && burstFileList.isNotEmpty(),
            enter = if (animationsEnabled) {
                fadeIn(PeritoMotionTokens.gentleFade) +
                    scaleIn(initialScale = 0.96f, animationSpec = PeritoMotionTokens.snappySpring)
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) fadeOut(PeritoMotionTokens.gentleFade) else ExitTransition.None
        ) {
            Button(
                onClick = {
                    if (isSavingBurst) return@Button
                    isSavingBurst = true
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    scope.launch {
                        try {
                            activeBurstSaveJobs.toList().joinAll()
                            val batch = burstFileList
                            burstFilePaths = emptyList()
                            if (batch.isNotEmpty()) {
                                onCaptureBurstFiles?.invoke(batch)
                            }
                        } finally {
                            isSavingBurst = false
                        }
                    }
                },
                enabled = !isSavingBurst && !isCapturing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = semanticColors.scannerAccentGold,
                    contentColor = semanticColors.scannerSurface
                ),
                shape = RoundedCornerShape(AppSpacing.Default),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = "📁 Salva Raffica (${burstFileList.size} foto) nel Fascicolo",
                    style = MaterialTheme.typography.labelLarge.tabular().opticalTrim(),
                    fontWeight = FontWeight.Bold,
                    color = semanticColors.scannerSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ScannerModePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val semanticColors = LocalPeritoSemanticColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = if (selected) semanticColors.scannerAccentGold else semanticColors.scannerControl,
        border = BorderStroke(
            1.dp,
            if (selected) semanticColors.scannerAccentGold else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .emilPressScale(interactionSource)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.tabular().opticalTrim(),
                color = if (selected) semanticColors.scannerSurface else Color.White.copy(alpha = 0.90f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
