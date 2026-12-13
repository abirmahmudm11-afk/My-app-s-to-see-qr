package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiChatMessage
import com.example.location.LiveLocationProvider
import com.example.ui.components.AnimatedButton
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.RobotCompanionAvatar
import com.example.ui.components.atmosphericBackdrop
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.AiAgentViewModel
import com.example.ui.viewmodel.AiInferenceState
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.RobotMood
import java.util.Locale

@Composable
fun AiAgentScreen(
  mainUiState: MainUiState,
  aiAgentViewModel: AiAgentViewModel,
  onToggleAiVoice: (Boolean) -> Unit,
  onToggleAiSoundEffects: (Boolean) -> Unit,
  onToggleLiveLocation: (Boolean) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val extended = LocalExtendedColors.current
  val aiState by aiAgentViewModel.uiState.collectAsStateWithLifecycle()
  val prefs = mainUiState.preferences

  var draftMessage by rememberSaveable { mutableStateOf("") }
  var showClearDialog by remember { mutableStateOf(false) }
  val listState = rememberLazyListState()

  val isBusy = aiState.inferenceState is AiInferenceState.Loading ||
    aiState.inferenceState is AiInferenceState.Streaming

  BackHandler {
    aiAgentViewModel.stopSpeaking()
    onBack()
  }

  DisposableEffect(Unit) {
    aiAgentViewModel.onScreenOpened(prefs.aiSoundEffectsEnabled)
    onDispose {
      aiAgentViewModel.stopSpeaking()
    }
  }

  LaunchedEffect(prefs.liveLocationEnabled) {
    if (prefs.liveLocationEnabled &&
      aiState.liveLocation == null &&
      LiveLocationProvider.hasLocationPermission(context)
    ) {
      aiAgentViewModel.refreshLiveLocation(context, prefs.aiSoundEffectsEnabled)
    }
  }

  val streamingText = (aiState.inferenceState as? AiInferenceState.Streaming)?.text
  LaunchedEffect(aiState.messages.size, streamingText) {
    val totalCount = aiState.messages.size + if (streamingText != null || aiState.inferenceState is AiInferenceState.Loading) 1 else 0
    if (totalCount > 0) {
      runCatching { listState.animateScrollToItem(totalCount - 1) }
    }
  }

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      onToggleLiveLocation(true)
      aiAgentViewModel.refreshLiveLocation(context, prefs.aiSoundEffectsEnabled)
    } else {
      onToggleLiveLocation(false)
      onShowMessage("Location permission is required for nearby travel & shopping suggestions.")
    }
  }

  val voiceInputLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    aiAgentViewModel.setVoiceListening(false, prefs.aiSoundEffectsEnabled)
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
        ?.trim()
      if (!spoken.isNullOrBlank()) {
        aiAgentViewModel.sendMessage(spoken, mainUiState)
      }
    }
  }

  val startVoiceRecognition: () -> Unit = {
    val langTag = if (prefs.languageCode.startsWith("bn", ignoreCase = true)) "bn-BD" else Locale.getDefault().toLanguageTag()
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
      putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to ScanBot…")
    }
    aiAgentViewModel.setVoiceListening(true, prefs.aiSoundEffectsEnabled)
    runCatching {
      voiceInputLauncher.launch(intent)
    }.onFailure {
      aiAgentViewModel.setVoiceListening(false, prefs.aiSoundEffectsEnabled)
      onShowMessage("Speech recognition is unavailable on this device. Type your message below.")
    }
  }

  val requestLocationWithPermission: (askSuggestionsAfter: Boolean) -> Unit = { askSuggestionsAfter ->
    if (LiveLocationProvider.hasLocationPermission(context)) {
      if (!prefs.liveLocationEnabled) onToggleLiveLocation(true)
      if (askSuggestionsAfter) {
        aiAgentViewModel.requestLocationSuggestions(context, mainUiState)
      } else {
        aiAgentViewModel.refreshLiveLocation(context, prefs.aiSoundEffectsEnabled)
      }
    } else {
      locationPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.ACCESS_FINE_LOCATION,
        ),
      )
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop()
      .testTag("ai_agent_screen"),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize()
        .imePadding(),
    ) {
      // Top Navigation & Clear Action Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          AnimatedIconButton(
            onClick = {
              aiAgentViewModel.stopSpeaking()
              onBack()
            },
            modifier = Modifier.testTag("ai_agent_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ScanBot AI Companion",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = when (aiState.mood) {
                RobotMood.SPEAKING -> "Speaking aloud…"
                RobotMood.THINKING -> "Thinking with Gemini AI…"
                RobotMood.LISTENING -> "Listening to your voice…"
                RobotMood.ERROR -> "Check connection & retry"
                RobotMood.HAPPY -> "Ready · Happy to help!"
                RobotMood.IDLE -> if (mainUiState.firebaseUser != null) "Synced to Cloud" else "Saved on device"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (aiState.messages.isNotEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            AnimatedIconButton(
              onClick = { showClearDialog = true },
              modifier = Modifier.testTag("ai_agent_clear_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = "Clear AI Chat History",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      // Animated Blue Robot Stage & Voice/Location Controls
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, extended.heroBorderBrush),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(extended.heroBrush)
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            RobotCompanionAvatar(
              mood = aiState.mood,
              size = 92.dp,
              onClick = {
                aiAgentViewModel.onRobotTapped(
                  soundFxEnabled = prefs.aiSoundEffectsEnabled,
                  voiceEnabled = prefs.aiVoiceEnabled,
                )
              },
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  color = extended.heroBadgeBg,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Text(
                    text = "TAP BOT TO GREET",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = extended.heroBadgeText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
              Text(
                text = aiState.liveLocation?.summaryText?.let { "Near $it" }
                  ?: "Ask about barcodes, nearby shopping, travel tips, or 10% USD earnings.",
                style = MaterialTheme.typography.bodySmall,
                color = extended.heroPrimaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (aiState.isSpeaking) {
                AnimatedOutlinedButton(
                  onClick = { aiAgentViewModel.stopSpeaking() },
                  shape = RoundedCornerShape(999.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier
                    .height(36.dp)
                    .testTag("ai_stop_speaking_button"),
                ) {
                  Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Stop Talking", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = prefs.aiVoiceEnabled,
              onClick = { onToggleAiVoice(!prefs.aiVoiceEnabled) },
              leadingIcon = {
                Icon(
                  imageVector = if (prefs.aiVoiceEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(if (prefs.aiVoiceEnabled) "Voice On" else "Voice Muted") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("ai_voice_toggle_chip"),
            )

            FilterChip(
              selected = prefs.aiSoundEffectsEnabled,
              onClick = { onToggleAiSoundEffects(!prefs.aiSoundEffectsEnabled) },
              leadingIcon = {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(if (prefs.aiSoundEffectsEnabled) "Chimes On" else "Chimes Off") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.secondary,
              ),
              modifier = Modifier.testTag("ai_fx_toggle_chip"),
            )

            FilterChip(
              selected = prefs.liveLocationEnabled,
              onClick = {
                if (prefs.liveLocationEnabled) {
                  onToggleLiveLocation(false)
                } else {
                  requestLocationWithPermission(false)
                }
              },
              leadingIcon = {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(if (prefs.liveLocationEnabled) "Live Location On" else "Live Location") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("ai_location_toggle_chip"),
            )

            FilterChip(
              selected = false,
              enabled = !isBusy && !aiState.isLocating,
              onClick = { requestLocationWithPermission(true) },
              leadingIcon = {
                if (aiState.isLocating) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                }
              },
              label = { Text(if (aiState.isLocating) "Locating…" else "Nearby Tips") },
              modifier = Modifier.testTag("ai_nearby_tips_button"),
            )
          }

          AnimatedVisibility(visible = !aiState.locationError.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Rounded.MyLocation,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = aiState.locationError.orEmpty(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = aiState.inferenceState is AiInferenceState.Error) {
        val errText = (aiState.inferenceState as? AiInferenceState.Error)?.message.orEmpty()
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("ai_error_banner"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = errText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            AnimatedTextButton(onClick = { aiAgentViewModel.clearError() }) {
              Text("Dismiss", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }

      // Chat Transcript & Empty Onboarding Prompts
      LazyColumn(
        state = listState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .testTag("ai_chat_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (aiState.messages.isEmpty() && !isBusy) {
          item {
            AiEmptyWelcomeCard(
              enabled = !isBusy,
              onSelectPrompt = { prompt ->
                aiAgentViewModel.sendMessage(prompt, mainUiState)
              },
              onRequestNearby = { requestLocationWithPermission(true) },
            )
          }
        } else {
          items(aiState.messages, key = { it.id }) { msg ->
            ChatBubbleItem(
              message = msg,
              onSpeak = {
                aiAgentViewModel.speakText(msg.text, voiceEnabled = true)
              },
            )
          }

          if (aiState.inferenceState is AiInferenceState.Loading) {
            item(key = "streaming_loading") {
              StreamingRobotBubble(text = null)
            }
          } else if (streamingText != null) {
            item(key = "streaming_partial") {
              StreamingRobotBubble(text = streamingText)
            }
          }
        }
      }

      // Quick Prompt Strip when conversation already started
      if (aiState.messages.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            "What to scan here?",
            "10% ad earnings tips",
            "How to withdraw USDT?",
          ).forEach { quick ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .minimumInteractiveComponentSize(),
              onClick = {
                if (!isBusy) aiAgentViewModel.sendMessage(quick, mainUiState)
              },
            ) {
              Text(
                text = quick,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
      }

      // Bottom Message & Voice Composer
      Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = if (aiState.mood == RobotMood.LISTENING) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.primaryContainer
            },
            shape = CircleShape,
          ) {
            AnimatedIconButton(
              onClick = startVoiceRecognition,
              enabled = !isBusy,
              modifier = Modifier.testTag("ai_mic_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Voice input",
                tint = if (aiState.mood == RobotMood.LISTENING) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.primary
                },
              )
            }
          }

          OutlinedTextField(
            value = draftMessage,
            onValueChange = { draftMessage = it },
            placeholder = { Text("Ask ScanBot in English or বাংলা…") },
            singleLine = false,
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
              onSend = {
                val text = draftMessage.trim()
                if (text.isNotEmpty() && !isBusy) {
                  draftMessage = ""
                  aiAgentViewModel.sendMessage(text, mainUiState)
                }
              },
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("ai_chat_input"),
          )

          AnimatedButton(
            onClick = {
              val text = draftMessage.trim()
              if (text.isNotEmpty()) {
                draftMessage = ""
                aiAgentViewModel.sendMessage(text, mainUiState)
              }
            },
            enabled = draftMessage.trim().isNotEmpty() && !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier
              .height(52.dp)
              .testTag("ai_send_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Send message",
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text("Clear AI Chat History?") },
      text = {
        Text(
          if (mainUiState.firebaseUser != null) {
            "This removes your saved ScanBot conversation history from this device and your cloud account."
          } else {
            "This removes your saved ScanBot conversation history from this device."
          },
        )
      },
      confirmButton = {
        AnimatedButton(
          onClick = {
            showClearDialog = false
            aiAgentViewModel.clearHistory(mainUiState.firebaseUser?.uid, prefs.aiSoundEffectsEnabled)
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("ai_clear_confirm_button"),
        ) {
          Text("Clear History")
        }
      },
      dismissButton = {
        AnimatedTextButton(onClick = { showClearDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun AiEmptyWelcomeCard(
  enabled: Boolean,
  onSelectPrompt: (String) -> Unit,
  onRequestNearby: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ai_empty_welcome_card"),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "Hi! I'm ScanBot, your AI travel & shopping guide",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      }
      Text(
        text = "Speak or type to get smart ideas on what products to scan, how to maximize 10% USD ad earnings, or turn on Live Location when visiting new places.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val prompts = listOf(
          "I just went out—what barcodes or QR codes should I scan?",
          "How do I earn 10% USD from ads & cash out USDT?",
          "আজ বাইরে ঘুরতে বের হয়েছি, কোন জিনিসগুলো স্ক্যান করলে ভালো হবে?",
        )
        prompts.forEachIndexed { idx, prompt ->
          AnimatedOutlinedButton(
            onClick = { onSelectPrompt(prompt) },
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_suggestion_prompt_$idx"),
          ) {
            Text(
              text = prompt,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
          }
        }
        AnimatedButton(
          onClick = onRequestNearby,
          enabled = enabled,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_empty_nearby_button"),
        ) {
          Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Suggest What to Scan at My Live Location")
        }
      }
    }
  }
}

@Composable
private fun ChatBubbleItem(
  message: AiChatMessage,
  onSpeak: () -> Unit,
) {
  val isUser = message.role == "user"
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isUser) 18.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 18.dp,
      ),
      color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
      border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.widthIn(max = 520.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (!isUser) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              RobotCompanionAvatar(
                mood = RobotMood.IDLE,
                size = 24.dp,
                testTagName = "chat_msg_robot_icon_${message.id}",
              )
              Text(
                text = "ScanBot",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            AnimatedIconButton(
              onClick = onSpeak,
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Speak reply aloud",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        Text(
          text = message.text,
          style = MaterialTheme.typography.bodyMedium,
          color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!message.locationSummary.isNullOrBlank()) {
            Text(
              text = "📍 ${message.locationSummary}",
              style = MaterialTheme.typography.labelSmall,
              color = if (isUser) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
              } else {
                MaterialTheme.colorScheme.secondary
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
          }
          Text(
            text = formatTimestamp(message.timestamp, message.localTimestampMs),
            style = MaterialTheme.typography.labelSmall,
            color = if (isUser) {
              MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }
    }
  }
}

@Composable
private fun StreamingRobotBubble(text: String?) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.Start,
  ) {
    Surface(
      shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
      modifier = Modifier
        .widthIn(max = 520.dp)
        .testTag("ai_streaming_bubble"),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RobotCompanionAvatar(
            mood = RobotMood.THINKING,
            size = 24.dp,
            testTagName = "streaming_robot_icon",
          )
          Text(
            text = if (text.isNullOrBlank()) "ScanBot is thinking…" else "ScanBot",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
        }
        if (!text.isNullOrBlank()) {
          Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
