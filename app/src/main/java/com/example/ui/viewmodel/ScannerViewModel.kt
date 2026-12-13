package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.CatalogProduct
import com.example.data.model.VerificationStatus
import com.example.data.repository.ProductApiMetadata
import com.example.data.repository.ProductLookupOutcome
import com.example.di.AppContainer
import com.example.domain.BarcodeValidationResult
import com.example.domain.BarcodeValidator
import com.example.domain.SupportedBarcodeFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface ScannerUiState {
  data object Idle : ScannerUiState
  data class LookingUp(val barcode: String, val format: SupportedBarcodeFormat) : ScannerUiState
  data class Matched(
    val barcode: String,
    val format: SupportedBarcodeFormat,
    val product: CatalogProduct,
    val fromOfflineCache: Boolean,
    val apiMetadata: ProductApiMetadata = ProductApiMetadata(),
  ) : ScannerUiState

  data class QrUrlDetected(
    val rawValue: String,
    val url: String,
    val embeddedBarcode: String?,
    val format: SupportedBarcodeFormat,
    val isFetchingLinkedProduct: Boolean = false,
    val linkedProduct: CatalogProduct? = null,
    val linkedMetadata: ProductApiMetadata = ProductApiMetadata(),
  ) : ScannerUiState

  data class QrPromoDetected(
    val rawValue: String,
    val promoCode: String,
    val campaignHint: String?,
    val format: SupportedBarcodeFormat,
  ) : ScannerUiState

  data class QrWifiDetected(
    val rawValue: String,
    val ssid: String,
    val security: String,
    val password: String,
    val hidden: Boolean,
    val format: SupportedBarcodeFormat,
  ) : ScannerUiState

  data class QrWalletDetected(
    val rawValue: String,
    val network: String,
    val address: String,
    val format: SupportedBarcodeFormat,
  ) : ScannerUiState

  data class NotFound(val barcode: String, val format: SupportedBarcodeFormat) : ScannerUiState
  data class Error(val message: String) : ScannerUiState
}

class ScannerViewModel(private val container: AppContainer) : ViewModel() {
  private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
  val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

  private val _detectionPulseSeq = MutableStateFlow(0L)
  val detectionPulseSeq: StateFlow<Long> = _detectionPulseSeq.asStateFlow()

  private var lastProcessedBarcode: String? = null
  private var lastCameraRawBarcode: String? = null
  private var suppressedCameraBarcode: String? = null
  private var lastProcessedAtMs: Long = 0L
  private var lastResetAtMs: Long = 0L
  @Volatile
  private var isCameraPaused: Boolean = false
  private var activeLookupJob: Job? = null
  private var lookupSeq: Long = 0L

  fun setCameraPaused(paused: Boolean) {
    isCameraPaused = paused
  }

  fun onEmptyCameraFrame() {
    suppressedCameraBarcode = null
  }

