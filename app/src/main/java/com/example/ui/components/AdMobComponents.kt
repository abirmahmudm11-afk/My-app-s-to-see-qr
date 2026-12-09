package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.EarningsEngine
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private fun isRobolectricEnvironment(): Boolean =
  Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

object AdMobSdkInitializer {
  private val _isInitialized = MutableStateFlow(false)
  val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

  @Volatile
  private var initStarted = false

  fun initialize(context: Context) {
    if (isRobolectricEnvironment() || initStarted) return
    initStarted = true
    runCatching {
      MobileAds.initialize(context.applicationContext) {
        _isInitialized.value = true
      }
    }.onFailure {
      initStarted = false
    }
  }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

sealed interface RewardedAdLoadState {
  data object Idle : RewardedAdLoadState
  data object Loading : RewardedAdLoadState
  data object Ready : RewardedAdLoadState
  data object Showing : RewardedAdLoadState
  data class Unavailable(val message: String) : RewardedAdLoadState
}

data class RewardedAdPaidResult(
  val adUnitId: String,
  val triggerSource: String,
  val scannedCode: String,
  val adValueMicros: Long,
  val userShareMicros: Long,
  val currencyCode: String,
  val precisionType: Int,
  val rewardType: String,
  val rewardAmount: Int,
)

private class ActiveImpressionSession(
  val adUnitId: String,
  val triggerSource: String,
  val scannedCode: String,
  val onRewardCompleted: (RewardedAdPaidResult) -> Unit,
  val onNotCompleted: (String) -> Unit,
) {
  var adValueMicros: Long? = null
  var currencyCode: String = "USD"
  var precisionType: Int = AdValue.PrecisionType.UNKNOWN
  var earnedReward: Boolean = false
  var rewardType: String = "reward"
  var rewardAmount: Int = 1
  var settled: Boolean = false

  fun tryFinalize(forceIfMissingPaidEvent: Boolean = false) {
    if (settled) return
    if (!earnedReward) return
    val valueMicros = adValueMicros
    if (valueMicros == null && !forceIfMissingPaidEvent) return

    settled = true
    val finalAdMicros = (valueMicros ?: 0L).coerceAtLeast(0L)
    val userShare = EarningsEngine.calculateTenPercentShareMicros(finalAdMicros)
    onRewardCompleted(
      RewardedAdPaidResult(
        adUnitId = adUnitId,
        triggerSource = triggerSource,
        scannedCode = scannedCode,
        adValueMicros = finalAdMicros,
        userShareMicros = userShare,
        currencyCode = currencyCode,
        precisionType = precisionType,
        rewardType = rewardType,
        rewardAmount = rewardAmount,
      ),
    )
  }
}

@Stable
class RewardedAdController(
  private val appContext: Context,
  val adUnitId: String,
) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private var loadedAd: RewardedAd? = null
  private var isDisposed = false

  private val _loadState = MutableStateFlow<RewardedAdLoadState>(RewardedAdLoadState.Idle)
  val loadState: StateFlow<RewardedAdLoadState> = _loadState.asStateFlow()

