package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.media.ImageReader
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.provider.Settings
import android.util.Size
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalProofPalette
import com.example.ui.viewmodel.ScanStage
import com.example.ui.viewmodel.ScanUiState
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScanScreen(
    uiState: ScanUiState,
    onNavigateBack: () -> Unit,
    onJpegCaptured: (ByteArray, RectF?) -> Unit,
    onImageUriPicked: (Context, Uri) -> Unit,
    onSelectReviewCell: (Int) -> Unit,
    onSetCellDigit: (Int) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onRetake: () -> Unit,
    onValidateAndImport: () -> Unit,
    onClearError: () -> Unit,
    onOpenPuzzle: (String) -> Unit,
    onConsumeImportedNav: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var flashEnabled by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageUriPicked(context, uri)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(uiState.importedPuzzleIdToOpen) {
        val targetId = uiState.importedPuzzleIdToOpen
        if (targetId != null) {
            onConsumeImportedNav()
            onOpenPuzzle(targetId)
        }
    }

    val cameraController = remember(context) { Camera2Controller(context.applicationContext) }

    DisposableEffect(cameraController) {
        onDispose {
            cameraController.release()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("scan_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = if (uiState.stage == ScanStage.VIEWFINDER) {
                            stringResource(R.string.scan_title)
                        } else {
                            stringResource(R.string.scan_review_title)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                actions = {
                    if (uiState.stage == ScanStage.VIEWFINDER && hasCameraPermission) {
                        IconButton(
                            onClick = {
                                flashEnabled = !flashEnabled
                                cameraController.setTorch(flashEnabled)
                            },
                            modifier = Modifier.testTag("flash_toggle_button")
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (flashEnabled) R.drawable.ic_flash_on else R.drawable.ic_flash_off
                                ),
                                contentDescription = stringResource(R.string.cd_flash_toggle)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onClearError()
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("pick_photo_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_photo_library),
                            contentDescription = stringResource(R.string.cd_pick_photo)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            when (uiState.stage) {
                ScanStage.VIEWFINDER -> {
                    if (hasCameraPermission) {
                        Camera2ViewfinderContent(
                            controller = cameraController,
                            flashEnabled = flashEnabled,
                            isProcessing = uiState.isProcessingImage,
                            errorMessage = uiState.errorMessage,
                            onCapture = { roi ->
                                cameraController.captureStillJpeg { bytes ->
                                    if (bytes != null) {
                                        onJpegCaptured(bytes, roi)
                                    }
                                }
                            },
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    } else {
                        CameraPermissionCard(
                            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onOpenSettings = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            },
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                }
                ScanStage.REVIEW -> {
                    ScanReviewContent(
                        uiState = uiState,
                        onSelectCell = onSelectReviewCell,
                        onSetDigit = onSetCellDigit,
                        onUpdateTitle = onUpdateTitle,
                        onRetake = onRetake,
                        onValidateAndImport = onValidateAndImport
                    )
                }
            }
        }
    }
}

@Composable
private fun Camera2ViewfinderContent(
    controller: Camera2Controller,
    flashEnabled: Boolean,
    isProcessing: Boolean,
    errorMessage: String?,
    onCapture: (RectF) -> Unit,
    onPickPhoto: () -> Unit
) {
    val palette = LocalProofPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    DisposableEffect(lifecycleOwner, controller, textureViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val tv = textureViewRef
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (tv != null && tv.isAvailable) {
                        controller.openAndStartPreview(tv, flashEnabled)
                    }
                }
                Lifecycle.Event.ON_PAUSE -> controller.closeCamera()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.closeCamera()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val guideSide = minOf(containerW, containerH) * 0.78f
        val guideLeft = (containerW - guideSide) * 0.5f
        val guideTop = ((containerH - guideSide) * 0.44f).coerceAtLeast(16f)

        val normalizedGuideRoi = remember(containerW, containerH) {
            RectF(
                (guideLeft / containerW).coerceIn(0f, 1f),
                (guideTop / containerH).coerceIn(0f, 1f),
                ((guideLeft + guideSide) / containerW).coerceIn(0f, 1f),
                ((guideTop + guideSide) / containerH).coerceIn(0f, 1f)
            )
        }

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .clickable { controller.triggerAutoFocus() },
            factory = { ctx ->
                TextureView(ctx).apply {
                    textureViewRef = this
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            controller.openAndStartPreview(this@apply, flashEnabled)
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            controller.configureTransform(this@apply, w, h)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            controller.closeCamera()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            }
        )

        // Darkened viewfinder scrim with crisp 9x9 alignment cutout & emerald corner brackets
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(Color.Black.copy(alpha = 0.52f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(guideLeft, guideTop),
                size = androidx.compose.ui.geometry.Size(guideSide, guideSide),
                cornerRadius = CornerRadius(12f, 12f),
                blendMode = BlendMode.Clear
            )

            // Faint 9x9 guide lines inside the cutout
            val cell = guideSide / 9f
            for (i in 1..8) {
                val offset = cell * i
                val isMajor = i % 3 == 0
                val lineColor = Color.White.copy(alpha = if (isMajor) 0.45f else 0.18f)
                val stroke = if (isMajor) 2.2f else 1f
                drawLine(
                    color = lineColor,
                    start = Offset(guideLeft + offset, guideTop),
                    end = Offset(guideLeft + offset, guideTop + guideSide),
                    strokeWidth = stroke
                )
                drawLine(
                    color = lineColor,
                    start = Offset(guideLeft, guideTop + offset),
                    end = Offset(guideLeft + guideSide, guideTop + offset),
                    strokeWidth = stroke
                )
            }

            // Outer glowing frame border
            drawRoundRect(
                color = palette.emerald,
                topLeft = Offset(guideLeft, guideTop),
                size = androidx.compose.ui.geometry.Size(guideSide, guideSide),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 4.5f)
            )
        }

        // Top instructional pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp, start = 16.dp, end = 16.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.68f)
        ) {
            Text(
                text = stringResource(R.string.scan_align_hint),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        if (errorMessage != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Bottom capture bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPickPhoto,
                enabled = !isProcessing,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.45f),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo_library),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gallery")
            }

            Surface(
                onClick = { if (!isProcessing) onCapture(normalizedGuideRoi) },
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier
                    .size(72.dp)
                    .border(4.dp, palette.emerald, CircleShape)
                    .testTag("camera_capture_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_camera),
                            contentDescription = "Capture Sudoku",
                            tint = Color(0xFF161925),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(88.dp))
        }
    }
}

@Composable
private fun CameraPermissionCard(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickPhoto: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_camera),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Camera Access Needed",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Grant Camera permission to scan printed Sudokus live via Camera2, or pick an existing screenshot/photo without any permissions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grant Camera Permission")
                }
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_photo_library),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Photo / Screenshot")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open App Settings")
                }
            }
        }
    }
}

