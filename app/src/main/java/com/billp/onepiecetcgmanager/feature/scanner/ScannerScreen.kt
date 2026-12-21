package com.billp.onepiecetcgmanager.feature.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.designsystem.component.MessageWithAction
import com.billp.onepiecetcgmanager.data.scanner.SCANNER_PHOTO_ASPECT_RATIO
import com.billp.onepiecetcgmanager.data.scanner.cardFrameSize
import kotlinx.coroutines.CancellationException

/** The test tag of the camera preview area. */
const val SCANNER_VIEWFINDER_TAG = "scanner_viewfinder"

/** A card's corner radius as a share of its width (about 3 mm of 63 mm). */
private const val CARD_CORNER_FRACTION = 0.05f

/** How much the area outside the card frame is darkened. */
private const val FRAME_SCRIM_ALPHA = 0.5f

/**
 * Photographs a card, suggests matching catalog cards and adds the one the user confirms. The camera
 * runs only while this screen is visible.
 */
@Composable
fun ScannerScreen(
    modifier: Modifier = Modifier,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val manualSearch by viewModel.manualSearch.collectAsStateWithLifecycle()
    val searchResults = viewModel.searchResults.collectAsLazyPagingItems()
    val hasCamera = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val permission = rememberCameraPermission()
    val camera = remember(context) { ScannerCamera(context.applicationContext) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraFailed by remember { mutableStateOf(false) }
    var cameraAttempt by remember { mutableIntStateOf(0) }

    val cameraStatus = when {
        !hasCamera -> CameraStatus.NO_CAMERA
        permission.state != PermissionState.GRANTED -> permission.state.toCameraStatus()
        cameraFailed -> CameraStatus.UNAVAILABLE
        else -> CameraStatus.READY
    }
    if (cameraStatus == CameraStatus.READY) {
        LaunchedEffect(camera, lifecycleOwner, cameraAttempt) {
            try {
                camera.bind(lifecycleOwner)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cameraFailed = true
            }
        }
    }

    val surfaceRequest by camera.surfaceRequest.collectAsStateWithLifecycle()
    val hasTorch by camera.hasTorch.collectAsStateWithLifecycle()
    val isTorchOn by camera.isTorchOn.collectAsStateWithLifecycle()

    manualSearch?.let { search ->
        ManualCardSearch(
            state = search,
            results = searchResults,
            onTextChange = viewModel::onManualSearchTextChange,
            onCardPicked = viewModel::onManualCardPicked,
            onClose = viewModel::onManualSearchClosed,
            modifier = modifier,
        )
        return
    }
    ScannerScreen(
        uiState = uiState,
        message = message,
        cameraStatus = cameraStatus,
        torch = TorchState(isAvailable = hasTorch, isOn = isTorchOn),
        actions = ScannerActions(
            onRequestPermission = permission.request,
            onOpenSettings = { context.startActivity(appSettingsIntent(context)) },
            onRetryCamera = {
                cameraFailed = false
                cameraAttempt++
            },
            onTakePhoto = {
                if (viewModel.onCaptureStarted()) {
                    camera.takePhoto(onPhoto = viewModel::onPhotoCaptured, onError = viewModel::onCaptureFailed)
                }
            },
            onToggleTorch = { camera.setTorch(!isTorchOn) },
            onScanAgain = viewModel::onScanAgain,
            onCandidateSelected = viewModel::onCandidateSelected,
            onQuantityChange = viewModel::onQuantityChange,
            onAddToCollection = viewModel::onAddToCollection,
            onMessageShown = viewModel::onMessageShown,
            onSearchManually = viewModel::onSearchManually,
        ),
        modifier = modifier,
        viewfinder = { viewfinderModifier ->
            surfaceRequest?.let { CameraXViewfinder(surfaceRequest = it, modifier = viewfinderModifier) }
        },
    )
}

/**
 * The scanner for a given state. [message] is shown in a snackbar, then reported as shown.
 * [viewfinder] draws the camera preview in the modifier it is given; tests leave it empty.
 */
@Composable
fun ScannerScreen(
    uiState: ScannerUiState,
    cameraStatus: CameraStatus,
    torch: TorchState,
    actions: ScannerActions,
    modifier: Modifier = Modifier,
    message: ScannerMessage? = null,
    viewfinder: @Composable (Modifier) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = message?.text()
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            currentActions.onMessageShown()
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        ScannerContent(uiState, cameraStatus, torch, actions, viewfinder)
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ScannerMessage.text(): String = when (this) {
    is ScannerMessage.Added -> stringResource(R.string.scanner_added, quantity, cardName)
    ScannerMessage.AddFailed -> stringResource(R.string.scanner_add_failed)
}

@Composable
private fun ScannerContent(
    uiState: ScannerUiState,
    cameraStatus: CameraStatus,
    torch: TorchState,
    actions: ScannerActions,
    viewfinder: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (cameraStatus) {
        CameraStatus.NO_CAMERA -> MessageWithAction(
            message = stringResource(R.string.scanner_no_camera),
            modifier = modifier,
        )
        CameraStatus.PERMISSION_NOT_REQUESTED -> PermissionRequest(
            title = stringResource(R.string.scanner_permission_title),
            message = stringResource(R.string.scanner_permission_message),
            actionLabel = stringResource(R.string.scanner_permission_allow),
            onAction = actions.onRequestPermission,
            modifier = modifier,
        )
        CameraStatus.PERMISSION_DENIED -> PermissionRequest(
            title = null,
            message = stringResource(R.string.scanner_permission_denied),
            actionLabel = stringResource(R.string.scanner_permission_allow),
            onAction = actions.onRequestPermission,
            modifier = modifier,
        )
        CameraStatus.PERMISSION_PERMANENTLY_DENIED -> PermissionRequest(
            title = null,
            message = stringResource(R.string.scanner_permission_permanently_denied),
            actionLabel = stringResource(R.string.scanner_open_settings),
            onAction = actions.onOpenSettings,
            modifier = modifier,
        )
        CameraStatus.UNAVAILABLE -> MessageWithAction(
            message = stringResource(R.string.scanner_camera_unavailable),
            modifier = modifier,
            actionLabel = stringResource(R.string.scanner_try_again),
            onAction = actions.onRetryCamera,
        )
        CameraStatus.READY -> CameraContent(uiState, torch, actions, viewfinder, modifier)
    }
}

@Composable
private fun PermissionRequest(
    title: String?,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_photo_camera),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        if (title != null) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        }
        Text(text = message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Button(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun CameraContent(
    uiState: ScannerUiState,
    torch: TorchState,
    actions: ScannerActions,
    viewfinder: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The preview shows the whole photo, so the frame drawn on it is the region that is read.
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val aspectRatio = if (isLandscape) 1f / SCANNER_PHOTO_ASPECT_RATIO else SCANNER_PHOTO_ASPECT_RATIO
    val candidates = (uiState as? ScannerUiState.Identified)?.identification?.candidates.orEmpty()
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (uiState is ScannerUiState.Identified && candidates.isNotEmpty()) {
                // A new scan starts a new carousel on its best match.
                key(uiState.identification) {
                    CandidateCarousel(
                        candidates = candidates,
                        selectedIndex = uiState.selectedIndex,
                        onSelected = actions.onCandidateSelected,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                Viewfinder(uiState, viewfinder, aspectRatio)
            }
        }
        ScannerControls(uiState, torch, actions)
    }
}

/** The camera preview with the card frame, and progress while a photo is read. */
@Composable
private fun Viewfinder(uiState: ScannerUiState, viewfinder: @Composable (Modifier) -> Unit, aspectRatio: Float) {
    Box(
        modifier = Modifier
            .aspectRatio(aspectRatio)
            .testTag(SCANNER_VIEWFINDER_TAG),
        contentAlignment = Alignment.Center,
    ) {
        viewfinder(Modifier.fillMaxSize())
        CardFrame(Modifier.fillMaxSize())
        if (uiState == ScannerUiState.Processing) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(color = Color.White)
                Text(text = stringResource(R.string.scanner_processing), color = Color.White)
            }
        }
    }
}

/** Darkens the photo around the card frame and outlines the frame. */
@Composable
private fun CardFrame(modifier: Modifier = Modifier) {
    Canvas(modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        val frame = cardFrameSize(size.width, size.height)
        val topLeft = Offset((size.width - frame.width) / 2, (size.height - frame.height) / 2)
        val frameSize = Size(frame.width, frame.height)
        val corner = CornerRadius(frame.width * CARD_CORNER_FRACTION)
        drawRect(Color.Black.copy(alpha = FRAME_SCRIM_ALPHA))
        drawRoundRect(Color.Transparent, topLeft, frameSize, corner, blendMode = BlendMode.Clear)
        drawRoundRect(Color.White, topLeft, frameSize, corner, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
private fun ScannerControls(uiState: ScannerUiState, torch: TorchState, actions: ScannerActions) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (uiState) {
            ScannerUiState.Ready, ScannerUiState.Processing -> {
                Text(
                    text = stringResource(R.string.scanner_guidance),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                CaptureRow(isReady = uiState == ScannerUiState.Ready, torch = torch, actions = actions)
            }
            ScannerUiState.NoText -> ScanOutcome(
                message = stringResource(R.string.scanner_no_text),
                actions = actions,
            )
            ScannerUiState.Failed -> ScanOutcome(
                message = stringResource(R.string.scanner_failed),
                actions = actions,
            )
            is ScannerUiState.Identified -> if (uiState.identification.candidates.isEmpty()) {
                NoMatchPanel(uiState, actions)
            } else {
                ScanResultPanel(uiState, actions)
            }
        }
    }
}

@Composable
private fun CaptureRow(isReady: Boolean, torch: TorchState, actions: ScannerActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (torch.isAvailable) {
                IconButton(onClick = actions.onToggleTorch) {
                    Icon(
                        painter = painterResource(if (torch.isOn) R.drawable.ic_flash_on else R.drawable.ic_flash_off),
                        contentDescription = stringResource(
                            if (torch.isOn) R.string.scanner_torch_off else R.string.scanner_torch_on,
                        ),
                    )
                }
            }
        }
        FilledIconButton(
            onClick = actions.onTakePhoto,
            enabled = isReady,
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_photo_camera),
                contentDescription = stringResource(R.string.scanner_take_photo),
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.size(48.dp))
    }
}

