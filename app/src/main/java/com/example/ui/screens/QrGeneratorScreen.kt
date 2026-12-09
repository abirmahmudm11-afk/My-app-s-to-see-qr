package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.components.AnimatedButton
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.atmosphericBackdrop
import com.example.ui.theme.TabularDataStyle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

private data class GeneratedQrData(
  val bitmap: Bitmap,
  val moduleCount: Int,
  val errorCorrection: String,
)

private object QrCodeEncoder {
  fun encode(content: String, targetSizePx: Int = 720): GeneratedQrData {
    val hints = mapOf(
      EncodeHintType.CHARACTER_SET to "UTF-8",
      EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
      EncodeHintType.MARGIN to 2,
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, targetSizePx, targetSizePx, hints)
    val width = matrix.width
    val height = matrix.height
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val rowOffset = y * width
      for (x in 0 until width) {
        pixels[rowOffset + x] = if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
      }
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    val rawMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, mapOf(
      EncodeHintType.CHARACTER_SET to "UTF-8",
      EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
      EncodeHintType.MARGIN to 0,
    ))
    return GeneratedQrData(
      bitmap = bitmap,
      moduleCount = rawMatrix.width,
      errorCorrection = "M",
    )
  }
}

private data class QrTemplateChip(
  val label: String,
  val template: String,
)

private val QR_TEMPLATES = listOf(
  QrTemplateChip("URL", "https://world.openfoodfacts.org/"),
  QrTemplateChip("Text", "Scan2Money Verified Code"),
  QrTemplateChip("Wi-Fi", "WIFI:T:WPA;S:GuestNetwork;P:welcome2026;;"),
  QrTemplateChip("Promo", "PROMO:BONUS100"),
)

private fun exportQrBitmapToGallery(
  context: Context,
  bitmap: Bitmap,
): Boolean {
  val fileName = "scan2money_qr_${System.currentTimeMillis()}.png"
  val resolver = context.contentResolver
  val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
  } else {
    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
  }
  val values = ContentValues().apply {
    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Scan2Money")
      put(MediaStore.Images.Media.IS_PENDING, 1)
    }
  }
  val uri = runCatching { resolver.insert(collection, values) }.getOrNull() ?: return false
  val wrote = runCatching {
    resolver.openOutputStream(uri)?.use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    } ?: false
  }.getOrDefault(false)

  if (!wrote) {
    runCatching { resolver.delete(uri, null, null) }
    return false
  }
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    val clearPending = ContentValues().apply {
      put(MediaStore.Images.Media.IS_PENDING, 0)
    }
    runCatching { resolver.update(uri, clearPending, null, null) }
  }
  return true
}

