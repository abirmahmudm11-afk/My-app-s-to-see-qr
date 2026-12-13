package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedButton
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.RobotCompanionAvatar
import com.example.ui.components.atmosphericBackdrop
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.TabularDataStyle
import com.example.ui.viewmodel.AiAgentUiState
import com.example.ui.viewmodel.AiInferenceState
import com.example.ui.viewmodel.RobotMood
import kotlinx.coroutines.delay

private data class TutorialStepContent(
  val badge: String,
  val shortLabel: String,
  val title: String,
  val summary: String,
  val icon: ImageVector,
  val bullets: List<String>,
  val proTip: String,
  val actionLabel: String?,
  val targetRoute: String?,
)

@Composable
fun TutorialScreen(
  reducedMotion: Boolean,
  onBack: () -> Unit,
  onComplete: () -> Unit,
  onLaunchRoute: (String) -> Unit,
  aiState: AiAgentUiState = AiAgentUiState(),
  aiVoiceEnabled: Boolean = true,
  languageCode: String = "en",
  onExplainStep: (stepIndex: Int, title: String, summary: String, bullets: List<String>) -> Unit = { _, _, _, _ -> },
  onStopSpeaking: () -> Unit = {},
  onOpenAiAgent: () -> Unit = {},
) {
  val extended = LocalExtendedColors.current
  DisposableEffect(Unit) {
    onDispose {
      onStopSpeaking()
    }
  }
  val steps = remember {
    listOf(
      TutorialStepContent(
        badge = "STEP 1 · SCANNER",
        shortLabel = "Scan",
        title = "Scan Any Product Barcode or QR",
        summary = "Open the Scan tab and align any retail barcode or QR code inside the glowing viewfinder frame.",
        icon = Icons.Rounded.QrCodeScanner,
        bullets = listOf(
          "Supports 13 formats including EAN-13, UPC-A, Code 128, and QR codes.",
          "Tap Flash in dim aisles or Photo to pick a saved label image.",
          "If a label is torn, tap Manual GTIN to type the digits directly.",
        ),
        proTip = "Hold your phone 15–20 cm from the label so the animated laser beam locks cleanly.",
        actionLabel = "Try Live Scanner",
        targetRoute = Routes.SCAN,
      ),
      TutorialStepContent(
        badge = "STEP 2 · CATALOG & SCAN HISTORY",
        shortLabel = "History",
        title = "Instant Info & Offline Scan History",
        summary = "Every scan looks up verified brand data, nutrition grade, and local prices—and saves automatically on your device.",
        icon = Icons.Rounded.History,
        bullets = listOf(
          "Nutrition & ingredients load automatically from Open Food Facts.",
          "Every scanned barcode & QR result stays saved offline on your device.",
          "Search, filter by Matched or QR, or tap Re-scan anytime in History.",
        ),
        proTip = "Switch your country & currency in Profile to compare local store prices accurately.",
        actionLabel = "View Scan History",
        targetRoute = Routes.SCAN_HISTORY,
      ),
      TutorialStepContent(
        badge = "STEP 3 · REWARDED ADS",
        shortLabel = "Earn 10%",
        title = "Unlock 10% USD Share on Ads",
        summary = "After scanning a code, watch a short rewarded video ad to earn an exact 10% share of the ad value in USD.",
        icon = Icons.Rounded.PlayCircle,
        bullets = listOf(
          "Tap 'Watch Ad & Earn 10% USD' inside the scan result sheet or Earnings tab.",
          "Wait until the rewarded video finishes so your USD credit posts securely.",
          "Guest scans stay on-device, while Google Sign-In syncs your USD wallet to the cloud.",
        ),
        proTip = "Never close a rewarded ad early—only completed impressions credit the 10% USD share.",
        actionLabel = "Open Earnings Wallet",
        targetRoute = Routes.EARNINGS,
      ),
      TutorialStepContent(
        badge = "STEP 4 · RECEIPTS & QUESTS",
        shortLabel = "Receipts",
        title = "Earn Points with Verified Receipts",
        summary = "Join featured brand missions in Home or Rewards and submit purchase receipts to collect bonus Points (PTS).",
        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
        bullets = listOf(
          "Pick an active retail campaign and tap Submit Receipt.",
          "Each receipt generates a unique SHA-256 verification hash to prevent duplicates.",
          "Redeem approved Points (PTS) for digital vouchers in the Rewards tab.",
        ),
        proTip = "Enter the store name, purchase date, and receipt total accurately for fast approval.",
        actionLabel = "Browse Rewards",
        targetRoute = Routes.REWARDS,
      ),
      TutorialStepContent(
        badge = "STEP 5 · WITHDRAWAL",
        shortLabel = "Withdraw",
        title = "Cash Out via Binance USDT (BEP-20)",
        summary = "Once your USD Earnings balance reaches $1.00 USD, request a USDT payout directly to your BEP-20 address.",
        icon = Icons.Rounded.AccountBalanceWallet,
        bullets = listOf(
          "Sign in with Google from Home or Profile to protect your payout ledger.",
          "Enter a valid 0x... Binance Smart Chain (BEP-20) USDT wallet address.",
          "Track live payout status (Pending, Approved, Paid) inside your Earnings ledger.",
        ),
        proTip = "Double-check that your Binance deposit network is BEP-20 (BSC) before submitting.",
        actionLabel = "Open Earnings & Cashout",
        targetRoute = Routes.EARNINGS,
      ),
    )
  }

  var currentIndex by rememberSaveable { mutableIntStateOf(0) }
  var autoTourPlaying by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(autoTourPlaying, currentIndex, reducedMotion) {
    if (autoTourPlaying && !reducedMotion) {
      delay(5_500L)
      if (currentIndex < steps.lastIndex) {
        currentIndex += 1
      } else {
        autoTourPlaying = false
      }
    }
  }

  val activeStep = steps[currentIndex]
  val progress by animateFloatAsState(
    targetValue = (currentIndex + 1).toFloat() / steps.size.toFloat(),
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240, easing = FastOutSlowInEasing),
    label = "tutorialProgress",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize()
        .padding(16.dp)
        .testTag("tutorial_screen"),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Navigation & Progress Header
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
          ) {
            AnimatedIconButton(
              onClick = onBack,
              modifier = Modifier.testTag("tutorial_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column {
              Text(
                text = "New User Tutorial",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Step ${currentIndex + 1} of ${steps.size}",
                style = TabularDataStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("tutorial_step_counter"),
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (!reducedMotion) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (autoTourPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { autoTourPlaying = !autoTourPlaying }
                  .testTag("tutorial_auto_tour_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = if (autoTourPlaying) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                    contentDescription = if (autoTourPlaying) "Pause auto tour" else "Start auto tour",
                    tint = if (autoTourPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (autoTourPlaying) "Auto" else "Tour",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (autoTourPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            AnimatedTextButton(
              onClick = onComplete,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tutorial_skip_button"),
            ) {
              Text("Skip")
            }
          }
        }

        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        // Interactive Step Pill Strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          steps.forEachIndexed { idx, step ->
            val selected = idx == currentIndex
            val visited = idx < currentIndex
            Surface(
              modifier = Modifier
                .widthIn(min = 78.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  autoTourPlaying = false
                  currentIndex = idx
                }
                .testTag("tutorial_step_pill_$idx"),
              shape = RoundedCornerShape(10.dp),
              color = when {
                selected -> MaterialTheme.colorScheme.primary
                visited -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
              },
              border = BorderStroke(
                width = 1.dp,
                color = if (selected || visited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
              ),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "${idx + 1}. ${step.shortLabel}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  ),
                  color = when {
                    selected -> MaterialTheme.colorScheme.onPrimary
                    visited -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Main Scrollable Step Content Card
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 12.dp),
      ) {
        AnimatedContent(
          targetState = activeStep,
          transitionSpec = {
            val dur = if (reducedMotion) 0 else 180
            fadeIn(tween(dur)) togetherWith fadeOut(tween(dur / 2))
          },
          label = "tutorialStepCard",
        ) { step ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tutorial_step_card"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                  modifier = Modifier.size(54.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = step.icon,
                      contentDescription = step.title,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(28.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = step.badge,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                  Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.testTag("tutorial_step_title"),
                  )
                }
              }

              Text(
                text = step.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  text = "How it works",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                step.bullets.forEach { bullet ->
                  Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp),
                    )
                    Text(
                      text = bullet,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }

              // Pro Tip Callout
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = extended.heroChipBg,
                border = BorderStroke(1.dp, extended.heroChipBorder),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.Top,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(28.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Pro Tip",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = step.proTip,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              // Interactive ScanBot AI Tutor Card
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("tutorial_ai_tutor_card"),
              ) {
                val isCurrentStepExplained = aiState.tutorialExplainedStep == currentIndex
                val isTutorialLoading = isCurrentStepExplained && aiState.tutorialState is AiInferenceState.Loading
                val tutorialStreaming = if (isCurrentStepExplained) {
                  (aiState.tutorialState as? AiInferenceState.Streaming)?.text
                } else {
                  null
                }
                val tutorialSuccess = if (isCurrentStepExplained) {
                  (aiState.tutorialState as? AiInferenceState.Success)?.text
                } else {
                  null
                }
                val tutorialError = if (isCurrentStepExplained) {
                  (aiState.tutorialState as? AiInferenceState.Error)?.message
                } else {
                  null
                }
                val botMood = when {
                  aiState.isSpeaking -> RobotMood.SPEAKING
                  isTutorialLoading || tutorialStreaming != null -> RobotMood.THINKING
                  tutorialError != null -> RobotMood.ERROR
                  tutorialSuccess != null -> RobotMood.HAPPY
                  else -> RobotMood.IDLE
                }

                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    RobotCompanionAvatar(
                      mood = botMood,
                      size = 62.dp,
                      testTagName = "tutorial_robot_avatar",
                    )
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Text(
                        text = "ScanBot AI Guide",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        text = if (aiVoiceEnabled) {
                          "Tap Explain Step to hear & read a smart walkthrough."
                        } else {
                          "Tap Explain Step for an instant AI summary."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }

                  val explanationBody = tutorialStreaming ?: tutorialSuccess
                  if (isTutorialLoading) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutorial_ai_explanation_box"),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      Text(
                        text = "Preparing step explanation in ${if (languageCode.startsWith("bn", ignoreCase = true)) "বাংলা" else "English"}…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  } else if (!explanationBody.isNullOrBlank()) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.surface,
                      border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                      modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("tutorial_ai_explanation_box"),
                    ) {
                      Text(
                        text = explanationBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                      )
                    }
                  } else if (!tutorialError.isNullOrBlank()) {
                    Text(
                      text = tutorialError,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.error,
                      modifier = Modifier.testTag("tutorial_ai_explanation_box"),
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (aiState.isSpeaking) {
                      AnimatedOutlinedButton(
                        onClick = onStopSpeaking,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                          .weight(1f)
                          .height(48.dp)
                          .testTag("tutorial_ai_stop_button"),
                      ) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                      }
                    } else {
                      AnimatedButton(
                        onClick = {
                          autoTourPlaying = false
                          onExplainStep(currentIndex, step.title, step.summary, step.bullets)
                        },
                        enabled = !isTutorialLoading && tutorialStreaming == null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                          .weight(1f)
                          .height(48.dp)
                          .testTag("tutorial_ai_explain_button"),
                      ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Explain Step", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                      }
                    }

                    AnimatedOutlinedButton(
                      onClick = {
                        onStopSpeaking()
                        onOpenAiAgent()
                      },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tutorial_open_ai_agent_button"),
                    ) {
                      Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Ask ScanBot", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }

              if (step.actionLabel != null && step.targetRoute != null) {
                AnimatedOutlinedButton(
                  onClick = { onLaunchRoute(step.targetRoute) },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("tutorial_try_action_button"),
                ) {
                  Icon(step.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(step.actionLabel)
                }
              }
            }
          }
        }
      }

      // Bottom Previous / Next / Finish Controls
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AnimatedOutlinedButton(
          onClick = {
            autoTourPlaying = false
            if (currentIndex > 0) currentIndex -= 1
          },
          enabled = currentIndex > 0,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("tutorial_prev_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Previous", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }

        val isLastStep = currentIndex == steps.lastIndex
        AnimatedButton(
          onClick = {
            autoTourPlaying = false
            if (isLastStep) {
              onComplete()
            } else {
              currentIndex += 1
            }
          },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .weight(1.3f)
            .height(50.dp)
            .testTag("tutorial_next_button"),
        ) {
          Text(
            text = if (isLastStep) "Finish Tutorial" else "Next Step",
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = if (isLastStep) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