/** A scan that found nothing to suggest: try again, or look the card up instead. */
@Composable
private fun ScanOutcome(message: String, actions: ScannerActions) {
    Text(text = message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = actions.onScanAgain) { Text(stringResource(R.string.scanner_try_again)) }
        OutlinedButton(onClick = actions.onSearchManually) {
            Text(stringResource(R.string.scanner_search_manually))
        }
    }
}

private enum class PermissionState { GRANTED, NOT_REQUESTED, DENIED, PERMANENTLY_DENIED }

private fun PermissionState.toCameraStatus(): CameraStatus = when (this) {
    PermissionState.GRANTED -> CameraStatus.READY
    PermissionState.NOT_REQUESTED -> CameraStatus.PERMISSION_NOT_REQUESTED
    PermissionState.DENIED -> CameraStatus.PERMISSION_DENIED
    PermissionState.PERMANENTLY_DENIED -> CameraStatus.PERMISSION_PERMANENTLY_DENIED
}

private class CameraPermission(val state: PermissionState, val request: () -> Unit)

/**
 * The camera permission, checked again whenever the screen resumes (for example after returning from
 * the system settings). Android reports "denied for good" only as "no rationale after a request", so
 * a refusal from an earlier session first shows as not requested, until the next request returns at once.
 */
