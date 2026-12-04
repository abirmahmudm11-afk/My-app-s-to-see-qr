package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Plays a short, crisp three-note ascending confirmation chime and triggers subtle
 * double-pulse hardware haptic feedback immediately upon successful barcode/QR detection.
 */
class BarcodeFeedbackPlayer(private val appContext: Context? = null) {
  private val audioExecutor = Executors.newSingleThreadExecutor()

  fun playSuccessFeedback(
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
  ) {
    if (hapticsEnabled) {
      triggerHapticPulse()
    }
    if (soundEnabled) {
      playSuccessBeep()
    }
  }

  fun playSuccessBeep() {
    if (Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    runCatching {
      audioExecutor.execute {
        val playedWithTrack = playSynthesizedChime()
        if (!playedWithTrack) {
          playFallbackTone()
        }
      }
    }
  }

  @Suppress("DEPRECATION")
  fun triggerHapticPulse() {
    val context = appContext ?: return
    if (Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    runCatching {
      val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
      } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
      if (vibrator == null || !vibrator.hasVibrator()) return@runCatching
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val effect = VibrationEffect.createWaveform(
          longArrayOf(0L, 18L, 26L, 28L),
          intArrayOf(0, 180, 0, 255),
          -1,
        )
        vibrator.vibrate(effect)
      } else {
        vibrator.vibrate(32L)
      }
    }
  }

  private fun playSynthesizedChime(): Boolean {
    val sampleRate = 22050
    val note1Samples = (sampleRate * 0.042).toInt() // C6 (1046.50 Hz)
    val note2Samples = (sampleRate * 0.044).toInt() // E6 (1318.51 Hz)
    val note3Samples = (sampleRate * 0.068).toInt() // G6 (1567.98 Hz)
    val totalSamples = note1Samples + note2Samples + note3Samples
    val pcm = ShortArray(totalSamples)

    fillNoteSamples(pcm, offset = 0, length = note1Samples, freqHz = 1046.50, sampleRate = sampleRate, gain = 0.30)
    fillNoteSamples(pcm, offset = note1Samples, length = note2Samples, freqHz = 1318.51, sampleRate = sampleRate, gain = 0.34)
    fillNoteSamples(
      pcm,
      offset = note1Samples + note2Samples,
      length = note3Samples,
      freqHz = 1567.98,
      sampleRate = sampleRate,
      gain = 0.38,
    )

    val minBuffer = AudioTrack.getMinBufferSize(
      sampleRate,
      AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT,
    )
    if (minBuffer <= 0) return false

    val bufferBytes = maxOf(minBuffer, totalSamples * 2)
    var track: AudioTrack? = null
    return try {
      track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build(),
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(bufferBytes)
        .build()

      track.write(pcm, 0, pcm.size)
      track.play()
      Thread.sleep(170L)
      true
    } catch (_: Throwable) {
      false
    } finally {
      runCatching { track?.stop() }
      runCatching { track?.release() }
    }
  }

  private fun fillNoteSamples(
    pcm: ShortArray,
    offset: Int,
    length: Int,
    freqHz: Double,
    sampleRate: Int,
    gain: Double,
  ) {
    for (i in 0 until length) {
      val env = raisedCosineEnvelope(i, length)
      val fundamental = sin(2.0 * PI * freqHz * i / sampleRate)
      val harmonic = 0.16 * sin(2.0 * PI * (freqHz * 2.0) * i / sampleRate)
      val sample = (fundamental + harmonic) * env * gain
      pcm[offset + i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
    }
  }

  private fun playFallbackTone() {
    var toneGen: ToneGenerator? = null
    try {
      toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
      toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 120)
      Thread.sleep(140L)
    } catch (_: Throwable) {
      // Device audio muted or unavailable in test container
    } finally {
      runCatching { toneGen?.release() }
    }
  }

  private fun raisedCosineEnvelope(index: Int, length: Int): Double {
    val ramp = (length * 0.22).coerceAtLeast(1.0)
    return when {
      index < ramp -> 0.5 * (1.0 - cos(PI * index / ramp))
      index > length - ramp -> 0.5 * (1.0 - cos(PI * (length - index).coerceAtLeast(0) / ramp))
      else -> 1.0
    }
  }

  fun release() {
    runCatching { audioExecutor.shutdownNow() }
  }
}
