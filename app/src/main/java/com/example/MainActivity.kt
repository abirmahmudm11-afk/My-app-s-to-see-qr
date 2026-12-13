@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.configureAppCheck
import com.example.di.AppContainer
import com.example.domain.BarcodeValidator
import com.example.domain.SupportedBarcodeFormat
import com.example.notifications.DailyReminderScheduler
import com.example.ui.components.AdMobSdkInitializer
import com.example.ui.components.rememberRewardedAdController
import com.example.ui.navigation.Routes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AiAgentScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CountryLanguageScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EarningsScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OfferDetailScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrGeneratorScreen
import com.example.ui.screens.ReceiptSubmissionScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.TermsRulesScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.LocalAnimatedVisibilityScope
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSharedTransitionScope
import com.example.ui.theme.Scan2MoneyTheme
import com.example.ui.viewmodel.AiAgentViewModel
import com.example.ui.viewmodel.MainAppViewModel
import com.example.ui.viewmodel.ProductDetailViewModel
import com.example.ui.viewmodel.ScannerViewModel
import com.example.workers.BackgroundWorkScheduler

class MainActivity : ComponentActivity() {
  private val appContainer: AppContainer by lazy(LazyThreadSafetyMode.NONE) {
    AppContainer(applicationContext)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    AdMobSdkInitializer.initialize(applicationContext)
    BackgroundWorkScheduler.schedulePeriodicSync(applicationContext)
    setContent {
      Scan2MoneyRoot(appContainer)
    }
  }
}

private data class NavDestinationTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private enum class RootStage {
  LOADING,
  ONBOARDING,
  AUTH,
  MAIN,
}

