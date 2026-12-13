package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiChatMessage
import com.example.data.repository.AgentSessionContext
import com.example.di.AppContainer
import com.example.location.LiveLocationContext
import com.example.location.LiveLocationProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AiAgentViewModel"

sealed interface AiInferenceState {
  data object Idle : AiInferenceState
  data object Loading : AiInferenceState
  data class Streaming(val text: String) : AiInferenceState
  data class Success(val text: String) : AiInferenceState
  data class Error(val message: String) : AiInferenceState
}

enum class RobotMood {
  IDLE,
  LISTENING,
  THINKING,
  SPEAKING,
  HAPPY,
  ERROR,
}

data class AiAgentUiState(
  val messages: List<AiChatMessage> = emptyList(),
  val inferenceState: AiInferenceState = AiInferenceState.Idle,
  val tutorialState: AiInferenceState = AiInferenceState.Idle,
  val tutorialExplainedStep: Int = -1,
  val liveLocation: LiveLocationContext? = null,
  val isLocating: Boolean = false,
  val locationError: String? = null,
  val isSpeaking: Boolean = false,
  val mood: RobotMood = RobotMood.IDLE,
  val hasGreetingPlayed: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiAgentViewModel(private val container: AppContainer) : ViewModel() {

  private val authUidFlow = MutableStateFlow(container.auth.currentUser?.uid)
  private val inferenceStateFlow = MutableStateFlow<AiInferenceState>(AiInferenceState.Idle)
  private val tutorialStateFlow = MutableStateFlow<AiInferenceState>(AiInferenceState.Idle)
  private val tutorialStepFlow = MutableStateFlow(-1)
  private val liveLocationFlow = MutableStateFlow<LiveLocationContext?>(null)
  private val isLocatingFlow = MutableStateFlow(false)
  private val locationErrorFlow = MutableStateFlow<String?>(null)
  private val happyPulseFlow = MutableStateFlow(false)
  private val listeningFlow = MutableStateFlow(false)

  private var chatJob: Job? = null
  private var tutorialJob: Job? = null
  private var locationJob: Job? = null
  private var hasPlayedGreeting = false

  private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    authUidFlow.value = firebaseAuth.currentUser?.uid
  }

  init {
    container.auth.addAuthStateListener(authListener)
  }

  override fun onCleared() {
    container.auth.removeAuthStateListener(authListener)
    container.audioController.stopSpeaking()
    super.onCleared()
  }

  private val messagesFlow = authUidFlow.flatMapLatest { uid ->
    container.aiAgentRepository.observeMessages(uid)
  }

  val uiState: StateFlow<AiAgentUiState> = combine(
    combine(messagesFlow, inferenceStateFlow, tutorialStateFlow, tutorialStepFlow) { msgs, inf, tut, tutStep ->
      arrayOf<Any>(msgs, inf, tut, tutStep)
    },
    combine(
      liveLocationFlow,
      isLocatingFlow,
      locationErrorFlow,
      container.audioController.isSpeaking,
      happyPulseFlow,
      listeningFlow,
    ) { arr ->
      arr
    },
  ) { chatArr, envArr ->
    @Suppress("UNCHECKED_CAST")
    val messages = chatArr[0] as List<AiChatMessage>
    val infState = chatArr[1] as AiInferenceState
    val tutState = chatArr[2] as AiInferenceState
    val tutStep = chatArr[3] as Int

    val loc = envArr[0] as LiveLocationContext?
    val locating = envArr[1] as Boolean
    val locErr = envArr[2] as String?
    val speaking = envArr[3] as Boolean
    val happy = envArr[4] as Boolean
    val listening = envArr[5] as Boolean

    val mood = when {
      speaking -> RobotMood.SPEAKING
      infState is AiInferenceState.Loading ||
        infState is AiInferenceState.Streaming ||
        tutState is AiInferenceState.Loading ||
        tutState is AiInferenceState.Streaming ||
        locating -> RobotMood.THINKING
      listening -> RobotMood.LISTENING
      infState is AiInferenceState.Error -> RobotMood.ERROR
      happy -> RobotMood.HAPPY
      else -> RobotMood.IDLE
    }

    AiAgentUiState(
      messages = messages,
      inferenceState = infState,
      tutorialState = tutState,
      tutorialExplainedStep = tutStep,
      liveLocation = loc,
      isLocating = locating,
      locationError = locErr,
      isSpeaking = speaking,
      mood = mood,
      hasGreetingPlayed = hasPlayedGreeting,
    )
  }.stateIn(viewModelScope, SharingStarted.Eagerly, AiAgentUiState())

  fun onScreenOpened(soundFxEnabled: Boolean) {
    if (!hasPlayedGreeting) {
      hasPlayedGreeting = true
      container.audioController.playGreetingChime(soundFxEnabled)
    }
  }

  fun onRobotTapped(soundFxEnabled: Boolean, voiceEnabled: Boolean) {
    happyPulseFlow.value = true
    container.audioController.playTapChirp(soundFxEnabled)
    if (container.audioController.isSpeaking.value) {
      container.audioController.stopSpeaking()
    } else if (voiceEnabled) {
      val loc = liveLocationFlow.value?.summaryText
      val line = if (!loc.isNullOrBlank()) {
        "Beep boop! Ready to help you scan and earn near $loc."
      } else {
        "Beep boop! Ask me what to scan or tap Refresh Location for area tips."
      }
      container.audioController.speak(line, true)
    }
    viewModelScope.launch {
      kotlinx.coroutines.delay(900L)
      happyPulseFlow.value = false
    }
  }

  fun setVoiceListening(listening: Boolean, soundFxEnabled: Boolean) {
    listeningFlow.value = listening
    if (listening) {
      container.audioController.stopSpeaking()
      container.audioController.playThinkingBlip(soundFxEnabled)
    }
  }

  fun stopSpeaking() {
    container.audioController.stopSpeaking()
  }

  fun speakText(text: String, voiceEnabled: Boolean) {
    container.audioController.speak(text, voiceEnabled)
  }

  fun refreshLiveLocation(
    context: Context,
    soundFxEnabled: Boolean,
    onResolved: ((LiveLocationContext) -> Unit)? = null,
  ) {
    if (isLocatingFlow.value) return
    locationJob?.cancel()
    locationJob = viewModelScope.launch {
      isLocatingFlow.value = true
      locationErrorFlow.value = null
      val res = LiveLocationProvider.fetchCurrentLocation(context)
      isLocatingFlow.value = false
      res.onSuccess { ctx ->
        liveLocationFlow.value = ctx
        container.audioController.playTapChirp(soundFxEnabled)
        onResolved?.invoke(ctx)
      }.onFailure { err ->
        locationErrorFlow.value = err.message ?: "Unable to read current location."
      }
    }
  }

  fun sendMessage(
    promptText: String,
    mainUiState: MainUiState,
  ) {
    val clean = promptText.trim()
    if (clean.isEmpty()) return
    if (inferenceStateFlow.value is AiInferenceState.Loading || inferenceStateFlow.value is AiInferenceState.Streaming) {
      return
    }

    val prefs = mainUiState.preferences
    container.audioController.stopSpeaking()
    container.audioController.playThinkingBlip(prefs.aiSoundEffectsEnabled)

    chatJob?.cancel()
    chatJob = viewModelScope.launch {
      inferenceStateFlow.value = AiInferenceState.Loading
      try {
        val reply = container.aiAgentRepository.sendChatMessageStreaming(
          userId = mainUiState.firebaseUser?.uid,
          userMessageText = clean,
          existingHistory = uiState.value.messages,
          sessionContext = buildSessionContext(mainUiState, liveLocationFlow.value),
          onStreamingChunk = { partial ->
            inferenceStateFlow.value = AiInferenceState.Streaming(partial)
          },
        )
        inferenceStateFlow.value = AiInferenceState.Success(reply.text)
        container.audioController.playSuccessChime(prefs.aiSoundEffectsEnabled)
        if (prefs.aiVoiceEnabled) {
          container.audioController.speak(reply.text, true)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI chat timed out after fallback", e)
        inferenceStateFlow.value = AiInferenceState.Error("Request timed out. Please try again.")
      } catch (e: CancellationException) {
        inferenceStateFlow.value = AiInferenceState.Idle
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "AI chat failed", e)
        inferenceStateFlow.value = AiInferenceState.Error(
          e.localizedMessage ?: "Unable to reach AI companion right now.",
        )
      }
    }
  }

  fun requestLocationSuggestions(
    context: Context,
    mainUiState: MainUiState,
  ) {
    val prefs = mainUiState.preferences
    if (!prefs.liveLocationEnabled || !LiveLocationProvider.hasLocationPermission(context)) {
      locationErrorFlow.value = "Enable Live Location and grant permission to get nearby tips."
      return
    }
    refreshLiveLocation(context, prefs.aiSoundEffectsEnabled) { ctx ->
      sendMessage(
        promptText = "I am currently around ${ctx.summaryText}. Suggest realistic products, barcodes, QR promos, or local shopping tips worth checking right here on my trip.",
        mainUiState = mainUiState,
      )
    }
  }

  fun explainTutorialStep(
    stepIndex: Int,
    title: String,
    summary: String,
    bullets: List<String>,
    languageCode: String,
    voiceEnabled: Boolean,
    soundFxEnabled: Boolean,
  ) {
    tutorialJob?.cancel()
    tutorialStepFlow.value = stepIndex
    container.audioController.stopSpeaking()
    container.audioController.playThinkingBlip(soundFxEnabled)

    tutorialJob = viewModelScope.launch {
      tutorialStateFlow.value = AiInferenceState.Loading
      try {
        val text = container.aiAgentRepository.explainTutorialStepStreaming(
          stepNumber = stepIndex + 1,
          stepTitle = title,
          stepSummary = summary,
          bullets = bullets,
          languageCode = languageCode,
          onStreamingChunk = { partial ->
            tutorialStateFlow.value = AiInferenceState.Streaming(partial)
          },
        )
        tutorialStateFlow.value = AiInferenceState.Success(text)
        container.audioController.playSuccessChime(soundFxEnabled)
        if (voiceEnabled) {
          container.audioController.speak(text, true)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Tutorial AI explainer timed out", e)
        tutorialStateFlow.value = AiInferenceState.Error("AI guide timed out. Please try again.")
      } catch (e: CancellationException) {
        tutorialStateFlow.value = AiInferenceState.Idle
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Tutorial AI explainer failed", e)
        tutorialStateFlow.value = AiInferenceState.Error(
          e.localizedMessage ?: "AI guide unavailable right now.",
        )
      }
    }
  }

  fun clearError() {
    if (inferenceStateFlow.value is AiInferenceState.Error) {
      inferenceStateFlow.value = AiInferenceState.Idle
    }
  }

  fun clearHistory(userId: String?, soundFxEnabled: Boolean) {
    container.audioController.stopSpeaking()
    container.audioController.playTapChirp(soundFxEnabled)
    viewModelScope.launch {
      runCatching {
        container.aiAgentRepository.clearHistory(userId)
      }.onFailure { err ->
        Log.w(TAG, "Clear history failed: ${err.message}")
      }
      inferenceStateFlow.value = AiInferenceState.Idle
    }
  }

  private fun buildSessionContext(
    mainUiState: MainUiState,
    location: LiveLocationContext?,
  ): AgentSessionContext = AgentSessionContext(
    countryCode = mainUiState.preferences.countryCode,
    currencyCode = mainUiState.userProfile?.currencyCode ?: "USD",
    availableUsdMicros = mainUiState.earningsWallet.availableMicros,
    availablePoints = mainUiState.wallet.availablePoints,
    recentScanCount = mainUiState.recentScans.size,
    recentProductNames = mainUiState.recentScans.map { it.productName }.filter { it.isNotBlank() }.take(5),
    liveLocation = if (mainUiState.preferences.liveLocationEnabled) location else null,
  )

  companion object {
    fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T = AiAgentViewModel(container) as T
    }
  }
}