@Composable
fun QrGeneratorScreen(
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var inputText by remember { mutableStateOf("") }
  var activePayload by remember { mutableStateOf<String?>(null) }
  var inputError by remember { mutableStateOf<String?>(null) }
  var pendingSafBitmap by remember { mutableStateOf<Bitmap?>(null) }

  val saveDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("image/png"),
  ) { uri ->
    val bmp = pendingSafBitmap
    pendingSafBitmap = null
    if (uri != null && bmp != null) {
      val saved = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: false
      }.getOrDefault(false)
      onShowMessage(
        if (saved) "Saved QR image to selected folder." else "Could not write QR image file.",
      )
    }
  }

  val generatedQr = remember(activePayload) {
    val payload = activePayload?.takeIf { it.isNotBlank() } ?: return@remember null
    runCatching { QrCodeEncoder.encode(payload) }.getOrNull()
  }

  val generateAction: () -> Unit = {
    val clean = inputText.trim()
    when {
      clean.isEmpty() -> {
        inputError = "Enter text or a URL to generate a QR code."
      }
      clean.length > 500 -> {
        inputError = "Keep QR content at 500 characters or fewer."
      }
      else -> {
        inputError = null
        activePayload = clean
      }
    }
  }

  val sharePlainText: (String) -> Unit = { payload ->
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Scan2Money QR Code")
      putExtra(Intent.EXTRA_TEXT, payload)
    }
    runCatching {
      context.startActivity(Intent.createChooser(sendIntent, "Share QR Content"))
    }.onFailure {
      onShowMessage("No sharing app available on this device.")
    }
  }

  val shareQrImageAndText: (Bitmap, String) -> Unit = { bitmap, payload ->
    val imageUri = runCatching {
      val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
      dir.listFiles()?.forEach { old -> old.delete() }
      val outFile = File(dir, "scan2money_qr_${System.currentTimeMillis()}.png")
      FileOutputStream(outFile).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }.getOrNull()

    if (imageUri != null) {
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        putExtra(Intent.EXTRA_SUBJECT, "Scan2Money QR Code")
        putExtra(Intent.EXTRA_TEXT, payload)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share QR Code"))
      }.onFailure {
        sharePlainText(payload)
      }
    } else {
      sharePlainText(payload)
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val qrPreviewSize = minOf(220.dp, (maxWidth - 96.dp).coerceAtLeast(150.dp))

    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize()
        .imePadding()
        .testTag("qr_generator_screen"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AnimatedIconButton(
            onClick = onBack,
            modifier = Modifier.testTag("qr_generator_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "QR Code Generator",
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Create and share scannable QR codes from text or URLs",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Quick Templates",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              QR_TEMPLATES.forEach { preset ->
                FilterChip(
                  selected = inputText == preset.template,
                  onClick = {
                    inputText = preset.template
                    inputError = null
                    activePayload = preset.template
                  },
                  label = { Text(preset.label) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
                  modifier = Modifier.testTag("qr_template_${preset.label.lowercase()}"),
                )
              }
            }

            OutlinedTextField(
              value = inputText,
              onValueChange = { updated ->
                inputText = updated
                inputError = null
              },
              label = { Text("Text or URL") },
              placeholder = { Text("https://example.com or any text") },
              minLines = 2,
              maxLines = 4,
              isError = inputError != null,
              trailingIcon = {
                if (inputText.isNotEmpty()) {
                  AnimatedIconButton(
                    onClick = {
                      inputText = ""
                      inputError = null
                      activePayload = null
                    },
                    modifier = Modifier.testTag("qr_generator_clear_button"),
                  ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear input")
                  }
                }
              },
              supportingText = {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Supports links, plain text, Wi-Fi strings & promo codes",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = "${inputText.length}/500",
                    style = TabularDataStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("qr_generator_input"),
            )

            AnimatedVisibility(
              visible = inputError != null,
              enter = fadeIn(),
              exit = fadeOut(),
            ) {
              inputError?.let { err ->
                Text(
                  text = err,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("qr_generator_error"),
                )
              }
            }

            AnimatedButton(
              onClick = generateAction,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("qr_generator_generate_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Generate QR Code", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      item {
        AnimatedVisibility(
          visible = generatedQr != null && activePayload != null,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          val qr = generatedQr
          val payload = activePayload
          if (qr != null && payload != null) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("qr_generator_preview_card"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Surface(
                  color = Color.White,
                  shape = RoundedCornerShape(18.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                  shadowElevation = 2.dp,
                ) {
                  Image(
                    bitmap = qr.bitmap.asImageBitmap(),
                    contentDescription = "Generated QR code for $payload",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                      .padding(14.dp)
                      .size(qrPreviewSize)
                      .clip(RoundedCornerShape(8.dp))
                      .background(Color.White)
                      .testTag("qr_generator_qr_image"),
                  )
                }

                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = payload,
                    style = TabularDataStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("qr_generator_encoded_text"),
                  )
                  Text(
                    text = "${qr.moduleCount}×${qr.moduleCount} modules · ECC ${qr.errorCorrection} · ${payload.length} chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  AnimatedOutlinedButton(
                    onClick = {
                      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      cm?.setPrimaryClip(ClipData.newPlainText("Scan2Money QR", payload))
                      onShowMessage("Copied QR content to clipboard.")
                    },
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("qr_generator_copy_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                  ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  AnimatedOutlinedButton(
                    onClick = {
                      val saved = exportQrBitmapToGallery(context, qr.bitmap)
                      if (saved) {
                        onShowMessage("Saved QR image to Gallery (Pictures/Scan2Money).")
                      } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        pendingSafBitmap = qr.bitmap
                        saveDocumentLauncher.launch("scan2money_qr_${System.currentTimeMillis()}.png")
                      } else {
                        onShowMessage("Unable to save QR image to Gallery.")
                      }
                    },
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("qr_generator_export_gallery_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                  ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Image", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }

                AnimatedButton(
                  onClick = { shareQrImageAndText(qr.bitmap, payload) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("qr_generator_share_button"),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Share QR Image", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                AnimatedTextButton(
                  onClick = { sharePlainText(payload) },
                  modifier = Modifier.testTag("qr_generator_share_text_button"),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Share as Plain Text")
                }
              }
            }
          }
        }

        if (generatedQr == null) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("qr_generator_empty_state"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.QrCode2,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier
                    .padding(14.dp)
                    .size(36.dp),
                )
              }
              Text(
                text = "Ready to encode",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "Enter a URL or text message above and tap Generate QR Code to display and share a scannable QR image.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}
