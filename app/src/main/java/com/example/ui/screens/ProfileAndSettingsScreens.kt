package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ScanContext
import com.example.data.model.ScanRecord
import com.example.domain.MarketConfig
import com.example.location.LiveLocationProvider
import com.example.notifications.DailyReminderScheduler
import com.example.ui.components.AnimatedButton
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.MotionStaggeredEntrance
import com.example.ui.components.RobotCompanionAvatar
import com.example.ui.components.SlidingSegmentedPillBar
import com.example.ui.components.VerificationLabel
import com.example.ui.components.atmosphericBackdrop
import com.example.ui.components.bounceClickable
import com.example.ui.components.formatDetailedTimestamp
import com.example.ui.components.formatTimestamp
import com.example.ui.components.sharedProductBounds
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.TabularDataStyle
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.RobotMood
import com.example.workers.BackgroundSyncStatusStore
import com.example.workers.BackgroundWorkScheduler
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  uiState: MainUiState,
  onOpenScanHistory: () -> Unit,
  onOpenQrGenerator: () -> Unit = {},
  onOpenReferrals: () -> Unit = {},
  onOpenNotifications: () -> Unit,
  onOpenCountryLanguage: () -> Unit,
  onOpenPrivacy: () -> Unit,
  onOpenTerms: () -> Unit,
  onOpenHelp: () -> Unit,
  onOpenTutorial: () -> Unit = {},
  onOpenAiAgent: () -> Unit = {},
  onOpenAbout: () -> Unit = {},
  onOpenAdmin: () -> Unit,
  onToggleDarkTheme: (Boolean) -> Unit,
  onToggleReducedMotion: (Boolean) -> Unit,
  onToggleAutoOpenQrUrls: (Boolean) -> Unit = {},
  onToggleScanBeep: (Boolean) -> Unit = {},
  onToggleAiVoice: (Boolean) -> Unit = {},
  onToggleAiSoundEffects: (Boolean) -> Unit = {},
  onToggleLiveLocation: (Boolean) -> Unit = {},
  onToggleDailyReminder: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
  onSendReminderNow: () -> Unit = {},
  onShowMessage: (String) -> Unit = {},
  onSignIn: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val market = MarketConfig.findByCountry(uiState.preferences.countryCode)
  val extended = LocalExtendedColors.current
  val user = uiState.firebaseUser
  val displayName = user?.displayName?.takeIf { it.isNotBlank() }
    ?: user?.email?.substringBefore("@")
    ?: "Guest Shopper"
  val initials = displayName.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("").ifEmpty { "G" }

  var showReminderTimePicker by remember { mutableStateOf(false) }
  val reminderHour = uiState.preferences.dailyReminderHour
  val reminderMinute = uiState.preferences.dailyReminderMinute
  val backgroundSyncSnapshot by BackgroundSyncStatusStore.snapshotFlow.collectAsStateWithLifecycle()

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      onToggleDailyReminder(true, reminderHour, reminderMinute)
    } else {
      onShowMessage("Notification permission is needed for daily scan reminders.")
    }
  }

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      onToggleLiveLocation(true)
    } else {
      onToggleLiveLocation(false)
      onShowMessage("Location permission is needed for nearby travel & scanning suggestions.")
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize()
        .imePadding(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text("Profile & Settings", style = MaterialTheme.typography.displayMedium)
      }

      // Account Identity Deck
      item {
        MotionStaggeredEntrance(index = 0) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, extended.heroBorderBrush),
          ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(extended.heroBrush)
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                modifier = Modifier.size(54.dp),
                shape = CircleShape,
                color = extended.heroBadgeBg,
                border = BorderStroke(1.5.dp, extended.heroPositiveAccent),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = initials,
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.heroBadgeText,
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.titleLarge,
                  color = extended.heroPrimaryText,
                )
                Text(
                  text = user?.email ?: "Local guest mode · on-device storage",
                  style = MaterialTheme.typography.bodySmall,
                  color = extended.heroSecondaryText,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ProfileStatCell("${uiState.wallet.availablePoints} PTS", "Balance", extended.heroPositiveAccent, Modifier.weight(1f))
              ProfileStatCell("${uiState.recentScans.size}", "Scans", extended.bentoWalletAccent, Modifier.weight(1f))
              ProfileStatCell(market.countryCode, market.currencyCode, extended.heroPrimaryText, Modifier.weight(1f))
            }

            if (user == null) {
              AnimatedButton(
                onClick = onSignIn,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("profile_sign_in_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = extended.heroCtaBg, contentColor = extended.heroCtaFg),
              ) {
                Text("Continue with Google", fontWeight = FontWeight.Bold)
              }
            } else {
              AnimatedOutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("profile_sign_out_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, extended.heroSecondaryBtnBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = extended.heroSecondaryBtnBg,
                  contentColor = extended.heroSecondaryBtnFg,
                ),
              ) {
                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = extended.heroSecondaryBtnFg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = extended.heroSecondaryBtnFg)
              }
            }
          }
        }
        }
      }

      if (uiState.adminRole != null) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .bounceClickable(onClick = onOpenAdmin),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          ) {
            SettingsRowItem(
              icon = Icons.Rounded.AdminPanelSettings,
              title = "Admin Control Center (${uiState.adminRole.roleName})",
              subtitle = "Users (${uiState.allUsers.size}) · Payouts (${uiState.allPayoutRequests.size}) · Receipts (${uiState.pendingReceipts.size})",
            )
          }
        }
      }

      // Grouped Settings: Activity & Region
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column {
            Box(modifier = Modifier.clickable(onClick = onOpenScanHistory)) {
              SettingsRowItem(
                icon = Icons.Rounded.History,
                title = "Scan History",
                subtitle = "${uiState.recentScans.size} on-device & cloud barcode records",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Box(
              modifier = Modifier
                .clickable(onClick = onOpenQrGenerator)
                .testTag("profile_qr_generator_row"),
            ) {
              SettingsRowItem(
                icon = Icons.Rounded.QrCode2,
                title = "QR Code Generator",
                subtitle = "Create and share scannable QR codes from text or URLs",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Box(
              modifier = Modifier
                .clickable(onClick = onOpenReferrals)
                .testTag("profile_referrals_row"),
            ) {
              val refSub = if (uiState.myReferralCode.isNotBlank()) {
                "Code ${uiState.myReferralCode} · Invite friends & earn +50 PTS each"
              } else {
                "Sign in with Google to get your invite code (+50 PTS each)"
              }
              SettingsRowItem(
                icon = Icons.Rounded.GroupAdd,
                title = "Refer Friends & Earn",
                subtitle = refSub,
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Box(modifier = Modifier.clickable(onClick = onOpenNotifications)) {
              SettingsRowItem(
                icon = Icons.Rounded.Notifications,
                title = "Notifications",
                subtitle = "${uiState.notifications.count { !it.read }} unread alerts",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Box(modifier = Modifier.clickable(onClick = onOpenCountryLanguage)) {
              SettingsRowItem(
                icon = Icons.Rounded.Language,
                title = "Country & Currency",
                subtitle = "${market.countryName} · ${market.currencyCode} (${market.languageLabel})",
              )
            }
          }
        }
      }

      // Grouped Settings: Display & Motion
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Dark Appearance", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = if (uiState.preferences.darkThemeEnabled) "Obsidian charcoal dark theme" else "Clean white light theme",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.darkThemeEnabled,
                onCheckedChange = onToggleDarkTheme,
                modifier = Modifier.testTag("profile_dark_theme_switch"),
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Reduce Motion", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Freezes scanner laser sweep and screen animations",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = uiState.preferences.reducedMotionEnabled,
                onCheckedChange = onToggleReducedMotion,
              )
            }
          }
        }
      }

      // Grouped Settings: ScanBot AI Companion, Voice & Live Location
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier.testTag("profile_ai_companion_card"),
        ) {
          Column {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAiAgent)
                .padding(horizontal = 14.dp, vertical = 13.dp)
                .testTag("profile_ai_agent_row"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              RobotCompanionAvatar(
                mood = RobotMood.IDLE,
                size = 44.dp,
                testTagName = "profile_robot_avatar",
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("ScanBot AI Companion", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Chat with your robot guide & view persistent AI history",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ScanBot AI",
                tint = MaterialTheme.colorScheme.primary,
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.Rounded.SmartToy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("AI Voice Replies", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "ScanBot speaks replies and tutorial explanations aloud",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.aiVoiceEnabled,
                onCheckedChange = onToggleAiVoice,
                modifier = Modifier.testTag("profile_ai_voice_switch"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Robot Sound Chimes", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "Play soft musical tones when ScanBot greets or replies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.aiSoundEffectsEnabled,
                onCheckedChange = onToggleAiSoundEffects,
                modifier = Modifier.testTag("profile_ai_fx_switch"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Live Location Area Tips", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "Share foreground city/area with ScanBot for travel scan ideas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.liveLocationEnabled,
                onCheckedChange = { enable ->
                  if (enable) {
                    if (LiveLocationProvider.hasLocationPermission(context)) {
                      onToggleLiveLocation(true)
                    } else {
                      locationPermissionLauncher.launch(
                        arrayOf(
                          Manifest.permission.ACCESS_COARSE_LOCATION,
                          Manifest.permission.ACCESS_FINE_LOCATION,
                        ),
                      )
                    }
                  } else {
                    onToggleLiveLocation(false)
                  }
                },
                modifier = Modifier.testTag("profile_live_location_switch"),
              )
            }
          }
        }
      }

      // Grouped Settings: Scanner & Daily Reminders
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          modifier = Modifier.testTag("profile_scanner_reminders_card"),
        ) {
          Column {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Scan Detection Beep", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "Play a subtle confirmation chime on barcode or QR detection",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.scanBeepEnabled,
                onCheckedChange = onToggleScanBeep,
                modifier = Modifier.testTag("profile_scan_beep_switch"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.Rounded.OpenInBrowser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Auto-Open Detected URLs", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "Automatically open scanned web QR links in your browser",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.autoOpenQrUrls,
                onCheckedChange = onToggleAutoOpenQrUrls,
                modifier = Modifier.testTag("profile_auto_open_url_switch"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                  Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Daily Scan Reminder", style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = if (uiState.preferences.dailyReminderEnabled) {
                      "Scheduled daily at ${DailyReminderScheduler.formatTimeLabel(reminderHour, reminderMinute)}"
                    } else {
                      "Get a daily nudge to scan products & keep your streak"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.preferences.dailyReminderEnabled,
                onCheckedChange = { enable ->
                  if (enable) {
                    if (
                      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                      !DailyReminderScheduler.hasNotificationPermission(context)
                    ) {
                      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      onToggleDailyReminder(true, reminderHour, reminderMinute)
                    }
                  } else {
                    onToggleDailyReminder(false, reminderHour, reminderMinute)
                  }
                },
                modifier = Modifier.testTag("profile_daily_reminder_switch"),
              )
            }

            AnimatedVisibility(visible = uiState.preferences.dailyReminderEnabled) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                val presets = remember {
                  listOf(
                    Triple(9, 0, "9:00 AM"),
                    Triple(13, 0, "1:00 PM"),
                    Triple(19, 0, "7:00 PM"),
                  )
                }
                val isPresetMatch = presets.any { it.first == reminderHour && it.second == reminderMinute }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  presets.forEach { (h, m, label) ->
                    val selected = reminderHour == h && reminderMinute == m
                    FilterChip(
                      selected = selected,
                      onClick = { onToggleDailyReminder(true, h, m) },
                      label = { Text(label) },
                      colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                      ),
                      modifier = Modifier.testTag("profile_reminder_preset_${h}_${m}"),
                    )
                  }
                  FilterChip(
                    selected = !isPresetMatch,
                    onClick = { showReminderTimePicker = true },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                    label = {
                      Text(
                        if (!isPresetMatch) {
                          "Custom (${DailyReminderScheduler.formatTimeLabel(reminderHour, reminderMinute)})"
                        } else {
                          "Custom Time"
                        },
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("profile_reminder_custom_time_chip"),
                  )
                }

                AnimatedOutlinedButton(
                  onClick = onSendReminderNow,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_test_reminder_button"),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Send Reminder Notification")
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !backgroundSyncSnapshot.isSyncing) {
                  val queued = BackgroundWorkScheduler.triggerImmediateSync(context)
                  onShowMessage(
                    if (queued) {
                      "Background catalog & reminder sync queued."
                    } else {
                      "Unable to queue background sync."
                    },
                  )
                }
                .padding(horizontal = 14.dp, vertical = 13.dp)
                .testTag("profile_background_sync_row"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                if (backgroundSyncSnapshot.isSyncing) {
                  CircularProgressIndicator(
                    modifier = Modifier.padding(8.dp).size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                } else {
                  Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Background Catalog & Reminder Sync", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = backgroundSyncSnapshot.formattedSummary(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = if (backgroundSyncSnapshot.isSyncing) "Syncing" else "Sync Now",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      // Grouped Settings: Legal & Support
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column {
            Box(modifier = Modifier.clickable(onClick = onOpenPrivacy)) {
              SettingsRowItem(
                icon = Icons.Rounded.PrivacyTip,
                title = "Privacy & Account Deletion",
                subtitle = "Marketing consent & deletion request flow",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Box(modifier = Modifier.clickable(onClick = onOpenTerms)) {
              SettingsRowItem(
                icon = Icons.Rounded.Description,
                title = "Terms & Attribution",
                subtitle = "Open Food Facts ODbL & point rules",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Box(
              modifier = Modifier
                .clickable(onClick = onOpenTutorial)
                .testTag("profile_tutorial_row"),
            ) {
              SettingsRowItem(
                icon = Icons.Rounded.School,
                title = "New User Tutorial",
                subtitle = "5-step interactive walkthrough for scanning & USDT payouts",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Box(modifier = Modifier.clickable(onClick = onOpenHelp)) {
              SettingsRowItem(
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                title = "Help & Scanner Guide",
                subtitle = "Supported formats & troubleshooting",
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Box(
              modifier = Modifier
                .clickable(onClick = onOpenAbout)
                .testTag("profile_about_row"),
            ) {
              SettingsRowItem(
                icon = Icons.Rounded.Info,
                title = "About Scan2Money",
                subtitle = "App version, privacy policy & support contact",
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }

  if (showReminderTimePicker) {
    val timePickerState = rememberTimePickerState(
      initialHour = reminderHour,
      initialMinute = reminderMinute,
      is24Hour = false,
    )
    AlertDialog(
      onDismissRequest = { showReminderTimePicker = false },
      title = { Text("Choose Daily Reminder Time") },
      text = {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          TimePicker(state = timePickerState)
        }
      },
      confirmButton = {
        AnimatedButton(
          onClick = {
            showReminderTimePicker = false
            onToggleDailyReminder(true, timePickerState.hour, timePickerState.minute)
          },
          modifier = Modifier.testTag("profile_reminder_time_confirm"),
        ) {
          Text("Save Time")
        }
      },
      dismissButton = {
        AnimatedTextButton(onClick = { showReminderTimePicker = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun ProfileStatCell(
  value: String,
  label: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val extended = LocalExtendedColors.current
  Surface(
    modifier = modifier,
    color = extended.heroChipBg,
    border = BorderStroke(0.75.dp, extended.heroChipBorder),
    shape = RoundedCornerShape(10.dp),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(
        text = value,
        style = TabularDataStyle.copy(fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = extended.heroSecondaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SettingsRowItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
      Icon(
        icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(8.dp).size(18.dp),
      )
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Icon(
      Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private enum class HistoryDateFilter(val label: String, val tagSuffix: String) {
  ALL("All Time", "all"),
  TODAY("Today", "today"),
  LAST_7_DAYS("Last 7 Days", "7d"),
  LAST_30_DAYS("Last 30 Days", "30d"),
  CUSTOM_DATE("Pick Date", "custom"),
}

private fun resolveScanTimestampMs(scan: ScanRecord): Long =
  scan.scannedAt?.toDate()?.time ?: scan.localTimestampMs

private fun startOfLocalDayMs(referenceMs: Long, daysBack: Int = 0): Long {
  val cal = Calendar.getInstance()
  cal.timeInMillis = referenceMs
  if (daysBack != 0) {
    cal.add(Calendar.DAY_OF_YEAR, -daysBack)
  }
  cal.set(Calendar.HOUR_OF_DAY, 0)
  cal.set(Calendar.MINUTE, 0)
  cal.set(Calendar.SECOND, 0)
  cal.set(Calendar.MILLISECOND, 0)
  return cal.timeInMillis
}

private fun isSameUtcDayAsLocalScan(utcDayMillis: Long, scanMillis: Long): Boolean {
  if (scanMillis <= 0L) return false
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcDayMillis
  }
  val localCal = Calendar.getInstance().apply {
    timeInMillis = scanMillis
  }
  return utcCal.get(Calendar.YEAR) == localCal.get(Calendar.YEAR) &&
    utcCal.get(Calendar.MONTH) == localCal.get(Calendar.MONTH) &&
    utcCal.get(Calendar.DAY_OF_MONTH) == localCal.get(Calendar.DAY_OF_MONTH)
}

private fun formatUtcDayLabel(utcDayMillis: Long): String {
  val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
  }
  return fmt.format(Date(utcDayMillis))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanHistoryScreen(
  uiState: MainUiState,
  isTopLevelTab: Boolean = false,
  onBack: () -> Unit,
  onOpenDiscover: () -> Unit = {},
  onOpenQrGenerator: () -> Unit = {},
  onOpenScanItem: (ScanRecord) -> Unit,
  onRescan: (ScanContext) -> Unit,
  onDeleteEntry: (Long) -> Unit,
  onClearAll: () -> Unit,
  onOpenScan: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf("All") }
  var selectedDateFilter by remember { mutableStateOf(HistoryDateFilter.ALL) }
  var customDateUtcMillis by remember { mutableStateOf<Long?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showClearDialog by remember { mutableStateOf(false) }

  val reducedMotion = uiState.preferences.reducedMotionEnabled
  val matchedCount = remember(uiState.recentScans) {
    uiState.recentScans.count { it.scanResult == "MATCHED" }
  }
  val qrCount = remember(uiState.recentScans) {
    uiState.recentScans.count {
      it.barcodeFormat.contains("QR", ignoreCase = true) || it.sourceProvider.startsWith("QR")
    }
  }
  val animatedTotalCount by animateIntAsState(
    targetValue = uiState.recentScans.size,
    animationSpec = tween(if (reducedMotion) 0 else 240, easing = FastOutSlowInEasing),
    label = "historyTotalCount",
  )
  val animatedMatchedCount by animateIntAsState(
    targetValue = matchedCount,
    animationSpec = tween(if (reducedMotion) 0 else 240, easing = FastOutSlowInEasing),
    label = "historyMatchedCount",
  )
  val animatedQrCount by animateIntAsState(
    targetValue = qrCount,
    animationSpec = tween(if (reducedMotion) 0 else 240, easing = FastOutSlowInEasing),
    label = "historyQrCount",
  )

  val filteredScans = remember(uiState.recentScans, query, selectedFilter, selectedDateFilter, customDateUtcMillis) {
    val q = query.trim().lowercase()
    val nowMs = System.currentTimeMillis()
    val todayStartMs = startOfLocalDayMs(nowMs, 0)
    val sevenDaysStartMs = startOfLocalDayMs(nowMs, 6)
    val thirtyDaysStartMs = startOfLocalDayMs(nowMs, 29)

    uiState.recentScans.filter { scan ->
      val matchesFilter = when (selectedFilter) {
        "Matched" -> scan.scanResult == "MATCHED"
        "QR" -> scan.barcodeFormat.contains("QR", ignoreCase = true) || scan.sourceProvider.startsWith("QR")
        "Unlisted" -> scan.scanResult == "NOT_FOUND"
        else -> true
      }
      val scanMillis = resolveScanTimestampMs(scan)
      val matchesDate = when (selectedDateFilter) {
        HistoryDateFilter.ALL -> true
        HistoryDateFilter.TODAY -> scanMillis >= todayStartMs
        HistoryDateFilter.LAST_7_DAYS -> scanMillis >= sevenDaysStartMs
        HistoryDateFilter.LAST_30_DAYS -> scanMillis >= thirtyDaysStartMs
        HistoryDateFilter.CUSTOM_DATE -> {
          val picked = customDateUtcMillis
          picked == null || isSameUtcDayAsLocalScan(picked, scanMillis)
        }
      }
      val formattedDateText = formatDetailedTimestamp(scan.scannedAt, scan.localTimestampMs).lowercase()
      val matchesQuery = q.isEmpty() ||
        scan.productName.lowercase().contains(q) ||
        scan.brand.lowercase().contains(q) ||
        scan.category.lowercase().contains(q) ||
        scan.barcodeValue.lowercase().contains(q) ||
        scan.barcodeFormat.lowercase().contains(q) ||
        scan.description.lowercase().contains(q) ||
        scan.sourceProvider.lowercase().contains(q) ||
        scan.stores.lowercase().contains(q) ||
        formattedDateText.contains(q)
      matchesFilter && matchesDate && matchesQuery
    }
  }

  val hasActiveFilters = query.isNotBlank() ||
    selectedFilter != "All" ||
    selectedDateFilter != HistoryDateFilter.ALL

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isWide = maxWidth >= 680.dp

    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize()
        .testTag("scan_history_screen"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (!isTopLevelTab) {
              AnimatedIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
              }
            }
            Column {
              Text(
                text = "Scan History",
                style = MaterialTheme.typography.displayMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Search by keyword or filter by date",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              AnimatedIconButton(
                onClick = onOpenQrGenerator,
                modifier = Modifier.testTag("history_qr_generator_button"),
              ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = "QR Code Generator")
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              AnimatedIconButton(
                onClick = onOpenDiscover,
                modifier = Modifier.testTag("history_discover_button"),
              ) {
                Icon(Icons.Rounded.Search, contentDescription = "Discover Catalog")
              }
            }
            if (uiState.localScanHistory.isNotEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                AnimatedIconButton(
                  onClick = { showClearDialog = true },
                  modifier = Modifier.testTag("clear_history_button"),
                ) {
                  Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Scan History", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }

      // Clean Tabular History Counter Strip
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 12.dp),
          ) {
            HistoryMetricCell("$animatedTotalCount", "Total", Modifier.weight(1f))
            HistoryMetricCell("$animatedMatchedCount", "Matched", Modifier.weight(1f))
            HistoryMetricCell("$animatedQrCount", "QR Codes", Modifier.weight(1f))
          }
        }
      }

      item {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search keyword, product, barcode, or date (e.g. Dec 4)") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (query.isNotEmpty()) {
              AnimatedIconButton(
                onClick = { query = "" },
                modifier = Modifier.testTag("history_clear_search_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("history_search_input"),
        )
      }

      item {
        val filters = listOf("All", "Matched", "QR", "Unlisted")
        SlidingSegmentedPillBar(
          options = filters,
          selectedIndex = filters.indexOf(selectedFilter).coerceAtLeast(0),
          onSelect = { idx -> selectedFilter = filters[idx] },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Date filter chip strip
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("history_date_filter_row"),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          HistoryDateFilter.entries.forEach { option ->
            val isSelected = selectedDateFilter == option
            val chipLabel = if (option == HistoryDateFilter.CUSTOM_DATE && customDateUtcMillis != null && isSelected) {
              formatUtcDayLabel(customDateUtcMillis!!)
            } else {
              option.label
            }
            FilterChip(
              selected = isSelected,
              onClick = {
                if (option == HistoryDateFilter.CUSTOM_DATE) {
                  showDatePicker = true
                } else {
                  selectedDateFilter = option
                }
              },
              leadingIcon = if (option == HistoryDateFilter.CUSTOM_DATE) {
                {
                  Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else {
                null
              },
              label = {
                Text(
                  text = chipLabel,
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("history_date_filter_${option.tagSuffix}"),
            )
          }
        }
      }

      if (hasActiveFilters) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Showing ${filteredScans.size} of ${uiState.recentScans.size} scans",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("history_filter_result_count"),
            )
            AnimatedTextButton(
              onClick = {
                query = ""
                selectedFilter = "All"
                selectedDateFilter = HistoryDateFilter.ALL
                customDateUtcMillis = null
              },
              modifier = Modifier.testTag("history_reset_filters_button"),
            ) {
              Text("Reset Filters")
            }
          }
        }
      }

      if (filteredScans.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_scan_hero),
                  contentDescription = "Empty scan history",
                  modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp)),
                  contentScale = ContentScale.Crop,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = if (uiState.recentScans.isEmpty()) "No scans logged yet" else "No matching scans found",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = if (uiState.recentScans.isEmpty()) {
                      "Scanned barcodes and QR codes are saved locally on your device with their timestamp and product metadata."
                    } else {
                      "Try adjusting your search keyword, category tab, or date range."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (hasActiveFilters && uiState.recentScans.isNotEmpty()) {
                AnimatedOutlinedButton(
                  onClick = {
                    query = ""
                    selectedFilter = "All"
                    selectedDateFilter = HistoryDateFilter.ALL
                    customDateUtcMillis = null
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("history_empty_reset_button"),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("Clear Search & Date Filters")
                }
              } else {
                AnimatedButton(
                  onClick = onOpenScan,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Open Scanner")
                }
              }
            }
          }
        }
      } else if (isWide) {
        items(filteredScans.chunked(2), key = { row -> row.joinToString("_") { "${it.id}_${it.barcodeValue}_${it.localTimestampMs}" } }) { rowItems ->
          Row(
            modifier = Modifier
              .animateItem()
              .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            rowItems.forEach { scan ->
              ScanHistoryItemCard(
                scan = scan,
                onOpenScanItem = onOpenScanItem,
                onDeleteEntry = onDeleteEntry,
                onRescan = onRescan,
                modifier = Modifier.weight(1f),
              )
            }
            if (rowItems.size == 1) {
              Spacer(Modifier.weight(1f))
            }
          }
        }
      } else {
        items(filteredScans, key = { "${it.id}_${it.barcodeValue}_${it.localTimestampMs}" }) { scan ->
          ScanHistoryItemCard(
            scan = scan,
            onOpenScanItem = onOpenScanItem,
            onDeleteEntry = onDeleteEntry,
            onRescan = onRescan,
            modifier = Modifier
              .animateItem()
              .fillMaxWidth(),
          )
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = customDateUtcMillis ?: System.currentTimeMillis(),
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        AnimatedButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              customDateUtcMillis = millis
              selectedDateFilter = HistoryDateFilter.CUSTOM_DATE
            }
            showDatePicker = false
          },
          modifier = Modifier.testTag("history_date_picker_confirm"),
        ) {
          Text("Apply Date")
        }
      },
      dismissButton = {
        AnimatedTextButton(
          onClick = { showDatePicker = false },
        ) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text("Clear Local Scan History?") },
      text = {
        Text("This removes all saved barcode entries stored locally on your device.")
      },
      confirmButton = {
        AnimatedButton(
          onClick = {
            showClearDialog = false
            onClearAll()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Clear History")
        }
      },
      dismissButton = {
        AnimatedTextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun ScanHistoryItemCard(
  scan: ScanRecord,
  onOpenScanItem: (ScanRecord) -> Unit,
  onDeleteEntry: (Long) -> Unit,
  onRescan: (ScanContext) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isQr = scan.barcodeFormat.contains("QR", ignoreCase = true)
  Surface(
    modifier = modifier
      .sharedProductBounds("product_card_${scan.barcodeValue}")
      .clip(RoundedCornerShape(16.dp))
      .bounceClickable { onOpenScanItem(scan) }
      .testTag("history_item_${scan.barcodeValue}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (scan.imageUrl.isNotBlank()) {
          AsyncImage(
            model = scan.imageUrl,
            contentDescription = scan.productName,
            modifier = Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
          )
        } else {
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.QrCode2,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = scan.productName.ifBlank { scan.barcodeValue },
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = if (isQr) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(4.dp),
            ) {
              Text(
                text = scan.barcodeFormat.ifBlank { "GTIN" },
                style = MaterialTheme.typography.labelSmall,
                color = if (isQr) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = listOfNotNull(
                scan.brand.takeIf { it.isNotBlank() },
                scan.barcodeValue,
              ).joinToString(" · "),
              style = TabularDataStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
          }
          Text(
            text = "Scanned ${formatDetailedTimestamp(scan.scannedAt, scan.localTimestampMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        scan.localHistoryId?.let { localId ->
          AnimatedIconButton(
            onClick = { onDeleteEntry(localId) },
            modifier = Modifier.testTag("delete_history_$localId"),
          ) {
            Icon(
              Icons.Rounded.Delete,
              contentDescription = "Delete scan entry",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      val metaTags = listOfNotNull(
        scan.category.takeIf { it.isNotBlank() },
        scan.quantity.takeIf { it.isNotBlank() }?.let { "Size: $it" },
        scan.nutriscoreGrade.takeIf { it.isNotBlank() }?.let { "Nutri-Score: $it" },
        scan.ecoscoreGrade.takeIf { it.isNotBlank() }?.let { "Eco-Score: $it" },
        scan.stores.takeIf { it.isNotBlank() }?.let { "Stores: $it" },
        scan.sourceProvider.takeIf { it.isNotBlank() && it != "None" },
      )
      if (metaTags.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          metaTags.forEach { tag ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      if (scan.description.isNotBlank()) {
        Text(
          text = scan.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        VerificationLabel(statusRaw = scan.verificationStatus)
        AnimatedOutlinedButton(
          onClick = {
            onRescan(
              ScanContext(
                barcodeValue = scan.barcodeValue,
                barcodeFormat = scan.barcodeFormat,
                productName = scan.productName,
                brand = scan.brand,
              ),
            )
          },
          modifier = Modifier.height(44.dp),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Re-scan")
        }
      }
    }
  }
}

@Composable
private fun HistoryMetricCell(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = value,
      style = TabularDataStyle.copy(
        fontSize = MaterialTheme.typography.titleLarge.fontSize,
        fontWeight = FontWeight.Bold,
      ),
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun NotificationsScreen(
  uiState: MainUiState,
  onBack: () -> Unit,
  onMarkRead: (String) -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AnimatedIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
          Text("Notifications", style = MaterialTheme.typography.titleLarge)
        }
      }
      if (uiState.notifications.isEmpty()) {
        item { Text("No notifications right now.", style = MaterialTheme.typography.bodyMedium) }
      } else {
        items(uiState.notifications, key = { it.id }) { item ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .bounceClickable { if (!item.read) onMarkRead(item.id) },
            shape = RoundedCornerShape(12.dp),
            color = if (item.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(item.title, style = MaterialTheme.typography.titleMedium)
              Text(item.body, style = MaterialTheme.typography.bodySmall)
              Text(formatTimestamp(item.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
fun CountryLanguageScreen(
  currentCountryCode: String,
  onBack: () -> Unit,
  onSelectMarket: (countryCode: String, languageCode: String) -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AnimatedIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
          Text("Country & Currency", style = MaterialTheme.typography.titleLarge)
        }
      }
      items(MarketConfig.SUPPORTED_MARKETS) { market ->
        val selected = currentCountryCode.equals(market.countryCode, ignoreCase = true)
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bounceClickable { onSelectMarket(market.countryCode, market.defaultLanguage) },
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
          ),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${market.countryName} (${market.countryCode})", style = MaterialTheme.typography.titleMedium)
              Text("${market.currencyCode} · ${market.languageLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }
  }
}

@Composable
fun PrivacySettingsScreen(
  uiState: MainUiState,
  onBack: () -> Unit,
  onToggleMarketing: (Boolean) -> Unit,
  onRequestDeletion: (String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize()
        .imePadding(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AnimatedIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
          Text("Privacy & Data Safety", style = MaterialTheme.typography.titleLarge)
        }
      }
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Data Collection & Processing Summary", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "• Camera & Photos: Processed strictly on-device via Google ML Kit Barcode Scanning. Raw camera frames and gallery photos are never uploaded.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "• Product Lookups: Scanned GTIN/EAN/UPC codes are queried against Open Food Facts & Open Prices public APIs and synced catalog records.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "• Account & Wallet Sync: Google Sign-In email and Firebase user ID are stored securely in your cloud account to protect your points, ad earnings share, and withdrawal ledger.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "• Advertising (Google AdMob): Banner and rewarded video ads use Google Mobile Ads SDK identifiers to deliver ads and credit 10% of impression value upon completion.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Campaign & Partner Updates", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Optional notices when new retail offers launch",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = uiState.preferences.marketingConsent,
              onCheckedChange = onToggleMarketing,
            )
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Request Account Deletion", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(
              text = "Submits an auditable deletion request for your cloud profile and marks your account as DELETION_REQUESTED.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = reason,
              onValueChange = { reason = it },
              label = { Text("Optional reason") },
              modifier = Modifier.fillMaxWidth(),
            )
            AnimatedButton(
              onClick = { onRequestDeletion(reason) },
              enabled = uiState.firebaseUser != null,
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            ) {
              Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (uiState.firebaseUser == null) "Sign In Required" else "Submit Deletion Request", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }
  }
}

@Composable
fun TermsRulesScreen(onBack: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AnimatedIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
          Text("Terms & Attribution", style = MaterialTheme.typography.titleLarge)
        }
      }
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("1. Open Food Facts Attribution", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Product metadata retrieved from Open Food Facts and Open Prices is provided under the Open Database License (ODbL) by Open Food Facts contributors.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("2. Verification Tiers", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Every product and store offer declares whether it comes from a Verified Merchant, Licensed Provider, Open Food Facts, or Unverified Community Submission.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("3. Verified Rewards & Ad Earnings Ledger", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Points (PTS) require admin review of SHA-256 hashed receipt submissions before credit. Completed rewarded ads credit 10% of the ad impression value in USD toward Binance USDT (BEP-20) withdrawal requests once available balance reaches $1.00 USD.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("4. Trademark & Distribution Notice", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Scan2Money is an independent application and is not affiliated with or endorsed by Binance. Withdrawals are processed manually by app administrators to user-provided BEP-20 wallet addresses.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun HelpSupportScreen(
  onBack: () -> Unit,
  onOpenTutorial: () -> Unit = {},
) {
  val context = LocalContext.current
  val firebaseProjectId = remember(context) { context.getString(R.string.project_id) }
  val firestoreDbId = remember(context) { context.getString(R.string.firestore_database_id) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .atmosphericBackdrop(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 860.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          AnimatedIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
          Text("Help & Scanner Guide", style = MaterialTheme.typography.titleLarge)
        }
      }
      item {
        AnimatedButton(
          onClick = onOpenTutorial,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("help_open_tutorial_button"),
        ) {
          Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Launch Interactive New User Tutorial")
        }
      }
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Supported Symbologies (13)", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, QR Code, Data Matrix, PDF417, Aztec, ITF, Codabar + Manual GS1 Modulo-10 GTIN entry.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Low Light or Damaged Labels", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Use the Flash button in the viewfinder, pick a photo from your library, or enter digits via Manual GTIN.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Firebase Project & Account Verification", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Firebase Project ID: $firebaseProjectId",
              style = TabularDataStyle,
            )
            Text(
              text = "Firestore Database ID: $firestoreDbId",
              style = TabularDataStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "Accounts sign in securely with Google via Credential Manager, which verifies Gmail addresses automatically for wallet sync and Admin Console access.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