  fun processScannedBarcode(
    rawValue: String,
    format: SupportedBarcodeFormat,
    fromCamera: Boolean = true,
  ) {
    val clean = rawValue.trim()
    val now = System.currentTimeMillis()
    if (fromCamera) {
      if (isCameraPaused) return
      if (_uiState.value !is ScannerUiState.Idle) return
      if ((now - lastResetAtMs) < 900L) return
      if (clean == suppressedCameraBarcode) return
      if (clean == lastProcessedBarcode && (now - lastProcessedAtMs) < 3_000L) {
        return
      }
    } else {
      suppressedCameraBarcode = null
    }
    if (_uiState.value is ScannerUiState.LookingUp) return
    if (fromCamera) {
      lastCameraRawBarcode = clean
    } else {
      lastCameraRawBarcode = null
    }

    when (val qrResolution = BarcodeValidator.classifyQrPayload(clean, format)) {
      is BarcodeValidator.QrPayloadResolution.WebUrl -> {
        lastProcessedBarcode = clean
        lastProcessedAtMs = now
        _detectionPulseSeq.value = _detectionPulseSeq.value + 1L
        val embedded = qrResolution.embeddedBarcode
        _uiState.value = ScannerUiState.QrUrlDetected(
          rawValue = clean,
          url = qrResolution.url,
          embeddedBarcode = embedded,
          format = format,
          isFetchingLinkedProduct = !embedded.isNullOrBlank(),
        )
        viewModelScope.launch {
          runCatching {
            withTimeoutOrNull(4_000L) {
              container.userWalletRepository.recordScan(
                barcodeValue = clean.take(128),
                barcodeFormat = format.label,
                productName = "QR Product Link",
                brand = "",
                category = "QR Web Link",
                description = qrResolution.url,
                imageUrl = "",
                sourceProvider = "QR URL",
                verificationStatus = VerificationStatus.UNKNOWN.name,
                scanResult = "MATCHED",
              )
            }
          }
        }
        if (!embedded.isNullOrBlank()) {
          viewModelScope.launch {
            val outcome = runCatching {
              withTimeoutOrNull(10_000L) {
                container.productRepository.lookupByBarcode(embedded)
              }
            }.getOrNull()
            val current = _uiState.value
            if (current is ScannerUiState.QrUrlDetected && current.rawValue == clean) {
              when (outcome) {
                is ProductLookupOutcome.Found -> {
                  _uiState.value = current.copy(
                    isFetchingLinkedProduct = false,
                    linkedProduct = outcome.product,
                    linkedMetadata = outcome.apiMetadata,
                  )
                }
                else -> {
                  _uiState.value = current.copy(isFetchingLinkedProduct = false)
                }
              }
            }
          }
        }
        return
      }
      is BarcodeValidator.QrPayloadResolution.WifiNetwork -> {
        lastProcessedBarcode = clean
        lastProcessedAtMs = now
        _detectionPulseSeq.value = _detectionPulseSeq.value + 1L
        viewModelScope.launch {
          runCatching {
            withTimeoutOrNull(4_000L) {
              container.userWalletRepository.recordScan(
                barcodeValue = clean.take(128),
                barcodeFormat = format.label,
                productName = "Wi-Fi: ${qrResolution.ssid}",
                brand = qrResolution.security,
                category = "Wi-Fi QR",
                description = "Network ${qrResolution.ssid} (${qrResolution.security})",
                imageUrl = "",
                sourceProvider = "QR Wi-Fi",
                verificationStatus = VerificationStatus.UNKNOWN.name,
                scanResult = "MATCHED",
              )
            }
          }
        }
        _uiState.value = ScannerUiState.QrWifiDetected(
          rawValue = clean,
          ssid = qrResolution.ssid,
          security = qrResolution.security,
          password = qrResolution.password,
          hidden = qrResolution.hidden,
          format = format,
        )
        return
      }
      is BarcodeValidator.QrPayloadResolution.CryptoAddress -> {
        lastProcessedBarcode = clean
        lastProcessedAtMs = now
        _detectionPulseSeq.value = _detectionPulseSeq.value + 1L
        viewModelScope.launch {
          runCatching {
            withTimeoutOrNull(4_000L) {
              container.userWalletRepository.recordScan(
                barcodeValue = qrResolution.address,
                barcodeFormat = format.label,
                productName = "BEP-20 Wallet Address",
                brand = qrResolution.network,
                category = "Crypto QR",
                description = qrResolution.address,
                imageUrl = "",
                sourceProvider = "QR Wallet",
                verificationStatus = VerificationStatus.UNKNOWN.name,
                scanResult = "MATCHED",
              )
            }
          }
        }
        _uiState.value = ScannerUiState.QrWalletDetected(
          rawValue = clean,
          network = qrResolution.network,
          address = qrResolution.address,
          format = format,
        )
        return
      }
      is BarcodeValidator.QrPayloadResolution.PromoCode -> {
        lastProcessedBarcode = clean
        lastProcessedAtMs = now
        _detectionPulseSeq.value = _detectionPulseSeq.value + 1L
        viewModelScope.launch {
          runCatching {
            withTimeoutOrNull(4_000L) {
              container.userWalletRepository.recordScan(
                barcodeValue = clean.take(128),
                barcodeFormat = format.label,
                productName = "Promo: ${qrResolution.code}",
                brand = qrResolution.campaignHint.orEmpty(),
                category = "Promotional QR",
                description = "Promo code ${qrResolution.code}",
                imageUrl = "",
                sourceProvider = "QR Promo",
                verificationStatus = VerificationStatus.UNKNOWN.name,
                scanResult = "MATCHED",
              )
            }
          }
        }
        _uiState.value = ScannerUiState.QrPromoDetected(
          rawValue = clean,
          promoCode = qrResolution.code,
          campaignHint = qrResolution.campaignHint,
          format = format,
        )
        return
      }
      BarcodeValidator.QrPayloadResolution.ProductBarcode -> Unit
    }

    val normalizedInput = if (
      clean.startsWith("product:", ignoreCase = true) ||
      clean.startsWith("gtin:", ignoreCase = true) ||
      clean.startsWith("ean:", ignoreCase = true)
    ) {
      clean.substringAfter(":").trim()
    } else {
      clean
    }
    val effectiveFormat = if (
      normalizedInput != clean &&
      format in setOf(SupportedBarcodeFormat.QR_CODE, SupportedBarcodeFormat.AZTEC, SupportedBarcodeFormat.DATA_MATRIX)
    ) {
      SupportedBarcodeFormat.MANUAL
    } else {
      format
    }

    when (val validation = BarcodeValidator.validate(normalizedInput, effectiveFormat)) {
      is BarcodeValidationResult.Invalid -> {
        if (!fromCamera) {
          _uiState.value = ScannerUiState.Error(validation.reason)
        }
      }
      is BarcodeValidationResult.Valid -> {
        lastProcessedBarcode = validation.normalizedValue
        lastProcessedAtMs = now
        _detectionPulseSeq.value = _detectionPulseSeq.value + 1L
        lookupValidatedBarcode(validation.normalizedValue, validation.format)
      }
    }
  }

