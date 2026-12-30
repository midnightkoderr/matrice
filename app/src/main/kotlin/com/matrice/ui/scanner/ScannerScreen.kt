package com.matrice.ui.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.matrice.R
import com.matrice.domain.model.QrPayload
import com.matrice.domain.model.Symbology
import com.matrice.ui.editor.label
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun ScannerScreen(
    soundOnScan: Boolean,
    modifier: Modifier = Modifier,
    viewModel: ScannerViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var hasFlash by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onImagePicked(uri.toString())
    }

    val imageFailedText = stringResource(R.string.scanner_no_code_in_image)
    LaunchedEffect(state.imageFailed) {
        if (state.imageFailed) {
            snackbar.showSnackbar(imageFailedText)
            viewModel.onImageFailureShown()
        }
    }

    LaunchedEffect(state.feedbackDue) {
        if (state.feedbackDue) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            // Not in this effect, which ends as soon as the feedback counts as given
            if (soundOnScan) scope.launch { playScanSound() }
            viewModel.onFeedbackGiven()
        }
    }

    // The permission can also change in the system settings
    LifecycleResumeEffect(Unit) {
        hasPermission = context.hasCameraPermission()
        onPauseOrDispose { }
    }

    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.fillMaxSize()) {
            if (hasPermission) {
                CameraPreview(
                    torchOn = state.torchOn,
                    onFlashAvailable = { hasFlash = it },
                    onCode = viewModel::onCodeSeen,
                )
            } else {
                PermissionRequest(
                    onGranted = { hasPermission = true },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(padding)
                        .padding(32.dp),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(padding)
                    .padding(24.dp),
            ) {
                FilledTonalButton(
                    enabled = !state.readingImage,
                    onClick = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                ) {
                    Text(stringResource(R.string.scanner_pick_image))
                }
                if (hasPermission && hasFlash) {
                    FilledTonalButton(onClick = viewModel::onTorchToggled) {
                        Text(stringResource(if (state.torchOn) R.string.scanner_light_off else R.string.scanner_light_on))
                    }
                }
            }
        }
    }

    state.result?.let { ResultSheet(it, onDismiss = viewModel::onResultDismissed) }
}

@Composable
private fun PermissionRequest(onGranted: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted() else denied = true
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.scanner_permission_reason),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = { request.launch(Manifest.permission.CAMERA) }) {
            Text(stringResource(R.string.scanner_permission_allow))
        }
        // After repeated denials Android no longer shows the dialog, so offer the settings as well
        if (denied) {
            FilledTonalButton(
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            ) {
                Text(stringResource(R.string.scanner_permission_settings))
            }
        }
    }
}

@Composable
private fun CameraPreview(torchOn: Boolean, onFlashAvailable: (Boolean) -> Unit, onCode: (ScannedCode) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnCode by rememberUpdatedState(onCode)
    val currentOnFlashAvailable by rememberUpdatedState(onFlashAvailable)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner) {
        val analysisThread = Executors.newSingleThreadExecutor()
        var provider: ProcessCameraProvider? = null
        try {
            provider = ProcessCameraProvider.awaitInstance(context)
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider { surfaceRequest = it }
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1280, 960),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        )
                        .build(),
                )
                .build()
            val mainThread = ContextCompat.getMainExecutor(context)
            analysis.setAnalyzer(analysisThread, ZxingAnalyzer { code -> mainThread.execute { currentOnCode(code) } })
            val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                CameraSelector.DEFAULT_BACK_CAMERA
            } else {
                CameraSelector.DEFAULT_FRONT_CAMERA
            }
            val bound = provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            camera = bound
            currentOnFlashAvailable(bound.cameraInfo.hasFlashUnit())
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // CameraX reports a missing or blocked camera with several unrelated exception types
            failed = true
        } finally {
            provider?.unbindAll()
            analysisThread.shutdown()
        }
    }

    LaunchedEffect(camera, torchOn) {
        camera?.takeIf { it.cameraInfo.hasFlashUnit() }?.cameraControl?.enableTorch(torchOn)
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        surfaceRequest?.let {
            CameraXViewfinder(
                surfaceRequest = it,
                isTapToFocusEnabled = true,
                isPinchToZoomEnabled = true,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (failed) {
            Text(
                text = stringResource(R.string.scanner_camera_failed),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp),
            )
        } else {
            // Only a hint for aiming: the whole picture is scanned
            Box(
                Modifier
                    .size(260.dp)
                    .border(3.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(28.dp)),
            )
        }
    }
}

private suspend fun playScanSound() {
    val tone = try {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
    } catch (_: RuntimeException) {
        // All audio channels are in use
        return
    }
    try {
        tone.startTone(ToneGenerator.TONE_PROP_BEEP)
        delay(200)
    } finally {
        tone.release()
    }
}

/** What a code contains and what can be done with it. [moreActions] go below the usual ones. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ResultSheet(
    result: ScanResult,
    onDismiss: () -> Unit,
    moreActions: @Composable RowScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val payload = result.payload
    var noApp by remember(result) { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            val type = stringResource(payload.typeLabel())
            val title = when {
                result.symbology == Symbology.QR -> type
                payload is QrPayload.Text -> stringResource(result.symbology.label)
                else -> "${stringResource(result.symbology.label)} · $type"
            }
            Text(title, style = MaterialTheme.typography.titleLarge)
            SelectionContainer(
                Modifier
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(result.raw, style = MaterialTheme.typography.bodyLarge)
            }
            if (noApp) {
                Text(
                    text = stringResource(R.string.scanner_no_app),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            payload.openLabel()?.let { label ->
                Button(onClick = { noApp = !context.openPayload(result) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(label))
                }
            }
            if (payload is QrPayload.Wifi && payload.password.isNotEmpty()) {
                Button(
                    onClick = { context.copyText(payload.password, sensitive = true) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_copy_password))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = {
                        context.copyText(result.raw, sensitive = payload.isSecret)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_copy))
                }
                FilledTonalButton(onClick = { context.shareText(result.raw) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_share))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = moreActions)
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