@Composable
private fun rememberCameraPermission(): CameraPermission {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val isGranted = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val showsRationale = {
        activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }
    var granted by remember { mutableStateOf(isGranted()) }
    var rationale by remember { mutableStateOf(showsRationale()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
        requested = true
        rationale = showsRationale()
    }
    LifecycleResumeEffect(context, activity) {
        granted = isGranted()
        rationale = showsRationale()
        onPauseOrDispose {}
    }
    val state = when {
        granted -> PermissionState.GRANTED
        rationale -> PermissionState.DENIED
        requested -> PermissionState.PERMANENTLY_DENIED
        else -> PermissionState.NOT_REQUESTED
    }
    return CameraPermission(state) { launcher.launch(Manifest.permission.CAMERA) }
}

private fun appSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

@Preview
@Composable
private fun ScannerReadyPreview() {
    OnePieceTCGManagerTheme {
        ScannerScreen(
            uiState = ScannerUiState.Ready,
            cameraStatus = CameraStatus.READY,
            torch = TorchState(isAvailable = true),
            actions = ScannerActions(),
            viewfinder = { Box(it.background(Color.DarkGray)) },
        )
    }
}

@Preview
@Composable
private fun ScannerPermissionPreview() {
    OnePieceTCGManagerTheme {
        ScannerScreen(
            uiState = ScannerUiState.Ready,
            cameraStatus = CameraStatus.PERMISSION_NOT_REQUESTED,
            torch = TorchState(),
            actions = ScannerActions(),
        )
    }
}