  fun preload(forceRetry: Boolean = false) {
    if (isDisposed || isRobolectricEnvironment()) return
    if (adUnitId.isBlank()) {
      _loadState.value = RewardedAdLoadState.Unavailable("Rewarded ad unit ID not configured.")
      return
    }
    if (loadedAd != null || _loadState.value is RewardedAdLoadState.Loading || _loadState.value is RewardedAdLoadState.Showing) {
      return
    }
    if (!forceRetry && _loadState.value is RewardedAdLoadState.Unavailable) return

    AdMobSdkInitializer.initialize(appContext)
    _loadState.value = RewardedAdLoadState.Loading
    runCatching {
      RewardedAd.load(
        appContext,
        adUnitId,
        AdRequest.Builder().build(),
        object : RewardedAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedAd) {
            if (isDisposed) return
            loadedAd = ad
            _loadState.value = RewardedAdLoadState.Ready
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            if (isDisposed) return
            loadedAd = null
            _loadState.value = RewardedAdLoadState.Unavailable(
              "Ad unavailable (${error.code}): ${error.message}",
            )
          }
        },
      )
    }.onFailure { err ->
      loadedAd = null
      _loadState.value = RewardedAdLoadState.Unavailable(
        err.message ?: "Unable to initialize rewarded ad SDK.",
      )
    }
  }

  /**
   * Displays the loaded RewardedAd and attaches both OnPaidEventListener (impression-level ad value)
   * and OnUserEarnedRewardListener. Regardless of callback arrival order, credits 10% of AdValue
   * micros upon successful completion.
   */
  fun showRewardedAd(
    activityContext: Context,
    triggerSource: String,
    scannedCode: String,
    onRewardCompleted: (RewardedAdPaidResult) -> Unit,
    onUnavailableOrDismissed: (String) -> Unit,
  ) {
    if (isRobolectricEnvironment()) {
      onUnavailableOrDismissed("Rewarded ads require Google Play Services on an Android device.")
      return
    }
    val activity = activityContext.findActivity()
    if (activity == null) {
      onUnavailableOrDismissed("Unable to find foreground Activity to display ad.")
      return
    }

    val ad = loadedAd
    if (ad == null) {
      preload(forceRetry = true)
      val msg = when (val state = _loadState.value) {
        is RewardedAdLoadState.Unavailable -> "${state.message}. Retrying ad load..."
        is RewardedAdLoadState.Loading -> "Loading rewarded ad, please try again in a moment..."
        else -> "Rewarded ad is loading. Please tap again in a second."
      }
      onUnavailableOrDismissed(msg)
      return
    }

    loadedAd = null
    _loadState.value = RewardedAdLoadState.Showing

    val session = ActiveImpressionSession(
      adUnitId = adUnitId,
      triggerSource = triggerSource,
      scannedCode = scannedCode,
      onRewardCompleted = onRewardCompleted,
      onNotCompleted = onUnavailableOrDismissed,
    )

    ad.onPaidEventListener = OnPaidEventListener { adValue ->
      session.adValueMicros = adValue.valueMicros
      session.currencyCode = adValue.currencyCode.ifBlank { "USD" }
      session.precisionType = adValue.precisionType
      session.tryFinalize(forceIfMissingPaidEvent = false)
    }

    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        _loadState.value = RewardedAdLoadState.Idle
        preload()
        if (!session.settled) {
          if (session.earnedReward) {
            // Wait briefly for late OnPaidEventListener before settling with whatever value arrived
            mainHandler.postDelayed(
              { session.tryFinalize(forceIfMissingPaidEvent = true) },
              600L,
            )
          } else {
            session.onNotCompleted("Ad closed before completion. Watch the full ad to earn your 10% share.")
          }
        }
      }

      override fun onAdFailedToShowFullScreenContent(adError: AdError) {
        _loadState.value = RewardedAdLoadState.Unavailable(adError.message)
        preload(forceRetry = true)
        if (!session.settled) {
          session.settled = true
          session.onNotCompleted("Could not show rewarded ad: ${adError.message}")
        }
      }
    }

    ad.show(activity) { rewardItem ->
      session.earnedReward = true
      session.rewardType = rewardItem.type
      session.rewardAmount = rewardItem.amount
      session.tryFinalize(forceIfMissingPaidEvent = false)
    }
  }

  fun dispose() {
    isDisposed = true
    loadedAd = null
    mainHandler.removeCallbacksAndMessages(null)
  }
}

