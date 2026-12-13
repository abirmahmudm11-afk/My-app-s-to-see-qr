package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager as AndroidClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ScanContext
import com.example.domain.EarningsEngine
import com.example.domain.SupportedBarcodeFormat
import com.example.ui.components.AnimatedButton
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.BarcodeFeedbackPlayer
import com.example.ui.components.CameraView
import com.example.ui.components.RewardedAdButton
import com.example.ui.components.RewardedAdLoadState
import com.example.ui.components.VerificationLabel
import com.example.ui.components.bounceClickable
import com.example.ui.theme.LedgerJadeDark
import com.example.ui.theme.ReticleAmber
import com.example.ui.theme.ReticleAmberText
import com.example.ui.theme.SignalIndigo
import com.example.ui.theme.SignalIndigoDark
import com.example.ui.theme.TabularDataStyle
import com.example.ui.theme.ViewfinderMuted
import com.example.ui.theme.ViewfinderSurface
import com.example.ui.theme.ViewfinderVoid
import com.example.ui.viewmodel.ScannerUiState
import com.example.ui.viewmodel.ScannerViewModel
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
  scannerViewModel: ScannerViewModel,
  scanContext: ScanContext?,
  reducedMotion: Boolean,
  earningsBalanceMicros: Long = 0L,
  adLoadState: RewardedAdLoadState = RewardedAdLoadState.Idle,
  autoRewardedAdOnScan: Boolean = false,
  autoOpenQrUrls: Boolean = false,
  scanBeepEnabled: Boolean = true,
  scannerPaused: Boolean = false,
  isSignedIn: Boolean = false,
  onToggleAutoRewardedAd: (Boolean) -> Unit = {},
  onToggleAutoOpenQrUrls: (Boolean) -> Unit = {},
  onToggleScanBeep: (Boolean) -> Unit = {},
  onToggleScannerPaused: (Boolean) -> Unit = {},
  onClearScanContext: () -> Unit,
  onOpenProductDetail: (String) -> Unit,
  onOpenHistory: () -> Unit,
  onOpenEarnings: () -> Unit = {},
  onOpenQrGenerator: () -> Unit = {},
  onOpenRewardsOrPromo: (String?) -> Unit,
  onWatchRewardedAdForScan: (triggerSource: String, scannedCode: String) -> Unit = { _, _ -> },
  onRetryRewardedAd: () -> Unit = {},
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val copyToClipboard: (String) -> Unit = remember(context) {
    { text ->
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? AndroidClipboardManager
      cm?.setPrimaryClip(ClipData.newPlainText("Scan2Money", text))
    }
  }
  val shareScannedContent: (String, String) -> Unit = remember(context, onShowMessage) {
    { subject, body ->
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
      }
      runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share Scanned Code"))
      }.onFailure {
        onShowMessage("No sharing app available on this device.")
      }
    }
  }
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptic = LocalHapticFeedback.current
  val uiState by scannerViewModel.uiState.collectAsStateWithLifecycle()
  val detectionPulseSeq by scannerViewModel.detectionPulseSeq.collectAsStateWithLifecycle()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var torchEnabled by remember { mutableStateOf(false) }
  var hasFlashUnit by remember { mutableStateOf(false) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var zoomRatio by remember { mutableFloatStateOf(1f) }
  var maxZoomRatio by remember { mutableFloatStateOf(2f) }
  var showManualDialog by remember { mutableStateOf(false) }
  var showIdleTip by remember { mutableStateOf(false) }
  var manualCode by remember(scanContext?.barcodeValue) { mutableStateOf(scanContext?.barcodeValue ?: "") }
  var manualError by remember { mutableStateOf<String?>(null) }
  var cameraUnavailableReason by remember(hasCameraPermission) { mutableStateOf<String?>(null) }

  val feedbackPlayer = remember(context) { BarcodeFeedbackPlayer(context.applicationContext) }
  var soundFeedbackEnabled by remember(scanBeepEnabled) { mutableStateOf(scanBeepEnabled) }
  val rippleProgress = remember { Animatable(0f) }
  val detectionLaserProgress = remember { Animatable(0f) }
  var detectionLocked by remember { mutableStateOf(false) }
  var isDecodingPhoto by remember { mutableStateOf(false) }

  val toggleFlashlight: () -> Unit = {
    if (!hasCameraPermission) {
      onShowMessage("Enable camera access to use the flashlight.")
    } else if (!hasFlashUnit) {
      onShowMessage("Flashlight hardware unavailable on this device.")
    } else {
      val next = !torchEnabled
      torchEnabled = next
      runCatching { boundCamera?.cameraControl?.enableTorch(next) }
    }
  }

  var isScannerPaused by remember(scannerPaused) { mutableStateOf(scannerPaused) }
  var isLifecycleResumed by remember {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }
  val isCameraFeedPaused = isScannerPaused ||
    !isLifecycleResumed ||
    uiState !is ScannerUiState.Idle ||
    showManualDialog ||
    isDecodingPhoto ||
    adLoadState is RewardedAdLoadState.Showing

  LaunchedEffect(isCameraFeedPaused) {
    scannerViewModel.setCameraPaused(isCameraFeedPaused)
  }

  val initialPulseSeq = remember { scannerViewModel.detectionPulseSeq.value }
  var lastFeedbackPulseSeq by remember { mutableLongStateOf(initialPulseSeq) }

  LaunchedEffect(detectionPulseSeq) {
    if (detectionPulseSeq > 0L && detectionPulseSeq != lastFeedbackPulseSeq) {
      lastFeedbackPulseSeq = detectionPulseSeq
      detectionLocked = true
      feedbackPlayer.playSuccessFeedback(
        soundEnabled = soundFeedbackEnabled,
        hapticsEnabled = true,
      )
      runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
      if (!reducedMotion) {
        rippleProgress.snapTo(0.01f)
        detectionLaserProgress.snapTo(0.01f)
        val laserJob = launch {
          detectionLaserProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
          )
        }
        rippleProgress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        )
        laserJob.join()
        rippleProgress.snapTo(0f)
        detectionLaserProgress.snapTo(0f)
      } else {
        delay(200L)
      }
      detectionLocked = false
    }
  }

  // Automatically open detected web URLs in the system browser when enabled in Settings
  var lastAutoOpenedPulseSeq by remember { mutableLongStateOf(initialPulseSeq) }
  LaunchedEffect(detectionPulseSeq, uiState, autoOpenQrUrls) {
    val current = uiState
    if (
      autoOpenQrUrls &&
      current is ScannerUiState.QrUrlDetected &&
      detectionPulseSeq > 0L &&
      detectionPulseSeq != lastAutoOpenedPulseSeq
    ) {
      val parsed = runCatching { Uri.parse(current.url) }.getOrNull()
      val scheme = parsed?.scheme?.lowercase()
      if (parsed != null && (scheme == "http" || scheme == "https")) {
        lastAutoOpenedPulseSeq = detectionPulseSeq
        runCatching {
          context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
        }.onFailure {
          onShowMessage("No browser available to open URL.")
        }
      }
    }
  }

  // Opt-in automatic rewarded ad display after a successful barcode or QR scan
  var lastAutoRewardedPulseSeq by remember { mutableLongStateOf(initialPulseSeq) }
  LaunchedEffect(detectionPulseSeq, uiState, autoRewardedAdOnScan, isSignedIn, adLoadState) {
    if (
      autoRewardedAdOnScan &&
      isSignedIn &&
      adLoadState is RewardedAdLoadState.Ready &&
      detectionPulseSeq > 0L &&
      detectionPulseSeq != lastAutoRewardedPulseSeq
    ) {
      val adPayload: Pair<String, String>? = when (val current = uiState) {
        is ScannerUiState.Matched -> "BARCODE_SCAN" to current.barcode
        is ScannerUiState.NotFound -> "BARCODE_SCAN" to current.barcode
        is ScannerUiState.QrUrlDetected -> "QR_SCAN" to current.url
        is ScannerUiState.QrPromoDetected -> "QR_SCAN" to current.promoCode
        is ScannerUiState.QrWifiDetected -> "QR_SCAN" to current.ssid
        is ScannerUiState.QrWalletDetected -> "QR_SCAN" to current.address
        ScannerUiState.Idle, is ScannerUiState.LookingUp, is ScannerUiState.Error -> null
      }
      if (adPayload != null) {
        lastAutoRewardedPulseSeq = detectionPulseSeq
        delay(if (reducedMotion) 250L else 850L)
        onWatchRewardedAdForScan(adPayload.first, adPayload.second)
      }
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  val barcodeOptions = remember {
    BarcodeScannerOptions.Builder()
      .setBarcodeFormats(
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E,
        Barcode.FORMAT_CODE_128,
        Barcode.FORMAT_CODE_39,
        Barcode.FORMAT_CODE_93,
        Barcode.FORMAT_QR_CODE,
        Barcode.FORMAT_DATA_MATRIX,
        Barcode.FORMAT_PDF417,
        Barcode.FORMAT_AZTEC,
        Barcode.FORMAT_ITF,
        Barcode.FORMAT_CODABAR,
      )
      .build()
  }
  val mlKitScanner = remember {
    runCatching { BarcodeScanning.getClient(barcodeOptions) }.getOrNull()
  }
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

  // Google Play Policy compliant zero-permission Photo Picker
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      val activeScanner = mlKitScanner
      if (activeScanner == null) {
        onShowMessage("Barcode decoder unavailable in this environment.")
        return@rememberLauncherForActivityResult
      }
      isDecodingPhoto = true
      runCatching {
        val image = InputImage.fromFilePath(context, uri)
        activeScanner.process(image)
          .addOnSuccessListener { barcodes ->
            isDecodingPhoto = false
            val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
            if (first != null) {
              scannerViewModel.processScannedBarcode(
                rawValue = first.rawValue.orEmpty(),
                format = SupportedBarcodeFormat.fromMlKitFormat(first.format),
                fromCamera = false,
              )
            } else {
              onShowMessage("No readable barcode found in the selected photo.")
            }
          }
          .addOnFailureListener {
            isDecodingPhoto = false
            onShowMessage("Could not decode barcode from image.")
          }
      }.onFailure {
        isDecodingPhoto = false
        onShowMessage("Unable to open image file.")
      }
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          isLifecycleResumed = true
          hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
          ) == PackageManager.PERMISSION_GRANTED
        }
        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
          isLifecycleResumed = false
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      isLifecycleResumed = false
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      feedbackPlayer.release()
      runCatching { mlKitScanner?.close() }
      runCatching { analysisExecutor.shutdown() }
    }
  }

  LaunchedEffect(uiState, hasCameraPermission, isScannerPaused) {
    showIdleTip = false
    if (hasCameraPermission && !isScannerPaused && uiState is ScannerUiState.Idle) {
      delay(12_000L)
      showIdleTip = true
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(ViewfinderVoid),
  ) {
  val useTwoPane = maxWidth >= 600.dp && (maxHeight < 580.dp || maxWidth >= 820.dp)
  val isCompactWidth = maxWidth < 360.dp
  val availableHeight = maxHeight

  val headerSection: @Composable () -> Unit = {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (useTwoPane) 14.dp else 16.dp,
          vertical = if (useTwoPane) 8.dp else 10.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = if (isCompactWidth) "Scanner" else "QR & Barcode Scanner",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = if (isCompactWidth) "+10% ad share" else "Scan to unlock +10% ad share",
              style = MaterialTheme.typography.bodySmall,
              color = ViewfinderMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .bounceClickable(onClick = onOpenEarnings)
                .testTag("scanner_earnings_chip"),
              color = SignalIndigoDark.copy(alpha = 0.16f),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, SignalIndigoDark.copy(alpha = 0.4f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Rounded.Paid, contentDescription = null, tint = SignalIndigoDark, modifier = Modifier.size(12.dp))
                Text(
                  text = EarningsEngine.formatUsdFromMicros(earningsBalanceMicros),
                  style = TabularDataStyle.copy(fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.labelSmall.fontSize),
                  color = SignalIndigoDark,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          AnimatedIconButton(
            onClick = {
              val next = !soundFeedbackEnabled
              soundFeedbackEnabled = next
              onToggleScanBeep(next)
              onShowMessage(if (next) "Scan beep notification enabled." else "Scan beep muted (haptics active).")
            },
            modifier = Modifier.testTag("scanner_sound_toggle_button"),
          ) {
            Icon(
              imageVector = if (soundFeedbackEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = if (soundFeedbackEnabled) "Mute scan chime" else "Enable scan chime",
              tint = if (soundFeedbackEnabled) Color.White else ViewfinderMuted,
            )
          }
          AnimatedIconButton(
            onClick = toggleFlashlight,
            modifier = Modifier.testTag("scanner_torch_button"),
          ) {
            Icon(
              imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
              contentDescription = "Toggle Flashlight",
              tint = if (torchEnabled) ReticleAmber else Color.White,
            )
          }
          AnimatedIconButton(
            onClick = onOpenHistory,
            modifier = Modifier.testTag("scanner_history_button"),
          ) {
            Icon(Icons.Rounded.History, contentDescription = "Scan History", tint = Color.White)
          }
        }
      }

      if (scanContext != null) {
        Surface(
          color = ViewfinderSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Re-scanning ${scanContext.barcodeFormat.ifBlank { "GTIN" }}",
                style = MaterialTheme.typography.labelSmall,
                color = ReticleAmber,
              )
              Text(
                text = listOfNotNull(
                  scanContext.productName.takeIf { it.isNotBlank() },
                  scanContext.brand.takeIf { it.isNotBlank() },
                  scanContext.barcodeValue,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            AnimatedIconButton(onClick = onClearScanContext) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear re-scan context", tint = Color.White, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }

  val viewfinderSection: @Composable (Modifier) -> Unit = { boxModifier ->
    // Optical Viewfinder Viewport
    Box(
      modifier = boxModifier
        .clip(RoundedCornerShape(16.dp))
        .background(Color.Black),
      contentAlignment = Alignment.Center,
    ) {
      if (hasCameraPermission && cameraUnavailableReason == null) {
        CameraView(
          lifecycleOwner = lifecycleOwner,
          scanner = mlKitScanner,
          analysisExecutor = analysisExecutor,
          paused = isCameraFeedPaused,
          onCameraBound = { cam ->
            cameraUnavailableReason = null
            boundCamera = cam
            hasFlashUnit = cam.cameraInfo.hasFlashUnit()
            torchEnabled = cam.cameraInfo.torchState.value == androidx.camera.core.TorchState.ON
            val zoomState = cam.cameraInfo.zoomState.value
            if (zoomState != null) {
              maxZoomRatio = zoomState.maxZoomRatio.coerceAtLeast(1f)
              zoomRatio = zoomState.zoomRatio
            }
          },
          onZoomRatioChanged = { zoomRatio = it },
          onCameraUnavailable = { reason ->
            cameraUnavailableReason = reason
          },
          onEmptyFrame = {
            scannerViewModel.onEmptyCameraFrame()
          },
          onBarcodeDetected = { raw, format ->
            if (!isCameraFeedPaused) {
              scannerViewModel.processScannedBarcode(raw, format, fromCamera = true)
            }
          },
        )
      } else if (hasCameraPermission && cameraUnavailableReason != null) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("camera_unavailable_state"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = ReticleAmber,
            modifier = Modifier.size(38.dp),
          )
          Text(
            text = "Camera Hardware Unavailable",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = cameraUnavailableReason.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = ViewfinderMuted,
            textAlign = TextAlign.Center,
          )
          AnimatedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = SignalIndigo,
              contentColor = Color.White,
            ),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Scan from Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      } else {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(40.dp),
          )
          Text(
            text = "Camera Access Required",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Enable camera permission for live scanning, or pick a photo or enter a barcode below.",
            style = MaterialTheme.typography.bodySmall,
            color = ViewfinderMuted,
            textAlign = TextAlign.Center,
          )
          AnimatedButton(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            colors = ButtonDefaults.buttonColors(
              containerColor = SignalIndigo,
              contentColor = Color.White,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("enable_camera_button"),
          ) {
            Text("Enable Camera")
          }
        }
      }

      val isProcessingScan = isDecodingPhoto || uiState is ScannerUiState.LookingUp
      val isLiveScanning = hasCameraPermission && cameraUnavailableReason == null && !isScannerPaused && isLifecycleResumed && uiState is ScannerUiState.Idle && !isDecodingPhoto

      if ((hasCameraPermission && cameraUnavailableReason == null) || uiState !is ScannerUiState.Idle || isDecodingPhoto) {
        ScanningReticleOverlay(
          isLiveScanning = isLiveScanning,
          isProcessingScan = isProcessingScan,
          detectionLaserProgress = detectionLaserProgress.value,
          detectionRippleProgress = rippleProgress.value,
          isDetectionLocked = detectionLocked || uiState is ScannerUiState.Matched || uiState is ScannerUiState.NotFound,
          reducedMotion = reducedMotion,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Live viewfinder scanning / pause toggle pill (Top-Start)
      androidx.compose.animation.AnimatedVisibility(
        visible = hasCameraPermission && cameraUnavailableReason == null && uiState is ScannerUiState.Idle && !detectionLocked && !isDecodingPhoto,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(120)),
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(12.dp),
      ) {
        val livePulseAlpha = if (isLiveScanning && !reducedMotion) {
          val pulseTransition = rememberInfiniteTransition(label = "liveScanDot")
          val dotAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
              animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse,
            ),
            label = "dotAlpha",
          )
          dotAlpha
        } else {
          1f
        }
        Surface(
          color = ViewfinderSurface.copy(alpha = 0.9f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(
            1.dp,
            if (isScannerPaused) ReticleAmber.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.18f),
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .bounceClickable {
              val nextPaused = !isScannerPaused
              isScannerPaused = nextPaused
              onToggleScannerPaused(nextPaused)
              if (nextPaused) {
                scannerViewModel.resetScanner()
              }
            }
            .testTag("scanner_live_status_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                  if (isScannerPaused) ViewfinderMuted else ReticleAmber.copy(alpha = livePulseAlpha),
                ),
            )
            Text(
              text = if (isScannerPaused) "Paused · Tap to Resume" else "Scanning · Tap to Stop",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
            Icon(
              imageVector = if (isScannerPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
              contentDescription = if (isScannerPaused) "Resume scanning" else "Pause scanning",
              tint = if (isScannerPaused) ReticleAmber else Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      // Viewfinder FloatingActionButton for toggling the device flashlight
      val fabContainerColor by animateColorAsState(
        targetValue = if (torchEnabled) ReticleAmber else ViewfinderSurface.copy(alpha = 0.92f),
        animationSpec = tween(if (reducedMotion) 0 else 180),
        label = "flashFabBg",
      )
      FloatingActionButton(
        onClick = toggleFlashlight,
        shape = CircleShape,
        containerColor = fabContainerColor,
        contentColor = if (torchEnabled) ReticleAmberText else Color.White,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(14.dp)
          .testTag("scanner_flashlight_fab"),
      ) {
        Icon(
          imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
          contentDescription = if (torchEnabled) "Turn flashlight off" else "Turn flashlight on",
        )
      }

      if (hasCameraPermission && cameraUnavailableReason == null) {

        // Floating 1x / 2x Zoom Toggle Pill
        if (maxZoomRatio > 1.2f) {
          val isZoomed = zoomRatio >= 1.6f
          val targetZoom = if (isZoomed) 1f else minOf(2f, maxZoomRatio)
          Surface(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(12.dp)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(999.dp))
              .bounceClickable {
                boundCamera?.let { cam ->
                  runCatching { cam.cameraControl.setZoomRatio(targetZoom) }
                  zoomRatio = targetZoom
                }
              }
              .testTag("camera_preview_zoom_button"),
            color = ViewfinderSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ZoomIn,
                contentDescription = "Toggle camera zoom",
                tint = if (isZoomed) ReticleAmber else Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = String.format(java.util.Locale.US, "%.1fx", zoomRatio),
                style = TabularDataStyle.copy(fontWeight = FontWeight.Bold),
                color = if (isZoomed) ReticleAmber else Color.White,
              )
            }
          }
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = isProcessingScan || detectionLocked || uiState is ScannerUiState.Matched || uiState is ScannerUiState.NotFound,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(120)),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 14.dp),
      ) {
        val badgeBorderColor by animateColorAsState(
          targetValue = if (isProcessingScan && !detectionLocked) SignalIndigoDark else LedgerJadeDark,
          animationSpec = tween(if (reducedMotion) 0 else 180),
          label = "scanBadgeBorder",
        )
        Surface(
          color = ViewfinderVoid.copy(alpha = 0.92f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, badgeBorderColor),
          modifier = Modifier.testTag("scanner_detection_laser_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            if (isProcessingScan && uiState !is ScannerUiState.Matched && uiState !is ScannerUiState.NotFound) {
              CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = SignalIndigoDark,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Barcode detected",
                tint = LedgerJadeDark,
                modifier = Modifier.size(16.dp),
              )
            }
            val lockLabel = when {
              isDecodingPhoto -> "Scanning photo…"
              uiState is ScannerUiState.Matched -> "Locked · ${(uiState as ScannerUiState.Matched).barcode}"
              uiState is ScannerUiState.LookingUp -> "Reading · ${(uiState as ScannerUiState.LookingUp).barcode}"
              uiState is ScannerUiState.NotFound -> "Locked · ${(uiState as ScannerUiState.NotFound).barcode}"
              else -> "Barcode Detected"
            }
            Text(
              text = lockLabel,
              style = TabularDataStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = showIdleTip && uiState is ScannerUiState.Idle,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(14.dp),
      ) {
        Surface(
          color = ViewfinderVoid.copy(alpha = 0.9f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        ) {
          Text(
            text = "Align any barcode or QR code in frame, pick a photo, or enter a GTIN.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }

      if (uiState is ScannerUiState.LookingUp) {
        BackHandler {
          scannerViewModel.resetScanner()
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = uiState is ScannerUiState.LookingUp,
        enter = fadeIn(tween(if (reducedMotion) 0 else 180)) +
          slideInVertically(tween(if (reducedMotion) 0 else 180, easing = FastOutSlowInEasing)) { it / 4 },
        exit = fadeOut(tween(if (reducedMotion) 0 else 120)),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(bottom = 20.dp),
      ) {
        val lookupState = uiState as? ScannerUiState.LookingUp
        if (lookupState != null) {
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              color = ViewfinderVoid.copy(alpha = 0.94f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, SignalIndigoDark.copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ReticleAmber, strokeWidth = 2.dp)
                Column(modifier = Modifier.weight(1f, fill = false)) {
                  Text(
                    text = "Looking up ${lookupState.barcode}",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = lookupState.format.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ViewfinderMuted,
                  )
                }
                AnimatedIconButton(
                  onClick = { scannerViewModel.resetScanner() },
                  modifier = Modifier.testTag("scanner_cancel_lookup_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Stop lookup",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  val controlsSection: @Composable () -> Unit = {
    // Bottom / Side Action Controls
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (useTwoPane) 14.dp else 16.dp,
          vertical = if (useTwoPane) 8.dp else 10.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val (adLabel, adDotColor) = when (adLoadState) {
          is RewardedAdLoadState.Ready -> "Rewarded Ad Ready (+10%)" to LedgerJadeDark
          is RewardedAdLoadState.Loading -> "Preloading Rewarded Ad…" to ReticleAmber
          is RewardedAdLoadState.Showing -> "Playing Rewarded Ad…" to SignalIndigoDark
          is RewardedAdLoadState.Unavailable -> "Ad Standby (Tap to Retry)" to ViewfinderMuted
          is RewardedAdLoadState.Idle -> "Initializing Ad SDK…" to ViewfinderMuted
        }
        Surface(
          color = ViewfinderSurface,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
          modifier = Modifier
            .weight(1f, fill = false)
            .clip(RoundedCornerShape(999.dp))
            .clickable {
              onRetryRewardedAd()
              if (adLoadState is RewardedAdLoadState.Unavailable) {
                onShowMessage(adLoadState.message)
              }
            }
            .semantics(mergeDescendants = true) {}
            .testTag("scanner_ad_status_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(adDotColor),
            )
            Text(
              text = adLabel,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(Modifier.width(8.dp))

        Surface(
          color = if (autoRewardedAdOnScan) SignalIndigo.copy(alpha = 0.25f) else ViewfinderSurface,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(
            1.dp,
            if (autoRewardedAdOnScan) SignalIndigoDark else Color.White.copy(alpha = 0.2f),
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .bounceClickable { onToggleAutoRewardedAd(!autoRewardedAdOnScan) }
            .testTag("scanner_auto_ad_toggle"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayCircle,
              contentDescription = "Toggle automatic rewarded ad after scan",
              tint = if (autoRewardedAdOnScan) ReticleAmber else ViewfinderMuted,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (autoRewardedAdOnScan) "Auto-Ad On" else "Auto-Ad Off",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (autoRewardedAdOnScan) Color.White else ViewfinderMuted,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AnimatedOutlinedButton(
          onClick = {
            manualError = null
            showManualDialog = true
          },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("scanner_manual_entry_button"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(5.dp))
          Text(
            text = if (isCompactWidth) "GTIN" else "Manual GTIN",
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        AnimatedOutlinedButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("scanner_photo_button"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(5.dp))
          Text("Photo", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AnimatedOutlinedButton(
          onClick = onOpenQrGenerator,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("scanner_qr_generator_button"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(5.dp))
          Text(
            text = if (isCompactWidth) "QR" else "Create QR",
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }

  if (useTwoPane) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(8.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      viewfinderSection(
        Modifier
          .weight(1.15f)
          .fillMaxHeight(),
      )
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        headerSection()
        controlsSection()
      }
    }
  } else if (availableHeight < 580.dp) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState()),
    ) {
      headerSection()
      viewfinderSection(
        Modifier
          .height(240.dp)
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
      )
      controlsSection()
    }
  } else {
    Column(modifier = Modifier.fillMaxSize()) {
      headerSection()
      viewfinderSection(
        Modifier
          .weight(1f)
          .heightIn(min = 200.dp)
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
      )
      controlsSection()
    }
  }

  if (showManualDialog) {
    BackHandler {
      manualError = null
      showManualDialog = false
    }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding()
        .imePadding(),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.62f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            manualError = null
            showManualDialog = false
          },
      )
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
          .widthIn(max = 420.dp)
          .verticalScroll(rememberScrollState())
          .pointerInput(Unit) { detectTapGestures {} },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 6.dp,
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Enter Barcode / GTIN",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Supports EAN-13, EAN-8, UPC-A, UPC-E (with Modulo-10 check), Code 128, or QR.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = manualCode,
            onValueChange = {
              manualCode = it
              manualError = null
            },
            label = { Text("Barcode value") },
            singleLine = true,
            isError = manualError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("manual_barcode_input"),
          )
          manualError?.let { err ->
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("manual_barcode_error"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AnimatedTextButton(
              onClick = {
                manualError = null
                showManualDialog = false
              },
            ) {
              Text("Cancel")
            }
            Spacer(Modifier.width(8.dp))
            AnimatedButton(
              onClick = {
                val trimmed = manualCode.trim()
                if (trimmed.isEmpty()) {
                  manualError = "Enter a barcode or QR value first."
                  return@AnimatedButton
                }
                manualError = null
                showManualDialog = false
                scannerViewModel.processScannedBarcode(
                  rawValue = trimmed,
                  format = SupportedBarcodeFormat.MANUAL,
                  fromCamera = false,
                )
              },
              modifier = Modifier.testTag("manual_barcode_submit_button"),
            ) {
              Text("Look Up")
            }
          }
        }
      }
    }
  }
  // Material 3 Bottom Sheet displaying ML Kit & CameraX QR / Barcode Scan Results
  val terminalScanResult = when (uiState) {
    is ScannerUiState.Matched,
    is ScannerUiState.NotFound,
    is ScannerUiState.QrUrlDetected,
    is ScannerUiState.QrPromoDetected,
    is ScannerUiState.QrWifiDetected,
    is ScannerUiState.QrWalletDetected,
    is ScannerUiState.Error,
    -> uiState
    ScannerUiState.Idle,
    is ScannerUiState.LookingUp,
    -> null
  }

  if (terminalScanResult != null) {
    BackHandler {
      scannerViewModel.resetScanner()
    }
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.54f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            scannerViewModel.resetScanner()
          },
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp)
          .heightIn(max = availableHeight * 0.88f)
          .navigationBarsPadding()
          .imePadding()
          .background(
            MaterialTheme.colorScheme.surface,
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          )
          .border(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          )
          .pointerInput(Unit) { detectTapGestures {} },
      ) {
        androidx.compose.runtime.CompositionLocalProvider(
          androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 24.dp)
            .testTag("scanner_result_bottom_sheet"),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            BottomSheetDefaults.DragHandle()
          }
          val state = terminalScanResult
          when (state) {
          is ScannerUiState.Matched -> {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("scanner_matched_card"),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  VerificationLabel(statusRaw = state.product.verificationStatus)
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = if (state.fromOfflineCache) "Offline Cache" else state.format.label,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                AnimatedIconButton(
                  onClick = { scannerViewModel.resetScanner() },
                  modifier = Modifier.testTag("scanner_sheet_close_button"),
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = "Close scan result")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                      1.dp,
                      MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                      RoundedCornerShape(12.dp),
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (state.product.imageUrl.isNotBlank()) {
                    AsyncImage(
                      model = state.product.imageUrl,
                      contentDescription = state.product.name,
                      modifier = Modifier.fillMaxSize(),
                      contentScale = ContentScale.Crop,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.Inventory2,
                      contentDescription = state.product.name,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(30.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(state.product.name, style = MaterialTheme.typography.titleLarge)
                  Text(
                    text = listOfNotNull(
                      state.product.brand.takeIf { it.isNotBlank() },
                      state.barcode,
                    ).joinToString(" · "),
                    style = TabularDataStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                AnimatedIconButton(
                  onClick = {
                    copyToClipboard(state.barcode)
                    onShowMessage("Barcode copied: ${state.barcode}")
                  },
                  modifier = Modifier.testTag("scanner_copy_code_button"),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy barcode")
                }
              }

              if (
                state.apiMetadata.quantity.isNotBlank() ||
                state.apiMetadata.nutriscoreGrade.isNotBlank() ||
                state.apiMetadata.ecoscoreGrade.isNotBlank() ||
                state.product.category.isNotBlank()
              ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scanner_off_metadata_row"),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (state.apiMetadata.nutriscoreGrade.isNotBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = "Nutri ${state.apiMetadata.nutriscoreGrade.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  }
                  if (state.apiMetadata.ecoscoreGrade.isNotBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.tertiaryContainer,
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = "Eco ${state.apiMetadata.ecoscoreGrade.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  }
                  if (state.apiMetadata.quantity.isNotBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceVariant,
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = state.apiMetadata.quantity,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  } else if (state.product.category.isNotBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceVariant,
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = state.product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
              }

              if (state.apiMetadata.stores.isNotEmpty() || state.apiMetadata.packaging.isNotBlank() || state.product.description.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (state.apiMetadata.stores.isNotEmpty()) {
                      Text(
                        text = "Stores: ${state.apiMetadata.stores.take(3).joinToString(", ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (state.apiMetadata.packaging.isNotBlank()) {
                      Text(
                        text = "Packaging: ${state.apiMetadata.packaging}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (state.product.description.isNotBlank()) {
                      Text(
                        text = state.product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AnimatedOutlinedButton(
                  onClick = {
                    copyToClipboard(state.barcode)
                    onShowMessage("Copied ${state.barcode} to clipboard.")
                  },
                  modifier = Modifier
                    .weight(1.35f)
                    .testTag("scanner_copy_to_clipboard_button"),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Copy to Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AnimatedOutlinedButton(
                  onClick = {
                    val shareSummary = buildString {
                      append(state.product.name)
                      state.product.brand.takeIf { it.isNotBlank() }?.let { append(" ($it)") }
                      append("\nBarcode (${state.format.label}): ${state.barcode}")
                      append("\nhttps://world.openfoodfacts.org/product/${state.barcode}")
                    }
                    shareScannedContent(state.product.name, shareSummary)
                  },
                  modifier = Modifier
                    .weight(0.85f)
                    .testTag("scanner_share_result_button"),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }

              ScanRewardAdUnlockButton(
                adLoadState = adLoadState,
                onClick = { onWatchRewardedAdForScan("BARCODE_SCAN", state.barcode) },
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedOutlinedButton(
                  onClick = {
                    isScannerPaused = false
                    onToggleScannerPaused(false)
                    scannerViewModel.resetScanner(allowSameCode = true)
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Scan Next", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AnimatedButton(
                  onClick = {
                    val code = state.barcode
                    scannerViewModel.resetScanner()
                    onOpenProductDetail(code)
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                  Text("Inspect Item", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }

          is ScannerUiState.NotFound -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Not Found in Catalog", style = MaterialTheme.typography.titleLarge)
              }
              AnimatedIconButton(
                onClick = { scannerViewModel.resetScanner() },
                modifier = Modifier.testTag("scanner_sheet_close_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close scan result")
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(state.format.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                  Text(state.barcode, style = TabularDataStyle)
                }
                AnimatedIconButton(
                  onClick = {
                    copyToClipboard(state.barcode)
                    onShowMessage("Value copied: ${state.barcode}")
                  },
                  modifier = Modifier.testTag("scanner_copy_code_button"),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy scanned code")
                }
              }
            }
            Text(
              text = "Saved to Scan History. Claim your scan reward via a short ad or submit product details.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedOutlinedButton(
                onClick = {
                  copyToClipboard(state.barcode)
                  onShowMessage("Copied ${state.barcode} to clipboard.")
                },
                modifier = Modifier
                  .weight(1.35f)
                  .height(48.dp)
                  .testTag("scanner_copy_to_clipboard_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy to Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedOutlinedButton(
                onClick = {
                  shareScannedContent("Scanned ${state.format.label}", state.barcode)
                },
                modifier = Modifier
                  .weight(0.85f)
                  .height(48.dp)
                  .testTag("scanner_share_result_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            ScanRewardAdUnlockButton(
              adLoadState = adLoadState,
              onClick = { onWatchRewardedAdForScan("BARCODE_SCAN", state.barcode) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              AnimatedOutlinedButton(
                onClick = {
                  isScannerPaused = false
                  onToggleScannerPaused(false)
                  scannerViewModel.resetScanner(allowSameCode = true)
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Text("Scan Again", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedButton(
                onClick = {
                  val code = state.barcode
                  scannerViewModel.resetScanner()
                  onOpenProductDetail(code)
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Product", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          is ScannerUiState.QrUrlDetected -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("QR Product Link", style = MaterialTheme.typography.titleLarge)
              }
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                  Text(
                    state.format.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
                AnimatedIconButton(
                  onClick = { scannerViewModel.resetScanner() },
                  modifier = Modifier.testTag("scanner_sheet_close_button"),
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = "Close scan result")
                }
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = state.url,
                  style = TabularDataStyle,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                AnimatedIconButton(
                  onClick = {
                    copyToClipboard(state.url)
                    onShowMessage("URL copied to clipboard.")
                  },
                  modifier = Modifier.testTag("scanner_copy_code_button"),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy QR link")
                }
              }
            }
            if (!state.embeddedBarcode.isNullOrBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("scanner_qr_linked_product_card"),
              ) {
                if (state.isFetchingLinkedProduct) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                      text = "Fetching Open Food Facts details for GTIN ${state.embeddedBarcode}…",
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                } else if (state.linkedProduct != null) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        val code = state.linkedProduct.barcode
                        scannerViewModel.resetScanner()
                        onOpenProductDetail(code)
                      }
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    if (state.linkedProduct.imageUrl.isNotBlank()) {
                      AsyncImage(
                        model = state.linkedProduct.imageUrl,
                        contentDescription = state.linkedProduct.name,
                        modifier = Modifier
                          .size(48.dp)
                          .clip(RoundedCornerShape(8.dp))
                          .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop,
                      )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text(
                        text = state.linkedProduct.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = listOfNotNull(
                          state.linkedProduct.brand.takeIf { it.isNotBlank() },
                          state.linkedMetadata.quantity.takeIf { it.isNotBlank() },
                          state.linkedMetadata.nutriscoreGrade.takeIf { it.isNotBlank() }?.let { "Nutri $it" },
                        ).joinToString(" · ").ifBlank { "Open Food Facts · ${state.linkedProduct.barcode}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                } else {
                  Text(
                    text = "Embedded GTIN detected: ${state.embeddedBarcode} (Tap Inspect GTIN to view or add)",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedOutlinedButton(
                onClick = {
                  copyToClipboard(state.url)
                  onShowMessage("Copied URL to clipboard.")
                },
                modifier = Modifier
                  .weight(1.35f)
                  .height(48.dp)
                  .testTag("scanner_copy_to_clipboard_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy to Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedOutlinedButton(
                onClick = {
                  val text = buildString {
                    state.linkedProduct?.let { append("${it.name}\n") }
                    append(state.url)
                  }
                  shareScannedContent("Scanned QR Link", text)
                },
                modifier = Modifier
                  .weight(0.85f)
                  .height(48.dp)
                  .testTag("scanner_share_result_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleAutoOpenQrUrls(!autoOpenQrUrls) }
                .testTag("scanner_auto_open_url_toggle"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Auto-Open Web Links in Browser",
                    style = MaterialTheme.typography.labelLarge,
                  )
                  Text(
                    text = if (autoOpenQrUrls) "Enabled · Opens QR URLs automatically" else "Tap to automatically launch scanned URLs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = if (autoOpenQrUrls) "ON" else "OFF",
                  style = TabularDataStyle.copy(fontWeight = FontWeight.Bold),
                  color = if (autoOpenQrUrls) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            ScanRewardAdUnlockButton(
              adLoadState = adLoadState,
              onClick = { onWatchRewardedAdForScan("QR_SCAN", state.url) },
            )
            if (!state.embeddedBarcode.isNullOrBlank()) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  AnimatedButton(
                    onClick = { scannerViewModel.lookupEmbeddedBarcode(state.embeddedBarcode) },
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                  ) {
                    Text("Inspect GTIN", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  AnimatedButton(
                    onClick = {
                      val target = state.url
                      scannerViewModel.resetScanner()
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                      }.onFailure {
                        onShowMessage("No browser available to open URL.")
                      }
                    },
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                  ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
                AnimatedOutlinedButton(
                  onClick = { scannerViewModel.resetScanner() },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text("Dismiss", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            } else {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedOutlinedButton(
                  onClick = { scannerViewModel.resetScanner() },
                  modifier = Modifier
                    .weight(0.85f)
                    .height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                  Text("Dismiss", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AnimatedButton(
                  onClick = {
                    val target = state.url
                    scannerViewModel.resetScanner()
                    runCatching {
                      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                    }.onFailure {
                      onShowMessage("No browser available to open URL.")
                    }
                  },
                  modifier = Modifier
                    .weight(1.15f)
                    .height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                  Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Open Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }

          is ScannerUiState.QrPromoDetected -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Promo Code Detected", style = MaterialTheme.typography.titleLarge)
              }
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                  Text(
                    state.format.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
                AnimatedIconButton(
                  onClick = { scannerViewModel.resetScanner() },
                  modifier = Modifier.testTag("scanner_sheet_close_button"),
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = "Close scan result")
                }
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Code: ${state.promoCode}",
                  style = TabularDataStyle.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
                AnimatedIconButton(
                  onClick = {
                    copyToClipboard(state.promoCode)
                    onShowMessage("Promo code copied: ${state.promoCode}")
                  },
                  modifier = Modifier.testTag("scanner_copy_code_button"),
                ) {
                  Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Copy promo code",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedOutlinedButton(
                onClick = {
                  copyToClipboard(state.promoCode)
                  onShowMessage("Copied promo code ${state.promoCode} to clipboard.")
                },
                modifier = Modifier
                  .weight(1.35f)
                  .height(48.dp)
                  .testTag("scanner_copy_to_clipboard_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy to Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedOutlinedButton(
                onClick = {
                  shareScannedContent("Promo Code ${state.promoCode}", state.rawValue)
                },
                modifier = Modifier
                  .weight(0.85f)
                  .height(48.dp)
                  .testTag("scanner_share_result_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            ScanRewardAdUnlockButton(
              adLoadState = adLoadState,
              onClick = { onWatchRewardedAdForScan("QR_SCAN", state.promoCode) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              AnimatedOutlinedButton(
                onClick = { scannerViewModel.resetScanner() },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Text("Dismiss", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedButton(
                onClick = {
                  val hint = state.campaignHint ?: state.promoCode
                  scannerViewModel.resetScanner()
                  onShowMessage("Promo '$hint' applied to receipt claim.")
                  onOpenRewardsOrPromo(state.campaignHint)
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Text("Claim Promo", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          is ScannerUiState.QrWifiDetected -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Wi-Fi QR Network", style = MaterialTheme.typography.titleLarge)
              }
              AnimatedIconButton(
                onClick = { scannerViewModel.resetScanner() },
                modifier = Modifier.testTag("scanner_sheet_close_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close scan result")
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text("SSID: ${state.ssid}", style = MaterialTheme.typography.titleMedium)
                Text("Security: ${state.security}${if (state.hidden) " (Hidden)" else ""}", style = MaterialTheme.typography.bodySmall)
                if (state.password.isNotBlank()) {
                  Text("Password: ${state.password}", style = TabularDataStyle)
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedOutlinedButton(
                onClick = {
                  val toCopy = state.password.ifBlank { state.ssid }
                  copyToClipboard(toCopy)
                  onShowMessage(if (state.password.isNotBlank()) "Wi-Fi password copied to clipboard." else "Wi-Fi SSID copied to clipboard.")
                },
                modifier = Modifier
                  .weight(1.35f)
                  .height(48.dp)
                  .testTag("scanner_copy_to_clipboard_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy to Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedOutlinedButton(
                onClick = {
                  val wifiText = buildString {
                    append("Wi-Fi SSID: ${state.ssid}\nSecurity: ${state.security}")
                    if (state.password.isNotBlank()) append("\nPassword: ${state.password}")
                  }
                  shareScannedContent("Wi-Fi Network ${state.ssid}", wifiText)
                },
                modifier = Modifier
                  .weight(0.85f)
                  .height(48.dp)
                  .testTag("scanner_share_result_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            ScanRewardAdUnlockButton(
              adLoadState = adLoadState,
              onClick = { onWatchRewardedAdForScan("QR_SCAN", state.ssid) },
            )
            AnimatedButton(
              onClick = { scannerViewModel.resetScanner() },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("Dismiss")
            }
          }

          is ScannerUiState.QrWalletDetected -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("BEP-20 Address Detected", style = MaterialTheme.typography.titleLarge)
              }
              AnimatedIconButton(
                onClick = { scannerViewModel.resetScanner() },
                modifier = Modifier.testTag("scanner_sheet_close_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close scan result")
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(state.network, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(state.address, style = TabularDataStyle)
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedOutlinedButton(
                onClick = {
                  copyToClipboard(state.address)
                  onShowMessage("BEP-20 address copied to clipboard.")
                },
                modifier = Modifier
                  .weight(1.35f)
                  .height(48.dp)
                  .testTag("scanner_copy_to_clipboard_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy to Clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedOutlinedButton(
                onClick = {
                  shareScannedContent("${state.network} Address", state.address)
                },
                modifier = Modifier
                  .weight(0.85f)
                  .height(48.dp)
                  .testTag("scanner_share_result_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            ScanRewardAdUnlockButton(
              adLoadState = adLoadState,
              onClick = { onWatchRewardedAdForScan("QR_SCAN", state.address) },
            )
            AnimatedButton(
              onClick = {
                copyToClipboard(state.address)
                scannerViewModel.resetScanner()
                onOpenEarnings()
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("Open Cashout")
            }
          }

          is ScannerUiState.Error -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("Could Not Read Code", style = MaterialTheme.typography.titleLarge)
              }
              AnimatedIconButton(
                onClick = { scannerViewModel.resetScanner() },
                modifier = Modifier.testTag("scanner_sheet_close_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close scan error")
              }
            }
            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              AnimatedOutlinedButton(
                onClick = {
                  scannerViewModel.resetScanner()
                  showManualDialog = true
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Text("Enter Manually", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              AnimatedButton(
                onClick = {
                  isScannerPaused = false
                  onToggleScannerPaused(false)
                  scannerViewModel.resetScanner(allowSameCode = true)
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Text("Try Again", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          ScannerUiState.Idle,
          is ScannerUiState.LookingUp,
          -> Unit
        }
          }
        }
      }
    }
  }
  }
}

// CameraView is implemented in com.example.ui.components.CameraView

@Composable
private fun ScanningReticleOverlay(
  isLiveScanning: Boolean,
  isProcessingScan: Boolean,
  detectionLaserProgress: Float,
  detectionRippleProgress: Float,
  isDetectionLocked: Boolean,
  reducedMotion: Boolean,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "scanningOverlay")

  val sweepPhase = if ((isLiveScanning || isProcessingScan) && !reducedMotion) {
    val phase by infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "harmonicSweepPhase",
    )
    phase
  } else {
    0.25f
  }

  val orbitPhase = if (isProcessingScan && !reducedMotion) {
    val phase by infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1150, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "processingOrbitPhase",
    )
    phase
  } else {
    0f
  }

  val isLocked = isDetectionLocked || detectionRippleProgress > 0f || detectionLaserProgress > 0f

  val activeAccentColor by animateColorAsState(
    targetValue = when {
      isLocked -> LedgerJadeDark
      isProcessingScan -> SignalIndigoDark
      else -> ReticleAmber
    },
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200),
    label = "reticleAccentColor",
  )

  val lockInsetFraction by animateFloatAsState(
    targetValue = if (isLocked) 1f else 0f,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180, easing = FastOutSlowInEasing),
    label = "reticleLockInset",
  )

  val scrimPath = remember { Path().apply { fillType = PathFillType.EvenOdd } }
  val reticleOutlinePath = remember { Path() }
  val orbitSegmentPath = remember { Path() }
  val pathMeasure = remember { PathMeasure() }

  Canvas(modifier = modifier) {
    val lockInset = 4.dp.toPx() * lockInsetFraction
    val boxW = (size.width * 0.78f) - (lockInset * 2f)
    val boxH = (size.height * 0.44f) - (lockInset * 2f)
    val left = (size.width - boxW) / 2f
    val top = (size.height - boxH) / 2f
    val right = left + boxW
    val bottom = top + boxH
    val radius = 14.dp.toPx()
    val corner = 24.dp.toPx()

    // Optical cutout scrim: dims exterior while keeping the reticle window crystal clear
    scrimPath.reset()
    scrimPath.addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
    scrimPath.addRoundRect(
      RoundRect(
        left = left,
        top = top,
        right = right,
        bottom = bottom,
        cornerRadius = CornerRadius(radius, radius),
      ),
    )
    drawPath(
      path = scrimPath,
      color = ViewfinderVoid.copy(alpha = if (isProcessingScan) 0.56f else 0.42f),
    )

    reticleOutlinePath.reset()
    reticleOutlinePath.addRoundRect(
      RoundRect(
        left = left,
        top = top,
        right = right,
        bottom = bottom,
        cornerRadius = CornerRadius(radius, radius),
      ),
    )

    if (isLocked) {
      val flashAlpha = if (detectionLaserProgress > 0f) {
        (1f - detectionLaserProgress).coerceIn(0f, 1f) * 0.24f
      } else {
        0.16f
      }
      drawPath(
        path = reticleOutlinePath,
        color = LedgerJadeDark.copy(alpha = flashAlpha),
      )
    } else if (isProcessingScan) {
      drawPath(
        path = reticleOutlinePath,
        color = SignalIndigoDark.copy(alpha = 0.08f),
      )
    }

    // Fine reticle glass border
    drawPath(
      path = reticleOutlinePath,
      color = if (isLocked) LedgerJadeDark.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.24f),
      style = Stroke(width = if (isLocked) 2.2.dp.toPx() else 1.dp.toPx()),
    )

    // Smooth dual-segment perimeter orbit while a scan/lookup is actively in progress
    if (isProcessingScan && !isLocked && !reducedMotion) {
      pathMeasure.setPath(reticleOutlinePath, forceClosed = true)
      val totalLength = pathMeasure.length
      if (totalLength > 0f) {
        val segLen = totalLength * 0.22f
        val startA = orbitPhase * totalLength
        val endA = startA + segLen

        orbitSegmentPath.reset()
        if (endA <= totalLength) {
          pathMeasure.getSegment(startA, endA, orbitSegmentPath, true)
        } else {
          pathMeasure.getSegment(startA, totalLength, orbitSegmentPath, true)
          pathMeasure.getSegment(0f, endA - totalLength, orbitSegmentPath, true)
        }
        drawPath(
          path = orbitSegmentPath,
          color = SignalIndigoDark,
          style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
        )

        val startB = ((orbitPhase + 0.5f) % 1f) * totalLength
        val endB = startB + segLen
        orbitSegmentPath.reset()
        if (endB <= totalLength) {
          pathMeasure.getSegment(startB, endB, orbitSegmentPath, true)
        } else {
          pathMeasure.getSegment(startB, totalLength, orbitSegmentPath, true)
          pathMeasure.getSegment(0f, endB - totalLength, orbitSegmentPath, true)
        }
        drawPath(
          path = orbitSegmentPath,
          color = LedgerJadeDark.copy(alpha = 0.9f),
          style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
        )
      }
    }

    // Precision corner brackets
    val strokeW = if (isLocked) 3.8.dp.toPx() else 3.2.dp.toPx()
    val bracketAlpha = if (isLiveScanning && !reducedMotion && !isLocked) {
      0.82f + 0.18f * abs(sin(sweepPhase * 2f * PI.toFloat()))
    } else {
      1f
    }
    val bracketColor = activeAccentColor.copy(alpha = bracketAlpha)
    drawLine(bracketColor, Offset(left, top + radius * 0.35f), Offset(left, top + corner), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(left + radius * 0.35f, top), Offset(left + corner, top), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(right - corner, top), Offset(right - radius * 0.35f, top), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(right, top + radius * 0.35f), Offset(right, top + corner), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(left + radius * 0.35f, bottom), Offset(left + corner, bottom), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(left, bottom - corner), Offset(left, bottom - radius * 0.35f), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(right - corner, bottom), Offset(right - radius * 0.35f, bottom), strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(right, bottom - corner), Offset(right, bottom - radius * 0.35f), strokeW, cap = StrokeCap.Round)

    // Subtle side alignment ticks
    val tickLen = 7.dp.toPx()
    val midY = top + boxH / 2f
    drawLine(Color.White.copy(alpha = 0.36f), Offset(left, midY), Offset(left + tickLen, midY), 1.4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.36f), Offset(right - tickLen, midY), Offset(right, midY), 1.4.dp.toPx(), cap = StrokeCap.Round)

    // Smooth harmonic optical laser sweep with directional glow trail
    if ((isLiveScanning || isProcessingScan) && !isLocked) {
      val angle = sweepPhase * 2f * PI.toFloat()
      val yNorm = if (reducedMotion) 0.5f else (0.5f - 0.5f * cos(angle))
      val scanY = top + 12.dp.toPx() + (boxH - 24.dp.toPx()) * yNorm
      val movingDown = sweepPhase < 0.5f
      val speedFactor = if (reducedMotion) 0.4f else abs(sin(angle)).coerceIn(0.25f, 1f)
      val trailHeight = (30.dp.toPx() * speedFactor).coerceAtLeast(10.dp.toPx())

      val beamColor = if (isProcessingScan) SignalIndigoDark else ReticleAmber
      val trailTop = if (movingDown) scanY - trailHeight else scanY
      val trailBottom = if (movingDown) scanY else scanY + trailHeight
      val trailColors = if (movingDown) {
        listOf(Color.Transparent, beamColor.copy(alpha = 0.26f * speedFactor))
      } else {
        listOf(beamColor.copy(alpha = 0.26f * speedFactor), Color.Transparent)
      }

      if (!reducedMotion) {
        drawRect(
          brush = Brush.verticalGradient(
            colors = trailColors,
            startY = trailTop,
            endY = trailBottom,
          ),
          topLeft = Offset(left + 10.dp.toPx(), trailTop),
          size = androidx.compose.ui.geometry.Size(boxW - 20.dp.toPx(), trailHeight),
        )
      }

      // Soft bloom around laser core
      drawLine(
        brush = Brush.horizontalGradient(
          colors = listOf(Color.Transparent, beamColor.copy(alpha = 0.45f), beamColor.copy(alpha = 0.45f), Color.Transparent),
          startX = left + 8.dp.toPx(),
          endX = right - 8.dp.toPx(),
        ),
        start = Offset(left + 8.dp.toPx(), scanY),
        end = Offset(right - 8.dp.toPx(), scanY),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Sharp optical laser core
      drawLine(
        brush = Brush.horizontalGradient(
          colors = listOf(Color.Transparent, beamColor, Color.White, beamColor, Color.Transparent),
          startX = left + 8.dp.toPx(),
          endX = right - 8.dp.toPx(),
        ),
        start = Offset(left + 8.dp.toPx(), scanY),
        end = Offset(right - 8.dp.toPx(), scanY),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    // Rapid detection confirmation beam
    if (detectionLaserProgress > 0f) {
      val sweepFraction = if (detectionLaserProgress <= 0.5f) {
        detectionLaserProgress * 2f
      } else {
        1f - ((detectionLaserProgress - 0.5f) * 2f)
      }.coerceIn(0.06f, 0.94f)
      val lockY = top + (boxH * sweepFraction)
      drawLine(
        brush = Brush.horizontalGradient(
          colors = listOf(Color.Transparent, Color.White, LedgerJadeDark, Color.White, Color.Transparent),
          startX = left + 8.dp.toPx(),
          endX = right - 8.dp.toPx(),
        ),
        start = Offset(left + 8.dp.toPx(), lockY),
        end = Offset(right - 8.dp.toPx(), lockY),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    // Expanding detection lock halo
    if (detectionRippleProgress > 0f) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val maxRadius = minOf(boxW, boxH) * 0.72f
      val outerRadius = maxRadius * detectionRippleProgress
      val outerAlpha = (1f - detectionRippleProgress).coerceIn(0f, 1f) * 0.8f

      drawCircle(
        color = LedgerJadeDark.copy(alpha = outerAlpha * 0.2f),
        radius = outerRadius,
        center = center,
      )
      drawCircle(
        color = LedgerJadeDark.copy(alpha = outerAlpha),
        radius = outerRadius,
        center = center,
        style = Stroke(width = 3.dp.toPx()),
      )
    }
  }
}

@Composable
private fun ScanRewardAdUnlockButton(
  adLoadState: RewardedAdLoadState,
  onClick: () -> Unit,
) {
  RewardedAdButton(
    adLoadState = adLoadState,
    onClick = onClick,
    readyText = "Claim Scan Bonus · Watch Ad (+10% Share)",
    loadingText = "Loading Rewarded Ad (+10%)…",
    showingText = "Playing Rewarded Ad…",
    unavailableText = "Retry Rewarded Ad (+10% Share)",
    modifier = Modifier
      .fillMaxWidth()
      .testTag("scanner_watch_rewarded_ad_button"),
  )
}