@Composable
private fun ScanReviewContent(
    uiState: ScanUiState,
    onSelectCell: (Int) -> Unit,
    onSetDigit: (Int) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onRetake: () -> Unit,
    onValidateAndImport: () -> Unit
) {
    val palette = LocalProofPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary header with warped scan preview thumbnail
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.croppedBoard?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Cropped Sudoku scan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${uiState.detectedCluesCount} clues detected" +
                            if (uiState.gridAutoSnapped) " · Grid snapped" else "",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(R.string.scan_review_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Editable 9x9 verification grid
        EditableScanGrid(
            digits = uiState.scannedDigits,
            confidences = uiState.confidences,
            selectedCell = uiState.selectedCell,
            onCellTap = onSelectCell,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        )

        // Compact 1-tap digit keypad when any cell is selected
        if (uiState.selectedCell != null) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (d in 1..5) {
                        DigitPadButton(
                            label = d.toString(),
                            onClick = { onSetDigit(d) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (d in 6..9) {
                        DigitPadButton(
                            label = d.toString(),
                            onClick = { onSetDigit(d) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DigitPadButton(
                        label = "Clr",
                        onClick = { onSetCellDigitZero(onSetDigit) },
                        modifier = Modifier.weight(1f),
                        isClear = true
                    )
                }
            }
        }

        OutlinedTextField(
            value = uiState.puzzleTitle,
            onValueChange = onUpdateTitle,
            label = { Text("Puzzle Title") },
            singleLine = true,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .testTag("scan_title_input")
        )

        if (uiState.errorMessage != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRetake,
                enabled = !uiState.isValidatingWithClingo,
                modifier = Modifier
                    .weight(1f)
                    .testTag("retake_scan_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retake")
            }

            Button(
                onClick = onValidateAndImport,
                enabled = !uiState.isValidatingWithClingo,
                modifier = Modifier
                    .weight(1.7f)
                    .testTag("validate_scan_button")
            ) {
                if (uiState.isValidatingWithClingo) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking Clingo 6...")
                } else {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Validate & Play")
                }
            }
        }

        // Tiny legend for low-confidence amber cells
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.amberContainer)
            )
            Text(
                text = "Amber tint = lower OCR confidence, tap to double-check",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun onSetCellDigitZero(onSetDigit: (Int) -> Unit) = onSetDigit(0)

@Composable
private fun DigitPadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isClear: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isClear) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = if (isClear) null else JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (isClear) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun EditableScanGrid(
    digits: List<Int>,
    confidences: List<Float>,
    selectedCell: Int?,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val borderMajor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val borderMinor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, borderMajor, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 9) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    for (c in 0 until 9) {
                        val idx = r * 9 + c
                        val value = digits[idx]
                        val conf = confidences[idx]
                        val isSelected = selectedCell == idx
                        val lowConf = value != 0 && conf < 0.62f

                        val cellBg = when {
                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            lowConf -> palette.amberContainer
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(cellBg)
                                .clickable { onCellTap(idx) }
                                .border(
                                    width = if (isSelected) 2.dp else 0.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else borderMinor
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (value in 1..9) {
                                Text(
                                    text = value.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Crisp 3x3 subgrid lines drawn over cell borders
        Canvas(modifier = Modifier.fillMaxSize()) {
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            for (i in 1..2) {
                drawLine(
                    color = borderMajor,
                    start = Offset(thirdW * i, 0f),
                    end = Offset(thirdW * i, size.height),
                    strokeWidth = 3f
                )
                drawLine(
                    color = borderMajor,
                    start = Offset(0f, thirdH * i),
                    end = Offset(size.width, thirdH * i),
                    strokeWidth = 3f
                )
            }
        }
    }
}

/**
 * Self-contained, lightweight android.hardware.camera2 preview & still JPEG capture helper.
 */
private class Camera2Controller(private val appContext: Context) {

    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var handlerThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewBuilder: CaptureRequest.Builder? = null
    private var previewSize: Size = Size(1280, 960)
    private var sensorOrientation: Int = 0
    private var activeCameraId: String? = null
    private var isTorchOn: Boolean = false
    private var pendingCaptureCallback: ((ByteArray?) -> Unit)? = null

    @SuppressLint("MissingPermission")
    fun openAndStartPreview(textureView: TextureView, torch: Boolean) {
        isTorchOn = torch
        if (cameraDevice != null) {
            configureTransform(textureView, textureView.width, textureView.height)
            return
        }
        startThread()
        val camId = chooseCameraId() ?: return
        activeCameraId = camId

        val chars = cameraManager.getCameraCharacteristics(camId)
        sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val previewChoices = map?.getOutputSizes(SurfaceTexture::class.java) ?: emptyArray()
        previewSize = pickBestSize(previewChoices, 1280, 960)
        val jpegChoices = map?.getOutputSizes(ImageFormat.JPEG) ?: emptyArray()
        val jpegSize = pickBestSize(jpegChoices, 1440, 1080)

        imageReader?.close()
        imageReader = ImageReader.newInstance(jpegSize.width, jpegSize.height, ImageFormat.JPEG, 2).apply {
            setOnImageAvailableListener({ reader ->
                val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                val bytes = try {
                    val buf = image.planes[0].buffer
                    ByteArray(buf.remaining()).also { buf.get(it) }
                } finally {
                    image.close()
                }
                val cb = pendingCaptureCallback
                pendingCaptureCallback = null
                cb?.invoke(bytes)
            }, bgHandler)
        }

        configureTransform(textureView, textureView.width, textureView.height)

        runCatching {
            cameraManager.openCamera(camId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    startPreviewSession(camera, textureView)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                }
            }, bgHandler)
        }
    }

    private fun startPreviewSession(camera: CameraDevice, textureView: TextureView) {
        val st = textureView.surfaceTexture ?: return
        st.setDefaultBufferSize(previewSize.width, previewSize.height)
        val previewSurface = Surface(st)
        val readerSurface = imageReader?.surface ?: return

        runCatching {
            val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(
                    CaptureRequest.FLASH_MODE,
                    if (isTorchOn) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF
                )
            }
            previewBuilder = builder

            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                listOf(previewSurface, readerSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        runCatching {
                            session.setRepeatingRequest(builder.build(), null, bgHandler)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) = Unit
                },
                bgHandler
            )
        }
    }

    fun setTorch(enabled: Boolean) {
        isTorchOn = enabled
        val session = captureSession ?: return
        val builder = previewBuilder ?: return
        builder.set(
            CaptureRequest.FLASH_MODE,
            if (enabled) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF
        )
        runCatching { session.setRepeatingRequest(builder.build(), null, bgHandler) }
    }

    fun triggerAutoFocus() {
        val session = captureSession ?: return
        val builder = previewBuilder ?: return
        runCatching {
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
            session.capture(builder.build(), null, bgHandler)
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
        }
    }

    fun captureStillJpeg(onResult: (ByteArray?) -> Unit) {
        val camera = cameraDevice
        val session = captureSession
        val readerSurface = imageReader?.surface
        if (camera == null || session == null || readerSurface == null) {
            onResult(null)
            return
        }
        pendingCaptureCallback = onResult

        runCatching {
            val captureBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(readerSurface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(
                    CaptureRequest.FLASH_MODE,
                    if (isTorchOn) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF
                )
                set(CaptureRequest.JPEG_ORIENTATION, computeJpegOrientation())
            }
            session.capture(
                captureBuilder.build(),
                object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult
                    ) = Unit
                },
                bgHandler
            )
        }.onFailure {
            pendingCaptureCallback = null
            onResult(null)
        }
    }

    fun configureTransform(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        if (viewWidth == 0 || viewHeight == 0) return
        val rotation = getDisplayRotation()
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val bufferRect = RectF(0f, 0f, previewSize.height.toFloat(), previewSize.width.toFloat())
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()

        val scale = maxOf(
            viewHeight.toFloat() / previewSize.width.toFloat(),
            viewWidth.toFloat() / previewSize.height.toFloat()
        )
        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            val s = maxOf(
                viewHeight.toFloat() / previewSize.height.toFloat(),
                viewWidth.toFloat() / previewSize.width.toFloat()
            )
            matrix.postScale(s, s, centerX, centerY)
            matrix.postRotate((90 * (rotation - 2)).toFloat(), centerX, centerY)
        } else {
            val sx = (previewSize.height.toFloat() * scale) / viewWidth.toFloat()
            val sy = (previewSize.width.toFloat() * scale) / viewHeight.toFloat()
            matrix.setScale(sx, sy, centerX, centerY)
            if (rotation == Surface.ROTATION_180) {
                matrix.postRotate(180f, centerX, centerY)
            }
        }
        textureView.setTransform(matrix)
    }

    fun closeCamera() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { imageReader?.close() }
        imageReader = null
        stopThread()
    }

    fun release() {
        closeCamera()
        pendingCaptureCallback = null
    }

    private fun chooseCameraId(): String? {
        return runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull()
        }.getOrNull()
    }

    private fun pickBestSize(choices: Array<Size>, targetW: Int, targetH: Int): Size {
        if (choices.isEmpty()) return Size(targetW, targetH)
        return choices.minByOrNull { size ->
            val areaPenalty = abs(size.width * size.height - targetW * targetH)
            val tooBig = if (size.width > 1920 || size.height > 1920) 5_000_000 else 0
            areaPenalty + tooBig
        } ?: choices.first()
    }

    @Suppress("DEPRECATION")
    private fun getDisplayRotation(): Int {
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return wm.defaultDisplay?.rotation ?: Surface.ROTATION_0
    }

    private fun computeJpegOrientation(): Int {
        val deviceRotation = when (getDisplayRotation()) {
            Surface.ROTATION_0 -> 0
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return (sensorOrientation - deviceRotation + 360) % 360
    }

    private fun startThread() {
        if (handlerThread != null) return
        handlerThread = HandlerThread("ProofdokuCamera2").also {
            it.start()
            bgHandler = Handler(it.looper)
        }
    }

    private fun stopThread() {
        handlerThread?.quitSafely()
        runCatching { handlerThread?.join(500) }
        handlerThread = null
        bgHandler = null
    }
}
