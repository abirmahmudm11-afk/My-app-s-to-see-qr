package com.example.ui.components

import android.annotation.SuppressLint
import android.os.SystemClock
import android.util.Size
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.domain.SupportedBarcodeFormat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reusable CameraX + ML Kit [BarcodeScanning] viewfinder that detects QR codes and retail
 * barcodes in real time, with pinch-to-zoom, tap-to-focus, and lifecycle-safe disposal.
 */
@SuppressLint("ClickableViewAccessibility")
@OptIn(ExperimentalGetImage::class)
@Composable
fun CameraView(
  lifecycleOwner: LifecycleOwner,
  modifier: Modifier = Modifier,
  scanner: BarcodeScanner? = null,
  analysisExecutor: ExecutorService? = null,
  paused: Boolean = false,
  throttleMs: Long = 110L,
  onCameraBound: (Camera) -> Unit = {},
  onZoomRatioChanged: (Float) -> Unit = {},
  onCameraUnavailable: (String) -> Unit = {},
  onEmptyFrame: () -> Unit = {},
  onBarcodeDetected: (String, SupportedBarcodeFormat) -> Unit,
) {
  val context = LocalContext.current
  val ownedScanner = remember(scanner) {
    if (scanner != null) null
    else runCatching {
      val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
          Barcode.FORMAT_QR_CODE,
          Barcode.FORMAT_EAN_13,
          Barcode.FORMAT_EAN_8,
          Barcode.FORMAT_UPC_A,
          Barcode.FORMAT_UPC_E,
          Barcode.FORMAT_CODE_128,
          Barcode.FORMAT_CODE_39,
          Barcode.FORMAT_CODE_93,
          Barcode.FORMAT_DATA_MATRIX,
          Barcode.FORMAT_PDF417,
          Barcode.FORMAT_AZTEC,
          Barcode.FORMAT_ITF,
          Barcode.FORMAT_CODABAR,
        )
        .build()
      BarcodeScanning.getClient(options)
    }.getOrNull()
  }
  val activeScanner = scanner ?: ownedScanner

  val ownedExecutor = remember(analysisExecutor) {
    if (analysisExecutor != null) null else Executors.newSingleThreadExecutor()
  }
  val activeExecutor = analysisExecutor ?: ownedExecutor

  DisposableEffect(ownedScanner, ownedExecutor) {
    onDispose {
      runCatching { ownedScanner?.close() }
      runCatching { ownedExecutor?.shutdown() }
    }
  }

  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.PERFORMANCE
    }
  }
  val pausedState = remember { mutableStateOf(paused) }
  pausedState.value = paused
  val latestOnBarcodeDetected by rememberUpdatedState(onBarcodeDetected)
  val latestOnEmptyFrame by rememberUpdatedState(onEmptyFrame)
  val latestOnZoomChanged by rememberUpdatedState(onZoomRatioChanged)
  val latestOnCameraBound by rememberUpdatedState(onCameraBound)
  val latestOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)
  val isProcessingFrame = remember { AtomicBoolean(false) }
  val imageAnalysisRef = remember { mutableStateOf<ImageAnalysis?>(null) }
  val analyzerState = remember { mutableStateOf<ImageAnalysis.Analyzer?>(null) }

  androidx.compose.runtime.LaunchedEffect(paused, imageAnalysisRef.value, analyzerState.value) {
    val analysis = imageAnalysisRef.value ?: return@LaunchedEffect
    val analyzer = analyzerState.value
    if (paused || analyzer == null) {
      runCatching { analysis.clearAnalyzer() }
    } else if (activeExecutor != null) {
      runCatching { analysis.setAnalyzer(activeExecutor, analyzer) }
    }
  }

  DisposableEffect(lifecycleOwner, activeScanner, activeExecutor) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    val mainExecutor = ContextCompat.getMainExecutor(context)
    var providerRef: ProcessCameraProvider? = null
    var cameraRef: Camera? = null
    var isDisposed = false
    var lastAnalyzedMs = 0L

    val scaleGestureDetector = ScaleGestureDetector(
      context,
      object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
          val activeCamera = cameraRef ?: return false
          val zoomState = activeCamera.cameraInfo.zoomState.value ?: return false
          val nextZoom = (zoomState.zoomRatio * detector.scaleFactor)
            .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
          runCatching { activeCamera.cameraControl.setZoomRatio(nextZoom) }
          latestOnZoomChanged(nextZoom)
          return true
        }
      },
    )

    previewView.setOnTouchListener { _, event ->
      scaleGestureDetector.onTouchEvent(event)
      if (!scaleGestureDetector.isInProgress && event.action == MotionEvent.ACTION_UP) {
        val activeCamera = cameraRef ?: return@setOnTouchListener false
        val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
        val action = FocusMeteringAction.Builder(point).build()
        runCatching { activeCamera.cameraControl.startFocusAndMetering(action) }
      }
      true
    }

    cameraProviderFuture.addListener(
      {
        if (isDisposed) return@addListener
        runCatching {
          val cameraProvider = cameraProviderFuture.get()
          if (isDisposed) {
            runCatching { cameraProvider.unbindAll() }
            return@addListener
          }
          providerRef = cameraProvider
          val selector = when {
            runCatching { cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false) ->
              CameraSelector.DEFAULT_BACK_CAMERA
            runCatching { cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false) ->
              CameraSelector.DEFAULT_FRONT_CAMERA
            else -> null
          }
          if (selector == null) {
            latestOnCameraUnavailable("No camera hardware detected on this device. Use Photo or Manual GTIN below.")
            return@addListener
          }

          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }

          val resolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
              ResolutionStrategy(
                Size(1280, 720),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
              ),
            )
            .build()

          val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolutionSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

          val frameAnalyzer = ImageAnalysis.Analyzer { imageProxy ->
            val nowMs = SystemClock.elapsedRealtime()
            val isLifecycleActive = lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            if (
              isDisposed ||
              pausedState.value ||
              !isLifecycleActive ||
              (nowMs - lastAnalyzedMs) < throttleMs ||
              !isProcessingFrame.compareAndSet(false, true)
            ) {
              imageProxy.close()
              return@Analyzer
            }
            val mediaImage = imageProxy.image
            if (mediaImage != null && activeScanner != null) {
              lastAnalyzedMs = nowMs
              runCatching {
                val inputImage = InputImage.fromMediaImage(
                  mediaImage,
                  imageProxy.imageInfo.rotationDegrees,
                )
                activeScanner.process(inputImage)
                  .addOnSuccessListener { barcodes ->
                    if (isDisposed || pausedState.value) return@addOnSuccessListener
                    val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    if (match != null) {
                      val value = match.rawValue.orEmpty()
                      val fmt = SupportedBarcodeFormat.fromMlKitFormat(match.format)
                      mainExecutor.execute {
                        if (!isDisposed && !pausedState.value) {
                          latestOnBarcodeDetected(value, fmt)
                        }
                      }
                    } else {
                      mainExecutor.execute {
                        if (!isDisposed && !pausedState.value) {
                          latestOnEmptyFrame()
                        }
                      }
                    }
                  }
                  .addOnCompleteListener {
                    isProcessingFrame.set(false)
                    imageProxy.close()
                  }
              }.onFailure {
                isProcessingFrame.set(false)
                imageProxy.close()
              }
            } else {
              isProcessingFrame.set(false)
              imageProxy.close()
            }
          }

          imageAnalysisRef.value = imageAnalysis
          analyzerState.value = frameAnalyzer
          if (!pausedState.value && activeExecutor != null) {
            imageAnalysis.setAnalyzer(activeExecutor, frameAnalyzer)
          }

          cameraProvider.unbindAll()
          val camera = cameraProvider.bindToLifecycle(
            lifecycleOwner,
            selector,
            preview,
            imageAnalysis,
          )
          cameraRef = camera
          latestOnCameraBound(camera)
        }.onFailure { err ->
          latestOnCameraUnavailable(err.message ?: "Camera unavailable on this device. Use Photo or Manual GTIN below.")
        }
      },
      mainExecutor,
    )

    onDispose {
      isDisposed = true
      runCatching { imageAnalysisRef.value?.clearAnalyzer() }
      imageAnalysisRef.value = null
      analyzerState.value = null
      isProcessingFrame.set(false)
      previewView.setOnTouchListener(null)
      runCatching { cameraRef?.cameraControl?.enableTorch(false) }
      runCatching { providerRef?.unbindAll() }
    }
  }

  AndroidView(
    factory = { previewView },
    modifier = modifier
      .fillMaxSize()
      .testTag("camera_preview_surface"),
  )
}