@Composable
fun rememberRewardedAdController(
  adUnitId: String? = null,
): RewardedAdController {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isInspection = LocalInspectionMode.current
  val sdkInitialized by AdMobSdkInitializer.isInitialized.collectAsStateWithLifecycle()
  val resolvedUnitId = remember(adUnitId, context) {
    adUnitId?.takeIf { it.isNotBlank() } ?: context.getString(R.string.admob_rewarded_unit_id)
  }
  val controller = remember(resolvedUnitId, context.applicationContext) {
    RewardedAdController(context.applicationContext, resolvedUnitId)
  }
  LaunchedEffect(controller, sdkInitialized, isInspection) {
    if (!isInspection && !isRobolectricEnvironment() && sdkInitialized) {
      controller.preload()
    }
  }
  DisposableEffect(controller, lifecycleOwner, isInspection) {
    val observer = LifecycleEventObserver { _, event ->
      if (!isInspection && !isRobolectricEnvironment() && event == Lifecycle.Event.ON_RESUME) {
        val state = controller.loadState.value
        if (state is RewardedAdLoadState.Idle || state is RewardedAdLoadState.Unavailable) {
          controller.preload(forceRetry = true)
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    if (!isInspection && !isRobolectricEnvironment()) {
      controller.preload()
    }
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      controller.dispose()
    }
  }
  return controller
}

@Composable
fun RewardedAdButton(
  adLoadState: RewardedAdLoadState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  readyText: String = "Watch Ad (+10%)",
  loadingText: String = "Loading Ad…",
  showingText: String = "Playing Ad…",
  unavailableText: String = "Retry Ad (+10%)",
  colors: ButtonColors = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
  ),
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
) {
  val resolvedColors = colors
  val isBusy = adLoadState is RewardedAdLoadState.Loading || adLoadState is RewardedAdLoadState.Showing
  AnimatedButton(
    onClick = onClick,
    enabled = adLoadState !is RewardedAdLoadState.Showing,
    modifier = modifier.height(50.dp),
    shape = RoundedCornerShape(12.dp),
    colors = resolvedColors,
    contentPadding = contentPadding,
  ) {
    when (adLoadState) {
      is RewardedAdLoadState.Loading, is RewardedAdLoadState.Showing -> {
        CircularProgressIndicator(
          color = LocalContentColor.current,
          modifier = Modifier.size(16.dp),
          strokeWidth = 2.dp,
        )
      }
      is RewardedAdLoadState.Unavailable -> {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
      }
      else -> {
        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
      }
    }
    Spacer(Modifier.width(6.dp))
    Text(
      text = when (adLoadState) {
        is RewardedAdLoadState.Loading -> loadingText
        is RewardedAdLoadState.Showing -> showingText
        is RewardedAdLoadState.Unavailable -> unavailableText
        else -> readyText
      },
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (isBusy) FontWeight.SemiBold else FontWeight.Bold,
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun AdMobBannerSlot(
  modifier: Modifier = Modifier,
  adUnitId: String? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isInspection = LocalInspectionMode.current
  val isTestEnv = remember { isRobolectricEnvironment() }
  val resolvedUnitId = remember(adUnitId, context) {
    adUnitId?.takeIf { it.isNotBlank() } ?: context.getString(R.string.admob_banner_unit_id)
  }
  val rewardedUnitId = remember(context) {
    context.getString(R.string.admob_rewarded_unit_id)
  }

  var adLoaded by remember(resolvedUnitId) { mutableStateOf(false) }
  var adFailed by remember(resolvedUnitId) { mutableStateOf(false) }

  // Never request a Banner ad on a Rewarded ad unit ID (prevents ERROR_CODE_INVALID_REQUEST)
  if (
    isInspection ||
    isTestEnv ||
    adFailed ||
    resolvedUnitId.isBlank() ||
    (adUnitId == null && resolvedUnitId == rewardedUnitId)
  ) {
    return
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .testTag("admob_banner_slot"),
  ) {
    val widthDp = maxWidth.value.toInt().coerceIn(320, 728)
    val adView = remember(resolvedUnitId, widthDp) {
      runCatching {
        AdView(context).apply {
          this.adUnitId = resolvedUnitId
          val adaptiveSize = runCatching {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
          }.getOrElse { AdSize.BANNER }
          setAdSize(adaptiveSize)
          adListener = object : AdListener() {
            override fun onAdLoaded() {
              adLoaded = true
              adFailed = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
              adLoaded = false
              adFailed = true
            }
          }
          loadAd(AdRequest.Builder().build())
        }
      }.getOrNull()
    }

    if (adView != null) {
      DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_RESUME -> runCatching { adView.resume() }
            Lifecycle.Event.ON_PAUSE -> runCatching { adView.pause() }
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
          lifecycleOwner.lifecycle.removeObserver(observer)
          runCatching { adView.destroy() }
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (adLoaded) {
            Text(
              text = "Sponsored",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .wrapContentHeight(),
            contentAlignment = Alignment.Center,
          ) {
            AndroidView(
              factory = { adView },
              modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            )
          }
        }
      }
    }
  }
}
