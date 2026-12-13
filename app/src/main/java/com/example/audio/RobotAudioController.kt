package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "RobotAudioController"
private const val SAMPLE_RATE = 22050

class RobotAudioController(context: Context) {
  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  private val _isSpeaking = MutableStateFlow(false)
  val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

  private var tts: TextToSpeech? = null
  private var ttsInitialized = false
  private var ttsInitializing = false
  private var pendingSpeech: Pair<String, Boolean>? = null
  private var soundJob: Job? = null
  private var currentUtteranceId: String? = null

  private fun ensureTts() {
    if (ttsInitialized || ttsInitializing) return
    ttsInitializing = true
    runCatching {
      tts = TextToSpeech(appContext) { status ->
        ttsInitializing = false
        ttsInitialized = (status == TextToSpeech.SUCCESS)
        if (ttsInitialized) {
          tts?.setPitch(1.06f)
          tts?.setSpeechRate(1.02f)
          tts?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
              override fun onStart(utteranceId: String?) {
                if (utteranceId == currentUtteranceId) {
                  _isSpeaking.value = true
                }
              }

              override fun onDone(utteranceId: String?) {
                if (utteranceId == currentUtteranceId) {
                  _isSpeaking.value = false
                }
              }

              @Deprecated("Deprecated in Java")
              override fun onError(utteranceId: String?) {
                if (utteranceId == currentUtteranceId) {
                  _isSpeaking.value = false
                }
              }

              override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId == currentUtteranceId) {
                  _isSpeaking.value = false
                }
              }
            },
          )
          val queued = pendingSpeech
          pendingSpeech = null
          if (queued != null && queued.second) {
            speakInternal(queued.first)
          }
        } else {
          pendingSpeech = null
          _isSpeaking.value = false
        }
      }
    }.onFailure { err ->
      ttsInitializing = false
      ttsInitialized = false
      Log.w(TAG, "TextToSpeech unavailable: ${err.message}")
    }
  }

  fun speak(rawText: String, voiceEnabled: Boolean) {
    val clean = sanitizeForSpeech(rawText)
    if (!voiceEnabled || clean.isBlank()) {
      stopSpeaking()
      return
    }
    if (!ttsInitialized) {
      pendingSpeech = clean to true
      ensureTts()
      return
    }
    speakInternal(clean)
  }

  private fun speakInternal(cleanText: String) {
    runCatching {
      val engine = tts ?: return
      val hasBengali = cleanText.any { it in '\u0980'..'\u09FF' }
      val targetLocale = if (hasBengali) Locale.forLanguageTag("bn-BD") else Locale.US
      val langResult = engine.isLanguageAvailable(targetLocale)
      if (langResult >= TextToSpeech.LANG_AVAILABLE) {
        engine.language = targetLocale
      } else {
        engine.language = Locale.US
      }

      val utteranceId = "robot_${UUID.randomUUID()}"
      currentUtteranceId = utteranceId
      _isSpeaking.value = true
      val params = Bundle().apply {
        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
      }
      val speakStatus = engine.speak(cleanText.take(2000), TextToSpeech.QUEUE_FLUSH, params, utteranceId)
      if (speakStatus != TextToSpeech.SUCCESS) {
        _isSpeaking.value = false
      }
    }.onFailure { err ->
      _isSpeaking.value = false
      Log.w(TAG, "TTS speak failed: ${err.message}")
    }
  }

  fun stopSpeaking() {
    pendingSpeech = null
    currentUtteranceId = null
    _isSpeaking.value = false
    runCatching {
      tts?.stop()
    }
  }

  fun playGreetingChime(enabled: Boolean) {
    if (!enabled) return
    playChordSequence(
      notesHz = listOf(523.25 to 75, 659.25 to 75, 783.99 to 120),
      volume = 0.20f,
    )
  }

  fun playTapChirp(enabled: Boolean) {
    if (!enabled) return
    playChordSequence(
      notesHz = listOf(698.46 to 65, 987.77 to 95),
      volume = 0.18f,
    )
  }

  fun playThinkingBlip(enabled: Boolean) {
    if (!enabled) return
    playChordSequence(
      notesHz = listOf(440.0 to 55, 587.33 to 75),
      volume = 0.14f,
    )
  }

  fun playSuccessChime(enabled: Boolean) {
    if (!enabled) return
    playChordSequence(
      notesHz = listOf(587.33 to 65, 739.99 to 65, 880.0 to 130),
      volume = 0.20f,
    )
  }

  private fun playChordSequence(notesHz: List<Pair<Double, Int>>, volume: Float) {
    soundJob?.cancel()
    soundJob = scope.launch {
      runCatching {
        val totalSamples = notesHz.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        if (totalSamples <= 0) return@runCatching
        val pcm = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, durationMs) in notesHz) {
          val count = (SAMPLE_RATE * durationMs) / 1000
          for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val attack = (progress * 10.0).coerceIn(0.0, 1.0)
            val decay = exp(-3.4 * progress)
            val fundamental = sin(2.0 * PI * freq * t)
            val harmonic = 0.28 * sin(2.0 * PI * (freq * 2.0) * t)
            val sample = (fundamental + harmonic) * attack * decay * volume
            pcm[cursor++] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
          }
        }

        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(pcm.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        val totalMs = notesHz.sumOf { it.second }.toLong() + 40L
        delay(totalMs)
        runCatching {
          track.stop()
          track.release()
        }
      }.onFailure { err ->
        Log.d(TAG, "AudioTrack playback skipped: ${err.message}")
      }
    }
  }

  fun shutdown() {
    soundJob?.cancel()
    stopSpeaking()
    runCatching {
      tts?.shutdown()
    }
    tts = null
    ttsInitialized = false
  }

  private fun sanitizeForSpeech(text: String): String =
    text
      .replace(Regex("[*`_#>]"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
}