  fun lookupEmbeddedBarcode(barcode: String) {
    _detectionPulseSeq.value = _detectionPulseSeq.value + 1L
    lookupValidatedBarcode(barcode.trim(), SupportedBarcodeFormat.MANUAL)
  }

  private fun lookupValidatedBarcode(barcode: String, format: SupportedBarcodeFormat) {
    activeLookupJob?.cancel()
    val seq = ++lookupSeq
    activeLookupJob = viewModelScope.launch {
      _uiState.value = ScannerUiState.LookingUp(barcode, format)
      val outcome = runCatching {
        withTimeoutOrNull(12_000L) {
          container.productRepository.lookupByBarcode(barcode)
        }
      }.getOrNull()

      if (seq != lookupSeq) return@launch

      when (outcome) {
        is ProductLookupOutcome.Found -> {
          val product = outcome.product
          _uiState.value = ScannerUiState.Matched(
            barcode = barcode,
            format = format,
            product = product,
            fromOfflineCache = outcome.fromOfflineCache,
            apiMetadata = outcome.apiMetadata,
          )
          viewModelScope.launch {
            runCatching {
              withTimeoutOrNull(4_000L) {
                container.productRepository.syncScannedProductToFirestore(product)
              }
            }
            runCatching {
              withTimeoutOrNull(4_000L) {
                container.userWalletRepository.recordScan(
                  barcodeValue = barcode,
                  barcodeFormat = format.label,
                  productName = product.name,
                  brand = product.brand,
                  category = product.category,
                  description = product.description,
                  imageUrl = product.imageUrl,
                  sourceProvider = product.dataProvider,
                  verificationStatus = product.verificationStatus,
                  scanResult = "MATCHED",
                  quantity = outcome.apiMetadata.quantity,
                  nutriscoreGrade = outcome.apiMetadata.nutriscoreGrade,
                  ecoscoreGrade = outcome.apiMetadata.ecoscoreGrade,
                  packaging = outcome.apiMetadata.packaging,
                  stores = outcome.apiMetadata.stores.take(3).joinToString(", "),
                )
              }
            }
          }
        }
        is ProductLookupOutcome.NetworkError -> {
          _uiState.value = ScannerUiState.NotFound(barcode, format)
          viewModelScope.launch {
            runCatching {
              withTimeoutOrNull(4_000L) {
                container.userWalletRepository.recordScan(
                  barcodeValue = barcode,
                  barcodeFormat = format.label,
                  productName = "Pending Lookup ($barcode)",
                  brand = "",
                  category = "",
                  description = outcome.message,
                  imageUrl = "",
                  sourceProvider = "Network Pending",
                  verificationStatus = VerificationStatus.UNKNOWN.name,
                  scanResult = "NOT_FOUND",
                )
              }
            }
          }
        }
        is ProductLookupOutcome.NotFound, null -> {
          _uiState.value = ScannerUiState.NotFound(barcode, format)
          viewModelScope.launch {
            runCatching {
              withTimeoutOrNull(4_000L) {
                container.userWalletRepository.recordScan(
                  barcodeValue = barcode,
                  barcodeFormat = format.label,
                  productName = "Unlisted Barcode",
                  brand = "",
                  category = "",
                  description = "No catalog match returned",
                  imageUrl = "",
                  sourceProvider = "None",
                  verificationStatus = VerificationStatus.UNKNOWN.name,
                  scanResult = "NOT_FOUND",
                )
              }
            }
          }
        }
      }
    }
  }

  fun resetScanner(allowSameCode: Boolean = false) {
    activeLookupJob?.cancel()
    activeLookupJob = null
    lookupSeq++
    if (allowSameCode) {
      lastResetAtMs = 0L
      suppressedCameraBarcode = null
      lastProcessedBarcode = null
      lastCameraRawBarcode = null
    } else {
      lastResetAtMs = System.currentTimeMillis()
      suppressedCameraBarcode = lastCameraRawBarcode ?: lastProcessedBarcode
    }
    _uiState.value = ScannerUiState.Idle
  }

  companion object {
    fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T = ScannerViewModel(container) as T
    }
  }
}