@Composable
private fun Scan2MoneyRoot(container: AppContainer) {
  val activityContext = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainViewModel: MainAppViewModel = viewModel(factory = MainAppViewModel.factory(container))
  val scannerViewModel: ScannerViewModel = viewModel(factory = ScannerViewModel.factory(container))
  val productDetailViewModel: ProductDetailViewModel = viewModel(factory = ProductDetailViewModel.factory(container))
  val aiAgentViewModel: AiAgentViewModel = viewModel(factory = AiAgentViewModel.factory(container))

  val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
  val aiAgentUiState by aiAgentViewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var forceAuthModal by remember { mutableStateOf(false) }
  var isLifecycleResumed by remember {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isLifecycleResumed = false
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val rewardedAdController = rememberRewardedAdController()
  val rewardedAdLoadState by rewardedAdController.loadState.collectAsStateWithLifecycle()

  val launchRewardedAd: (triggerSource: String, scannedCode: String) -> Unit = { source, code ->
    if (uiState.firebaseUser == null) {
      mainViewModel.showFeedback("Sign in with Google to save your 10% ad earnings to your balance.")
      forceAuthModal = true
    } else {
      rewardedAdController.showRewardedAd(
        activityContext = activityContext,
        triggerSource = source,
        scannedCode = code,
        onRewardCompleted = { result ->
          mainViewModel.recordRewardedAdCompletion(
            adUnitId = result.adUnitId,
            triggerSource = result.triggerSource,
            scannedCode = result.scannedCode,
            adValueMicros = result.adValueMicros,
            currencyCode = result.currencyCode,
            precisionType = result.precisionType,
            rewardType = result.rewardType,
            rewardAmount = result.rewardAmount,
          )
        },
        onUnavailableOrDismissed = { reason ->
          mainViewModel.showFeedback(reason)
        },
      )
    }
  }

  LaunchedEffect(
    isLifecycleResumed,
    uiState.preferencesLoaded,
    uiState.preferences.onboardingCompleted,
    uiState.preferences.guestMode,
    uiState.preferences.explicitlySignedOut,
    uiState.firebaseUser,
  ) {
    if (
      isLifecycleResumed &&
      uiState.preferencesLoaded &&
      uiState.preferences.onboardingCompleted &&
      !uiState.preferences.guestMode &&
      !uiState.preferences.explicitlySignedOut &&
      uiState.firebaseUser == null
    ) {
      mainViewModel.attemptAutoSignIn(activityContext)
    }
  }

  LaunchedEffect(
    uiState.preferencesLoaded,
    uiState.preferences.dailyReminderEnabled,
    uiState.preferences.dailyReminderHour,
    uiState.preferences.dailyReminderMinute,
  ) {
    if (uiState.preferencesLoaded) {
      if (uiState.preferences.dailyReminderEnabled) {
        DailyReminderScheduler.scheduleDailyReminder(
          context = activityContext,
          hour = uiState.preferences.dailyReminderHour,
          minute = uiState.preferences.dailyReminderMinute,
        )
      } else {
        DailyReminderScheduler.cancelDailyReminder(activityContext)
      }
    }
  }

  LaunchedEffect(uiState.feedbackMessage) {
    val msg = uiState.feedbackMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      mainViewModel.clearFeedback()
    }
  }

  LaunchedEffect(uiState.firebaseUser) {
    if (uiState.firebaseUser != null) {
      forceAuthModal = false
    }
  }

  val reducedMotion = uiState.preferences.reducedMotionEnabled
  val rootStage = when {
    !uiState.preferencesLoaded -> RootStage.LOADING
    !uiState.preferences.onboardingCompleted -> RootStage.ONBOARDING
    uiState.firebaseUser == null && !uiState.preferences.guestMode -> RootStage.AUTH
    else -> RootStage.MAIN
  }

  val isDarkTheme = uiState.preferences.darkThemeEnabled
  LaunchedEffect(isDarkTheme) {
    val hostActivity = activityContext.findComponentActivity()
    if (hostActivity != null) {
      runCatching {
        val barStyle = if (isDarkTheme) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
          )
        }
        hostActivity.enableEdgeToEdge(
          statusBarStyle = barStyle,
          navigationBarStyle = barStyle,
        )
      }
    }
  }

  Scan2MoneyTheme(
    darkTheme = isDarkTheme,
    reducedMotion = reducedMotion,
  ) {
    AnimatedContent(
      targetState = rootStage,
      transitionSpec = {
        val dur = if (reducedMotion) 0 else 240
        (fadeIn(tween(dur, easing = FastOutSlowInEasing)) +
          scaleIn(
            initialScale = if (reducedMotion) 1f else 0.97f,
            animationSpec = tween(dur, easing = FastOutSlowInEasing),
          ))
          .togetherWith(fadeOut(tween(dur / 2)))
      },
      label = "rootStageTransition",
    ) { stage ->
      when (stage) {
        RootStage.LOADING -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Icon(
                  imageVector = Icons.Rounded.QrCodeScanner,
                  contentDescription = "Scan2Money",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(16.dp).size(40.dp),
                )
              }
              Text(
                text = "Scan2Money",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp),
              )
            }
          }
        }

        RootStage.ONBOARDING -> {
          Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { padding ->
            Box(
              modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            ) {
              OnboardingScreen(
                selectedCountryCode = uiState.preferences.countryCode,
                reducedMotion = reducedMotion,
                onComplete = { country -> mainViewModel.completeOnboarding(country) },
                onContinueGuest = { mainViewModel.enterGuestMode() },
                onContinueGuestWithCountry = { country -> mainViewModel.enterGuestMode(country) },
              )
            }
          }
        }

        RootStage.AUTH -> {
          Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { padding ->
            Box(
              modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            ) {
              AuthScreen(
                isSigningIn = uiState.isSigningIn,
                authError = uiState.authError,
                onGoogleSignIn = { mainViewModel.signInWithGoogle(activityContext) },
                onCancelSignIn = { mainViewModel.cancelSignIn() },
                onContinueGuest = {
                  forceAuthModal = false
                  mainViewModel.enterGuestMode()
                },
              )
            }
          }
        }

        RootStage.MAIN -> {
          key(uiState.firebaseUser?.uid ?: "guest") {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            val tabs = remember {
              listOf(
                NavDestinationTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
                NavDestinationTab(Routes.SCAN, "Scan", Icons.Rounded.QrCodeScanner, Icons.Outlined.QrCodeScanner),
                NavDestinationTab(Routes.EARNINGS, "Earnings", Icons.Rounded.Paid, Icons.Outlined.Paid),
                NavDestinationTab(Routes.SCAN_HISTORY, "History", Icons.Rounded.History, Icons.Outlined.History),
                NavDestinationTab(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person),
              )
            }
            val topLevelRoutes = remember { tabs.map { it.route }.toSet() }
            val showTopNavigation = currentRoute in topLevelRoutes ||
              currentRoute == Routes.DISCOVER ||
              currentRoute == Routes.REWARDS ||
              currentRoute == Routes.ADMIN_CONSOLE

            val navigateTopLevel: (String) -> Unit = { route ->
              navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                  saveState = true
                }
                launchSingleTop = true
                restoreState = true
              }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
              val useNavRail = maxWidth >= 600.dp

              Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail && showTopNavigation) {
                  AdaptiveNavigationRail(
                    tabs = tabs,
                    currentRoute = currentRoute,
                    onSelectTab = navigateTopLevel,
                  )
                  VerticalDivider(
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.fillMaxHeight(),
                  )
                }

                Scaffold(
                  modifier = Modifier.weight(1f),
                  snackbarHost = { SnackbarHost(snackbarHostState) },
                  contentWindowInsets = if (useNavRail && showTopNavigation) {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                  } else {
                    WindowInsets.safeDrawing
                  },
                  bottomBar = {
                    if (!useNavRail && showTopNavigation) {
                      AdaptiveBottomNavigationBar(
                        tabs = tabs,
                        currentRoute = currentRoute,
                        onSelectTab = navigateTopLevel,
                      )
                    }
                  },
                ) { innerPadding ->
                  val motionDur = if (reducedMotion) 0 else 220
                  val tabDur = if (reducedMotion) 0 else 150
                  Column(
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(innerPadding)
                      .imePadding(),
                  ) {
                    AnimatedVisibility(visible = uiState.cloudSyncError != null && uiState.firebaseUser != null) {
                      CloudSyncErrorBanner(
                        syncError = uiState.cloudSyncError.orEmpty(),
                        onRetry = { mainViewModel.retryCloudSync() },
                        onDismiss = { mainViewModel.clearCloudSyncError() },
                      )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                      SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedTransitionScope provides this@SharedTransitionLayout) {
                          NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                          val bothTabs = initialState.destination.route in topLevelRoutes &&
                            targetState.destination.route in topLevelRoutes
                          if (bothTabs) {
                            fadeIn(tween(tabDur, easing = FastOutSlowInEasing))
                          } else {
                            slideInHorizontally(
                              initialOffsetX = { fullWidth -> fullWidth / 5 },
                              animationSpec = tween(motionDur, easing = FastOutSlowInEasing),
                            ) + fadeIn(tween(motionDur))
                          }
                        },
                        exitTransition = {
                          val bothTabs = initialState.destination.route in topLevelRoutes &&
                            targetState.destination.route in topLevelRoutes
                          if (bothTabs) {
                            fadeOut(tween(tabDur / 2))
                          } else {
                            slideOutHorizontally(
                              targetOffsetX = { fullWidth -> -fullWidth / 8 },
                              animationSpec = tween(motionDur, easing = FastOutSlowInEasing),
                            ) + fadeOut(tween(motionDur / 2))
                          }
                        },
                        popEnterTransition = {
                          slideInHorizontally(
                            initialOffsetX = { fullWidth -> -fullWidth / 6 },
                            animationSpec = tween(motionDur, easing = FastOutSlowInEasing),
                          ) + fadeIn(tween(motionDur))
                        },
                        popExitTransition = {
                          slideOutHorizontally(
                            targetOffsetX = { fullWidth -> fullWidth / 4 },
                            animationSpec = tween(motionDur, easing = FastOutSlowInEasing),
                          ) + fadeOut(tween(motionDur))
                        },
                      ) {
                        composable(Routes.HOME) {
                          CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            HomeScreen(
                              uiState = uiState,
                              onOpenScan = { navigateTopLevel(Routes.SCAN) },
                              onRescan = { scanContext ->
                                mainViewModel.setScanContext(scanContext)
                                navigateTopLevel(Routes.SCAN)
                              },
                              onOpenDiscover = { navigateTopLevel(Routes.DISCOVER) },
                              onOpenEarnings = { navigateTopLevel(Routes.EARNINGS) },
                              onWatchRewardedAd = { launchRewardedAd("EARNINGS_BONUS", "") },
                              onOpenRewards = { navigateTopLevel(Routes.REWARDS) },
                              onOpenReceiptSubmit = { campId -> navController.navigate(Routes.receiptSubmit(campId)) },
                              onOpenProduct = { barcode -> navController.navigate(Routes.productDetail(barcode)) },
                              onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                              onOpenScanHistory = { navigateTopLevel(Routes.SCAN_HISTORY) },
                              onOpenQrGenerator = { navController.navigate(Routes.QR_GENERATOR) },
                              onOpenAdmin = { navController.navigate(Routes.ADMIN_CONSOLE) },
                              onSignInRequested = { forceAuthModal = true },
                              onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                              onDismissTutorial = { mainViewModel.setTutorialCompleted(true) },
                              onOpenAiAgent = { navController.navigate(Routes.AI_AGENT) },
                              adLoadState = rewardedAdLoadState,
                              onSearchCatalog = { query ->
                                mainViewModel.searchCatalog(query)
                                navigateTopLevel(Routes.DISCOVER)
                              },
                            )
                          }
                        }

                        composable(Routes.DISCOVER) {
                          CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            DiscoverScreen(
                              uiState = uiState,
                              onQueryChange = { q -> mainViewModel.updateCatalogSearchQuery(q) },
                              onSearch = { q -> mainViewModel.searchCatalog(q) },
                              onSelectCategory = { tag, fallback, label ->
                                mainViewModel.filterCatalogCategory(tag, fallback, label)
                              },
                              onRefreshCatalog = { mainViewModel.refreshLiveCatalog() },
                              onOpenProduct = { barcode -> navController.navigate(Routes.productDetail(barcode)) },
                              onOpenScan = { navigateTopLevel(Routes.SCAN) },
                            )
                          }
                        }

                        composable(Routes.SCAN) {
                          ScanScreen(
                            scannerViewModel = scannerViewModel,
                            scanContext = uiState.activeScanContext,
                            reducedMotion = uiState.preferences.reducedMotionEnabled,
                            earningsBalanceMicros = uiState.earningsWallet.availableMicros,
                            adLoadState = rewardedAdLoadState,
                            autoRewardedAdOnScan = uiState.preferences.autoRewardedAdOnScan,
                            autoOpenQrUrls = uiState.preferences.autoOpenQrUrls,
                            scanBeepEnabled = uiState.preferences.scanBeepEnabled,
                            scannerPaused = uiState.preferences.scannerPaused,
                            isSignedIn = uiState.firebaseUser != null,
                            onToggleAutoRewardedAd = { enabled -> mainViewModel.setAutoRewardedAdOnScan(enabled) },
                            onToggleAutoOpenQrUrls = { enabled -> mainViewModel.setAutoOpenQrUrls(enabled) },
                            onToggleScanBeep = { enabled -> mainViewModel.setScanBeepEnabled(enabled) },
                            onToggleScannerPaused = { paused -> mainViewModel.setScannerPaused(paused) },
                            onClearScanContext = { mainViewModel.clearScanContext() },
                            onOpenProductDetail = { barcode -> navController.navigate(Routes.productDetail(barcode)) },
                            onOpenHistory = { navigateTopLevel(Routes.SCAN_HISTORY) },
                            onOpenEarnings = { navigateTopLevel(Routes.EARNINGS) },
                            onOpenQrGenerator = { navController.navigate(Routes.QR_GENERATOR) },
                            onOpenRewardsOrPromo = { campHint ->
                              if (!campHint.isNullOrBlank()) {
                                navController.navigate(Routes.receiptSubmit(campHint))
                              } else {
                                navigateTopLevel(Routes.REWARDS)
                              }
                            },
                            onWatchRewardedAdForScan = { triggerSource, scannedCode ->
                              launchRewardedAd(triggerSource, scannedCode)
                            },
                            onRetryRewardedAd = {
                              rewardedAdController.preload(forceRetry = true, waitForSdkInit = false)
                            },
                            onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                          )
                        }

                        composable(Routes.EARNINGS) {
                          EarningsScreen(
                            uiState = uiState,
                            adLoadState = rewardedAdLoadState,
                            onWatchRewardedAd = { launchRewardedAd("EARNINGS_BONUS", "") },
                            onOpenScan = { navigateTopLevel(Routes.SCAN) },
                            onOpenRewards = { navController.navigate(Routes.REWARDS) },
                            onRequestWithdrawal = { address, amountMicros ->
                              mainViewModel.submitUsdtWithdrawal(address, amountMicros)
                            },
                            onSignInRequested = { forceAuthModal = true },
                          )
                        }

                        composable(Routes.REWARDS) {
                          LaunchedEffect(uiState.firebaseUser?.uid, uiState.sentReferrals) {
                            if (uiState.firebaseUser != null && uiState.sentReferrals.any { it.status == "PENDING_REFERRER_CLAIM" }) {
                              mainViewModel.claimPendingReferrerBonuses()
                            }
                          }
                          RewardsScreen(
                            uiState = uiState,
                            onSubmitReceipt = { campId -> navController.navigate(Routes.receiptSubmit(campId)) },
                            onRedeemVoucher = { cost, title -> mainViewModel.redeemRewardVoucher(cost, title) },
                            onRequestPayout = { pts, title, method, handle ->
                              mainViewModel.submitPayoutRequest(pts, title, method, handle)
                            },
                            onOpenTransaction = { txId -> navController.navigate(Routes.transactionDetail(txId)) },
                            onSignInRequested = { forceAuthModal = true },
                            onClaimReferralCode = { code -> mainViewModel.claimReferralCode(code) },
                            onClaimPendingReferrals = { mainViewModel.claimPendingReferrerBonuses() },
                            onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                          )
                        }

                        composable(Routes.PROFILE) {
                          ProfileScreen(
                            uiState = uiState,
                            onOpenScanHistory = { navigateTopLevel(Routes.SCAN_HISTORY) },
                            onOpenQrGenerator = { navController.navigate(Routes.QR_GENERATOR) },
                            onOpenReferrals = { navigateTopLevel(Routes.REWARDS) },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                            onOpenCountryLanguage = { navController.navigate(Routes.COUNTRY_LANGUAGE) },
                            onOpenPrivacy = { navController.navigate(Routes.PRIVACY_SETTINGS) },
                            onOpenTerms = { navController.navigate(Routes.TERMS_RULES) },
                            onOpenHelp = { navController.navigate(Routes.HELP_SUPPORT) },
                            onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                            onOpenAiAgent = { navController.navigate(Routes.AI_AGENT) },
                            onOpenAbout = { navController.navigate(Routes.ABOUT) },
                            onOpenAdmin = { navController.navigate(Routes.ADMIN_CONSOLE) },
                            onToggleDarkTheme = { mainViewModel.setDarkTheme(it) },
                            onToggleReducedMotion = { mainViewModel.setReducedMotion(it) },
                            onToggleAutoOpenQrUrls = { mainViewModel.setAutoOpenQrUrls(it) },
                            onToggleScanBeep = { mainViewModel.setScanBeepEnabled(it) },
                            onToggleAiVoice = { mainViewModel.setAiVoiceEnabled(it) },
                            onToggleAiSoundEffects = { mainViewModel.setAiSoundEffectsEnabled(it) },
                            onToggleLiveLocation = { mainViewModel.setLiveLocationEnabled(it) },
                            onToggleDailyReminder = { enabled, hour, minute ->
                              mainViewModel.setDailyReminder(activityContext, enabled, hour, minute)
                            },
                            onSendReminderNow = {
                              val posted = DailyReminderScheduler.sendReminderNotificationNow(activityContext)
                              mainViewModel.showFeedback(
                                if (posted) {
                                  "Reminder notification sent."
                                } else {
                                  "Enable notification permission to receive reminder alerts."
                                },
                              )
                            },
                            onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                            onSignIn = { forceAuthModal = true },
                            onSignOut = { mainViewModel.signOut(activityContext) },
                          )
                        }

                        composable(
                          route = Routes.PRODUCT_DETAIL,
                          arguments = listOf(navArgument("barcode") { type = NavType.StringType }),
                        ) { entry ->
                          val barcode = Uri.decode(entry.arguments?.getString("barcode").orEmpty())
                          CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            ProductDetailScreen(
                              barcode = barcode,
                              mainUiState = uiState,
                              productDetailViewModel = productDetailViewModel,
                              onBack = { navController.popBackStack() },
                              onOpenOfferDetail = { code, offerId ->
                                navController.navigate(Routes.offerDetail(code, offerId))
                              },
                              onOpenReceiptSubmit = { campId -> navController.navigate(Routes.receiptSubmit(campId)) },
                              onSignInRequested = { forceAuthModal = true },
                              onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                            )
                          }
                        }

                        composable(
                          route = Routes.OFFER_DETAIL,
                          arguments = listOf(
                            navArgument("barcode") { type = NavType.StringType },
                            navArgument("offerId") { type = NavType.StringType },
                          ),
                        ) { entry ->
                          val barcode = Uri.decode(entry.arguments?.getString("barcode").orEmpty())
                          val offerId = Uri.decode(entry.arguments?.getString("offerId").orEmpty())
                          OfferDetailScreen(
                            barcode = barcode,
                            offerId = offerId,
                            productDetailViewModel = productDetailViewModel,
                            countryCode = uiState.preferences.countryCode,
                            onBack = { navController.popBackStack() },
                          )
                        }

                        composable(
                          route = Routes.RECEIPT_SUBMIT,
                          arguments = listOf(
                            navArgument("campaignId") {
                              type = NavType.StringType
                              nullable = true
                              defaultValue = null
                            },
                          ),
                        ) { entry ->
                          val campId = entry.arguments?.getString("campaignId")?.let { Uri.decode(it) }
                          ReceiptSubmissionScreen(
                            uiState = uiState,
                            preselectedCampaignId = campId,
                            onBack = { navController.popBackStack() },
                            onSignInRequested = { forceAuthModal = true },
                            onSubmitReceipt = { store, date, currency, total, ref, cId, onDone ->
                              mainViewModel.submitReceipt(store, date, currency, total, ref, cId, onDone)
                            },
                          )
                        }

                        composable(
                          route = Routes.TRANSACTION_DETAIL,
                          arguments = listOf(navArgument("txId") { type = NavType.StringType }),
                        ) { entry ->
                          val txId = Uri.decode(entry.arguments?.getString("txId").orEmpty())
                          TransactionDetailScreen(
                            txId = txId,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                          )
                        }

                        composable(Routes.SCAN_HISTORY) {
                          CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            ScanHistoryScreen(
                              uiState = uiState,
                              isTopLevelTab = true,
                              onBack = { navController.popBackStack() },
                              onOpenDiscover = { navController.navigate(Routes.DISCOVER) },
                              onOpenQrGenerator = { navController.navigate(Routes.QR_GENERATOR) },
                              onOpenScanItem = { scan ->
                                when (val qr = BarcodeValidator.classifyQrPayload(scan.barcodeValue, SupportedBarcodeFormat.QR_CODE)) {
                                  is BarcodeValidator.QrPayloadResolution.WebUrl -> {
                                    if (!qr.embeddedBarcode.isNullOrBlank()) {
                                      navController.navigate(Routes.productDetail(qr.embeddedBarcode))
                                    } else {
                                      runCatching {
                                        activityContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qr.url)))
                                      }.onFailure {
                                        mainViewModel.showFeedback("No browser available to open URL.")
                                      }
                                    }
                                  }
                                  is BarcodeValidator.QrPayloadResolution.PromoCode -> {
                                    mainViewModel.showFeedback("Promo '${qr.code}' selected.")
                                    navController.navigate(Routes.receiptSubmit(qr.campaignHint))
                                  }
                                  is BarcodeValidator.QrPayloadResolution.WifiNetwork -> {
                                    mainViewModel.showFeedback("Wi-Fi QR: ${qr.ssid} (${qr.security})")
                                  }
                                  is BarcodeValidator.QrPayloadResolution.CryptoAddress -> {
                                    mainViewModel.showFeedback("BEP-20 wallet QR ready for cashout.")
                                    navigateTopLevel(Routes.EARNINGS)
                                  }
                                  BarcodeValidator.QrPayloadResolution.ProductBarcode -> {
                                    navController.navigate(Routes.productDetail(scan.barcodeValue))
                                  }
                                }
                              },
                              onRescan = { scanContext ->
                                mainViewModel.setScanContext(scanContext)
                                navigateTopLevel(Routes.SCAN)
                              },
                              onDeleteEntry = { localId -> mainViewModel.deleteHistoryEntry(localId) },
                              onClearAll = { mainViewModel.clearScanHistory() },
                              onOpenScan = { navigateTopLevel(Routes.SCAN) },
                            )
                          }
                        }

                        composable(Routes.QR_GENERATOR) {
                          QrGeneratorScreen(
                            onBack = { navController.popBackStack() },
                            onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                          )
                        }

                        composable(Routes.NOTIFICATIONS) {
                          NotificationsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onMarkRead = { id -> mainViewModel.markNotificationRead(id) },
                          )
                        }

                        composable(Routes.COUNTRY_LANGUAGE) {
                          CountryLanguageScreen(
                            currentCountryCode = uiState.preferences.countryCode,
                            onBack = { navController.popBackStack() },
                            onSelectMarket = { country, lang ->
                              mainViewModel.updateRegion(country, lang)
                              navController.popBackStack()
                            },
                          )
                        }

                        composable(Routes.PRIVACY_SETTINGS) {
                          PrivacySettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleMarketing = { mainViewModel.setMarketingConsent(it) },
                            onRequestDeletion = { mainViewModel.requestDeletion(it) },
                          )
                        }

                        composable(Routes.TERMS_RULES) {
                          TermsRulesScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Routes.HELP_SUPPORT) {
                          HelpSupportScreen(
                            onBack = { navController.popBackStack() },
                            onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                          )
                        }

                        composable(Routes.TUTORIAL) {
                          TutorialScreen(
                            reducedMotion = reducedMotion,
                            onBack = { navController.popBackStack() },
                            onComplete = {
                              mainViewModel.setTutorialCompleted(true)
                              navController.popBackStack()
                            },
                            onLaunchRoute = { target ->
                              mainViewModel.setTutorialCompleted(true)
                              if (target in topLevelRoutes) {
                                navigateTopLevel(target)
                              } else {
                                navController.navigate(target)
                              }
                            },
                            aiState = aiAgentUiState,
                            aiVoiceEnabled = uiState.preferences.aiVoiceEnabled,
                            languageCode = uiState.preferences.languageCode,
                            onExplainStep = { idx, title, summary, bullets ->
                              aiAgentViewModel.explainTutorialStep(
                                stepIndex = idx,
                                title = title,
                                summary = summary,
                                bullets = bullets,
                                languageCode = uiState.preferences.languageCode,
                                voiceEnabled = uiState.preferences.aiVoiceEnabled,
                                soundFxEnabled = uiState.preferences.aiSoundEffectsEnabled,
                              )
                            },
                            onStopSpeaking = { aiAgentViewModel.stopSpeaking() },
                            onOpenAiAgent = { navController.navigate(Routes.AI_AGENT) },
                          )
                        }

                        composable(Routes.AI_AGENT) {
                          AiAgentScreen(
                            mainUiState = uiState,
                            aiAgentViewModel = aiAgentViewModel,
                            onToggleAiVoice = { mainViewModel.setAiVoiceEnabled(it) },
                            onToggleAiSoundEffects = { mainViewModel.setAiSoundEffectsEnabled(it) },
                            onToggleLiveLocation = { mainViewModel.setLiveLocationEnabled(it) },
                            onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                            onBack = { navController.popBackStack() },
                          )
                        }

                        composable(Routes.ABOUT) {
                          AboutScreen(
                            onBack = { navController.popBackStack() },
                            onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY_SETTINGS) },
                            onOpenTerms = { navController.navigate(Routes.TERMS_RULES) },
                            onOpenHelp = { navController.navigate(Routes.HELP_SUPPORT) },
                            onShowMessage = { msg -> mainViewModel.showFeedback(msg) },
                          )
                        }

                        composable(Routes.ADMIN_CONSOLE) {
                          AdminConsoleScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onReviewPayout = { req, status, notes -> mainViewModel.reviewPayoutRequest(req, status, notes) },
                            onReviewUsdtWithdrawal = { req, status, notes, txHash ->
                              mainViewModel.reviewUsdtWithdrawal(req, status, notes, txHash)
                            },
                            onUpdateUserStatus = { uid, status, reason -> mainViewModel.updateUserAccountStatus(uid, status, reason) },
                            onCreditBonusPoints = { uid, pts, reason -> mainViewModel.adminCreditBonusPoints(uid, pts, reason) },
                            onApproveReceipt = { r, pts -> mainViewModel.approveReceipt(r, pts) },
                            onRejectReceipt = { r, reason -> mainViewModel.rejectReceipt(r, reason) },
                            onCreateCampaign = { partner, title, terms, pts, countries ->
                              mainViewModel.createCampaign(partner, title, terms, pts, countries)
                            },
                            onUpdateCampaignStatus = { camp, status -> mainViewModel.updateCampaignStatus(camp, status) },
                            onVerifyProduct = { product -> mainViewModel.verifyCatalogProduct(product) },
                            onCompleteDeletion = { req -> mainViewModel.completeDeletionRequest(req) },
                            onLoadUserWalletLedger = { uid -> mainViewModel.fetchUserLedgerForAdmin(uid) },
                            onReverseTransaction = { tx, reason -> mainViewModel.reverseTransaction(tx, reason) },
                          )
                        }
                      }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          if (forceAuthModal && uiState.firebaseUser == null) {
            BackHandler {
              mainViewModel.cancelSignIn()
              forceAuthModal = false
            }
            androidx.compose.material3.Surface(
              modifier = Modifier.fillMaxSize(),
              color = MaterialTheme.colorScheme.background,
            ) {
              Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
              ) { modalPadding ->
                Box(
                  modifier = Modifier
                    .padding(modalPadding)
                    .fillMaxSize(),
                ) {
                  AuthScreen(
                    isSigningIn = uiState.isSigningIn,
                    authError = uiState.authError,
                    onGoogleSignIn = { mainViewModel.signInWithGoogle(activityContext) },
                    onCancelSignIn = { mainViewModel.cancelSignIn() },
                    onContinueGuest = {
                      mainViewModel.cancelSignIn()
                      forceAuthModal = false
                      mainViewModel.enterGuestMode()
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdaptiveBottomNavigationBar(
  tabs: List<NavDestinationTab>,
  currentRoute: String?,
  onSelectTab: (String) -> Unit,
) {
  Column {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    NavigationBar(
      containerColor = MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
    ) {
      val reducedMotion = LocalReducedMotion.current
      tabs.forEachIndexed { idx, tab ->
        val selected = currentRoute == tab.route || (currentRoute == Routes.DISCOVER && idx == 0)
        val isScanTab = tab.route == Routes.SCAN
        val iconScale by animateFloatAsState(
          targetValue = if (selected && !reducedMotion) 1.12f else 1f,
          animationSpec = if (reducedMotion) {
            snap()
          } else {
            spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
          },
          label = "bottomNavScale_$idx",
        )
        NavigationBarItem(
          selected = selected,
          onClick = { onSelectTab(tab.route) },
          modifier = Modifier.testTag("nav_tab_${tab.label.lowercase()}"),
          icon = {
            if (isScanTab && !selected) {
              androidx.compose.material3.Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
              ) {
                Icon(
                  imageVector = tab.selectedIcon,
                  contentDescription = tab.label,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).size(22.dp),
                )
              }
            } else {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                modifier = Modifier.graphicsLayer {
                  scaleX = iconScale
                  scaleY = iconScale
                },
              )
            }
          },
          label = {
            Text(
              text = tab.label,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              fontSize = 11.sp,
              fontWeight = if (selected || isScanTab) FontWeight.Bold else FontWeight.Medium,
            )
          },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = if (isScanTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = if (isScanTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        )
      }
    }
  }
}

@Composable
private fun AdaptiveNavigationRail(
  tabs: List<NavDestinationTab>,
  currentRoute: String?,
  onSelectTab: (String) -> Unit,
) {
  NavigationRail(
    containerColor = MaterialTheme.colorScheme.surface,
    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    header = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 8.dp),
      ) {
        androidx.compose.material3.Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.QrCodeScanner,
            contentDescription = "Scan2Money",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(8.dp).size(22.dp),
          )
        }
      }
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(Modifier.height(4.dp))
      val reducedMotion = LocalReducedMotion.current
      tabs.forEachIndexed { idx, tab ->
        val selected = currentRoute == tab.route || (currentRoute == Routes.DISCOVER && idx == 0)
        val iconScale by animateFloatAsState(
          targetValue = if (selected && !reducedMotion) 1.12f else 1f,
          animationSpec = if (reducedMotion) {
            snap()
          } else {
            spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
          },
          label = "railNavScale_$idx",
        )
        val isScanTab = tab.route == Routes.SCAN
        NavigationRailItem(
          selected = selected,
          onClick = { onSelectTab(tab.route) },
          modifier = Modifier.testTag("nav_tab_${tab.label.lowercase()}"),
          icon = {
            if (isScanTab && !selected) {
              androidx.compose.material3.Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
              ) {
                Icon(
                  imageVector = tab.selectedIcon,
                  contentDescription = tab.label,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp).size(22.dp),
                )
              }
            } else {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                modifier = Modifier.graphicsLayer {
                  scaleX = iconScale
                  scaleY = iconScale
                },
              )
            }
          },
          label = {
            Text(
              text = tab.label,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              fontSize = 11.sp,
              fontWeight = if (selected || isScanTab) FontWeight.Bold else FontWeight.Medium,
            )
          },
          colors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = if (isScanTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = if (isScanTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        )
      }
      Spacer(Modifier.height(8.dp))
    }
  }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
  is ComponentActivity -> this
  is ContextWrapper -> baseContext.findComponentActivity()
  else -> null
}

@Composable
internal fun CloudSyncErrorBanner(
  syncError: String,
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
) {
  androidx.compose.material3.Surface(
    color = MaterialTheme.colorScheme.errorContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("cloud_sync_error_banner"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.CloudOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = syncError,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.weight(1f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      androidx.compose.material3.TextButton(
        onClick = onRetry,
        modifier = Modifier.testTag("cloud_sync_retry_button"),
      ) {
        Text("Retry", color = MaterialTheme.colorScheme.error)
      }
      androidx.compose.material3.TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cloud_sync_dismiss_button"),
      ) {
        Text("Hide", color = MaterialTheme.colorScheme.onErrorContainer)
      }
    }
  }
}
