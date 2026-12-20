package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Log
import android.util.Size
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import java.util.concurrent.TimeUnit
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobManager
import com.example.ads.findActivity
import com.example.data.model.BarcodeTypeCategory
import com.example.mlkit.CameraAnalyzer
import com.example.mlkit.ContextActionHelper
import com.example.mlkit.UrlDetector
import com.example.ui.components.BarcodeDetailSheet
import com.example.ui.components.LinkPreviewChip
import com.example.ui.components.ScannerOverlay
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DarkBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.viewmodel.ScannerViewModel
import com.example.ui.viewmodel.SettingsViewModel
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    scannerViewModel: ScannerViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateToGalleryScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val scannerState by scannerViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.state.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var cameraControl: androidx.camera.core.CameraControl? by remember { mutableStateOf(null) }
    var cameraInfo: androidx.camera.core.CameraInfo? by remember { mutableStateOf(null) }
    var cameraProvider: ProcessCameraProvider? by remember { mutableStateOf(null) }
    var previewView: PreviewView? by remember { mutableStateOf(null) }
    var showZoomSlider by remember { mutableStateOf(false) }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val activity = remember(context) { context.findActivity() }
    val currentSettingsState by rememberUpdatedState(settingsState)
    val latestCameraProvider by rememberUpdatedState(cameraProvider)
    val cameraAnalyzer = remember {
        CameraAnalyzer { item ->
            scannerViewModel.onBarcodeDetected(
                item = item,
                vibrate = currentSettingsState.vibrateOnScan,
                beep = currentSettingsState.beepOnScan,
                autoCopy = currentSettingsState.autoCopy,
                autoOpenUrl = currentSettingsState.autoOpenUrl
            )
            activity?.let { act ->
                AdMobManager.onScanPerformed(act)
            }
        }
    }

    // Bind camera safely only when lens facing changes or cameraProvider/previewView is initialized
    LaunchedEffect(hasCameraPermission, scannerState.isFrontCamera, previewView, cameraProvider) {
        val provider = cameraProvider ?: return@LaunchedEffect
        val view = previewView ?: return@LaunchedEffect
        if (!hasCameraPermission) return@LaunchedEffect

        try {
            provider.unbindAll()

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = view.surfaceProvider
            }

            val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1280, 720),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val imageAnalysis = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, cameraAnalyzer)
                }

            val selector = if (scannerState.isFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            val camera = provider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                imageAnalysis
            )
            cameraControl = camera.cameraControl
            cameraInfo = camera.cameraInfo
            camera.cameraInfo.zoomState.value?.let { zoomState ->
                scannerViewModel.setMaxZoomRatio(zoomState.maxZoomRatio)
            }

            // Enable tap-to-focus on preview for sharp close-up QR scans
            view.setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    val point = view.meteringPointFactory.createPoint(event.x, event.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    camera.cameraControl.startFocusAndMetering(action)
                    v.performClick()
                }
                true
            }
        } catch (exc: Exception) {
            Log.e("ScannerScreen", "Failed to bind CameraX use cases", exc)
        }
    }

    // Sync analyzer state with viewModel paused flag
    LaunchedEffect(scannerState.isScanningPaused) {
        cameraAnalyzer.setScanningEnabled(!scannerState.isScanningPaused)
        if (!scannerState.isScanningPaused) {
            cameraAnalyzer.resetLastScanned()
        }
    }

    // Handle Flashlight
    LaunchedEffect(scannerState.isTorchOn, cameraControl) {
        try {
            cameraControl?.enableTorch(scannerState.isTorchOn)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Auto-turn off flashlight if user switches to front camera
    LaunchedEffect(scannerState.isFrontCamera) {
        if (scannerState.isFrontCamera && scannerState.isTorchOn) {
            scannerViewModel.toggleTorch()
        }
    }

    // Handle Zoom
    LaunchedEffect(scannerState.zoomRatio, cameraControl) {
        cameraControl?.setZoomRatio(scannerState.zoomRatio)
    }

    // Only unbind camera and shut down analyzer/executor when leaving ScannerScreen completely
    DisposableEffect(Unit) {
        onDispose {
            try {
                latestCameraProvider?.unbindAll()
            } catch (e: Exception) {
                Log.w("ScannerScreen", "Error unbinding camera provider", e)
            }
            cameraAnalyzer.close()
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        if (hasCameraPermission) {
            // Camera Preview (Using COMPATIBLE mode / TextureView for Compose compatibility)
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            try {
                                cameraProvider = future.get()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView = this
                    }
                }
            )

            // High-Tech Scanner Reticle Overlay
            ScannerOverlay(
                modifier = Modifier.fillMaxSize(),
                isScanning = !scannerState.isScanningPaused,
                cornerColor = CyanPrimary,
                laserColor = CyanPrimary
            )

            // Top Status & Floating Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Action Pills Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flash Toggle
                    GlassIconButton(
                        icon = if (scannerState.isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = if (scannerState.isTorchOn) "Turn Flashlight Off" else "Turn Flashlight On",
                        isActive = scannerState.isTorchOn,
                        activeColor = Color(0xFFFBBF24),
                        onClick = { scannerViewModel.toggleTorch() },
                        modifier = Modifier.testTag("top_flashlight_button"),
                        size = 48
                    )

                    // Batch Scan Indicator / Switcher
                    Surface(
                        color = if (scannerState.isBatchMode) EmeraldSuccess.copy(alpha = 0.25f) else Color(0x66000000),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { scannerViewModel.toggleBatchMode() }
                            .border(
                                width = 1.dp,
                                color = if (scannerState.isBatchMode) EmeraldSuccess else Color(0x33FFFFFF),
                                shape = RoundedCornerShape(20.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = if (scannerState.isBatchMode) EmeraldSuccess else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (scannerState.isBatchMode) "Batch Mode (${scannerState.batchCount})" else "Single Scan",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Flip Camera
                    GlassIconButton(
                        icon = Icons.Default.Cameraswitch,
                        contentDescription = "Flip Camera",
                        isActive = scannerState.isFrontCamera,
                        activeColor = CyanPrimary,
                        onClick = { scannerViewModel.toggleCamera() }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Frame Guidance Text
                Surface(
                    color = Color(0x99000000),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (scannerState.isScanningPaused) "Scanning paused" else "Point camera at QR Code or Barcode",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // Flashlight Active Indicator
                if (scannerState.isTorchOn) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color(0xCCFBBF24),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = Color(0xFF78350F),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Flashlight Active",
                                color = Color(0xFF78350F),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom Floating Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 90.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Floating Detected URL Chip Preview (if URL detected and sheet is not active)
                val detectedLastUrl = remember(scannerState.lastScannedItem) {
                    scannerState.lastScannedItem?.let { item ->
                        if (item.typeCategory == BarcodeTypeCategory.URL) item.url ?: item.rawValue
                        else UrlDetector.extractUrls(item.rawValue).firstOrNull()
                    }
                }

                AnimatedVisibility(
                    visible = detectedLastUrl != null && scannerState.activeResult == null,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
                ) {
                    if (detectedLastUrl != null) {
                        Row(
                            modifier = Modifier.padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LinkPreviewChip(
                                url = detectedLastUrl,
                                compact = true,
                                onClick = {
                                    ContextActionHelper.openUrl(context, detectedLastUrl)
                                }
                            )
                        }
                    }
                }

                // Zoom Slider Toggle Card
                AnimatedVisibility(
                    visible = showZoomSlider,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xCC0F172A))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Slider(
                                value = scannerState.zoomRatio,
                                onValueChange = { scannerViewModel.setZoomRatio(it) },
                                valueRange = 1f..scannerState.maxZoomRatio.coerceAtMost(5f),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanPrimary,
                                    activeTrackColor = CyanPrimary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                )
                            )
                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${String.format("%.1f", scannerState.zoomRatio)}x",
                                color = CyanPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }

                // Main Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flashlight Toggle Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassIconButton(
                            icon = if (scannerState.isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = if (scannerState.isTorchOn) "Turn Flashlight Off" else "Turn Flashlight On",
                            isActive = scannerState.isTorchOn,
                            activeColor = Color(0xFFFBBF24),
                            onClick = { scannerViewModel.toggleTorch() },
                            size = 52,
                            modifier = Modifier.testTag("flashlight_toggle_button")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (scannerState.isTorchOn) "Flash On" else "Flash",
                            color = if (scannerState.isTorchOn) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = if (scannerState.isTorchOn) FontWeight.Bold else FontWeight.Normal
                        )
                    }

                    // Gallery Image Scan Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassIconButton(
                            icon = Icons.Default.Image,
                            contentDescription = "Scan Image from Gallery",
                            onClick = onNavigateToGalleryScan,
                            size = 52,
                            modifier = Modifier.testTag("gallery_button")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Gallery", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }

                    // Pause / Resume Center Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = if (scannerState.isScanningPaused) EmeraldSuccess else CyanPrimary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable { scannerViewModel.toggleScanningPaused() }
                                .testTag("scan_pause_resume_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (scannerState.isScanningPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (scannerState.isScanningPaused) "Resume" else "Pause",
                                    tint = Color(0xFF00363D),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (scannerState.isScanningPaused) "Resume" else "Pause",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Zoom Toggle Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassIconButton(
                            icon = Icons.Default.ZoomIn,
                            contentDescription = "Zoom",
                            isActive = showZoomSlider,
                            activeColor = CyanPrimary,
                            onClick = { showZoomSlider = !showZoomSlider },
                            size = 52,
                            modifier = Modifier.testTag("zoom_button")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Zoom", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
            }
        } else {
            // Camera Permission Request View
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = CyanPrimary.copy(alpha = 0.15f),
                    shape = CircleShape,
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Camera Permission Needed",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "QR Code Scanner uses Google ML Kit for instant on-device camera barcode recognition. Please grant camera access to start scanning.",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D)),
                    modifier = Modifier.fillMaxWidth(0.7f)
                ) {
                    Text("Grant Camera Access", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }

        // Active Barcode Result Bottom Sheet
        scannerState.activeResult?.let { item ->
            BarcodeDetailSheet(
                item = item,
                onDismiss = { scannerViewModel.dismissActiveResult() },
                onToggleFavorite = { scannerViewModel.toggleFavorite(it) },
                onSaveNote = { itm, note -> scannerViewModel.saveNote(itm, note) }
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    activeColor: Color = CyanPrimary,
    size: Int = 48
) {
    Surface(
        color = if (isActive) activeColor.copy(alpha = 0.25f) else Color(0x66000000),
        shape = CircleShape,
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                color = if (isActive) activeColor else Color(0x33FFFFFF),
                shape = CircleShape
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) activeColor else Color.White,
                modifier = Modifier.size((size * 0.52).dp)
            )
        }
    }
}
