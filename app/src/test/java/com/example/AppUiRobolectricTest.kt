package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdminRole
import com.example.data.model.AdminRoleName
import com.example.data.model.EarningsWallet
import com.example.data.model.PayoutRequest
import com.example.data.model.RewardTransaction
import com.example.data.model.RewardWallet
import com.example.data.model.RewardedAdCompletion
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
import com.example.di.AppContainer
import com.example.ui.components.RewardedAdLoadState
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.EarningsScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.theme.Scan2MoneyTheme
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.ScannerViewModel
import androidx.room.Room
import com.example.data.local.CachedProductEntity
import com.example.data.local.LocalCacheDatabase
import com.example.data.model.ScanRecord
import com.example.data.repository.ScanHistoryRepository
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.viewmodel.ProductDetailViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class AppUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun rewardsScreenDisplaysTotalEarnedPointsAndFiltersLedger() {
    val state = MainUiState(
      wallet = RewardWallet(
        availablePoints = 150L,
        pendingPoints = 50L,
        redeemedPoints = 200L,
        reversedPoints = 70L,
      ),
      transactions = listOf(
        RewardTransaction(
          id = "tx_earn",
          transactionType = TransactionType.RECEIPT_REWARD.name,
          amount = 320L,
          sourceActivity = "Receipt Bonus Alpha",
          status = TransactionStatus.CREDITED.name,
        ),
        RewardTransaction(
          id = "tx_redeem",
          transactionType = TransactionType.REDEMPTION.name,
          amount = 200L,
          sourceActivity = "Grocery Voucher Beta",
          status = TransactionStatus.REDEEMED.name,
        ),
        RewardTransaction(
          id = "tx_rev",
          transactionType = TransactionType.REVERSAL.name,
          amount = 70L,
          sourceActivity = "Audit Reversal Gamma",
          status = TransactionStatus.REVERSED.name,
        ),
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        RewardsScreen(
          uiState = state,
          onSubmitReceipt = {},
          onRedeemVoucher = { _, _ -> },
          onRequestPayout = { _, _, _, _ -> },
          onOpenTransaction = {},
          onSignInRequested = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wallet_total_earned_points")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("420 PTS")

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("rewards_ledger_filter"))
    composeTestRule.onNodeWithTag("rewards_ledger_filter").assertIsDisplayed()

    composeTestRule.onNode(
      hasText("Earned") and hasAnyAncestor(hasTestTag("rewards_ledger_filter")),
    ).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Receipt Bonus Alpha"))
    composeTestRule.onNodeWithText("Receipt Bonus Alpha").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText("Grocery Voucher Beta").fetchSemanticsNodes().isEmpty())

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("rewards_ledger_filter"))
    composeTestRule.onNode(
      hasText("Redemptions") and hasAnyAncestor(hasTestTag("rewards_ledger_filter")),
    ).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Grocery Voucher Beta"))
    composeTestRule.onNodeWithText("Grocery Voucher Beta").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText("Receipt Bonus Alpha").fetchSemanticsNodes().isEmpty())

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("rewards_ledger_filter"))
    composeTestRule.onNode(
      hasText("Reversals") and hasAnyAncestor(hasTestTag("rewards_ledger_filter")),
    ).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Audit Reversal Gamma"))
    composeTestRule.onNodeWithText("Audit Reversal Gamma").assertIsDisplayed()
  }

  @Test
  fun adminConsoleRequiresVerifiedAdminRole() {
    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        AdminConsoleScreen(
          uiState = MainUiState(adminRole = null),
          onBack = {},
          onReviewPayout = { _, _, _ -> },
          onUpdateUserStatus = { _, _, _ -> },
          onCreditBonusPoints = { _, _, _ -> },
          onApproveReceipt = { _, _ -> },
          onRejectReceipt = { _, _ -> },
          onCreateCampaign = { _, _, _, _, _ -> },
          onUpdateCampaignStatus = { _, _ -> },
          onVerifyProduct = {},
          onCompleteDeletion = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Administrative Access Required").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText("Firebase Project & AdMob Config").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun adminConsoleSuperAdminDisplaysProjectConfigAndAllTabs() {
    val state = MainUiState(
      adminRole = AdminRole(
        id = "uid_abir",
        userId = "uid_abir",
        roleName = AdminRoleName.SUPER_ADMIN.name,
        permissions = listOf("USER_MANAGE", "PAYOUT_REVIEW", "RECEIPT_REVIEW", "CAMPAIGN_MANAGE"),
      ),
      allUsers = listOf(
        UserProfile(
          id = "uid_user_1",
          userId = "uid_user_1",
          displayName = "Abir Mahmud",
          countryCode = "US",
          currencyCode = "USD",
          accountStatus = "ACTIVE",
        ),
      ),
      allPayoutRequests = listOf(
        PayoutRequest(
          id = "pay_1",
          userId = "uid_user_1",
          userDisplayName = "Abir Mahmud",
          rewardTitle = "Grocery Voucher",
          pointsAmount = 150L,
        ),
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        AdminConsoleScreen(
          uiState = state,
          onBack = {},
          onReviewPayout = { _, _, _ -> },
          onUpdateUserStatus = { _, _, _ -> },
          onCreditBonusPoints = { _, _, _ -> },
          onApproveReceipt = { _, _ -> },
          onRejectReceipt = { _, _ -> },
          onCreateCampaign = { _, _, _, _, _ -> },
          onUpdateCampaignStatus = { _, _ -> },
          onVerifyProduct = {},
          onCompleteDeletion = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_tab_overview").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_tab_users").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_tab_payouts").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_tab_receipts").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_tab_more").assertIsDisplayed()

    val expectedProjectId = ApplicationProvider.getApplicationContext<Context>().getString(R.string.project_id)
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("admin_project_config_card"))
    composeTestRule.onNodeWithTag("admin_project_config_card").assertIsDisplayed()
    composeTestRule.onNodeWithText(expectedProjectId, substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("abirmahmudm11@gmail.com", substring = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("admin_tab_users").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Registered Users (1)").assertIsDisplayed()
    composeTestRule.onNodeWithText("Abir Mahmud").assertIsDisplayed()

    composeTestRule.onNodeWithTag("admin_tab_payouts").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("All Payout Requests (1)").assertIsDisplayed()
  }

  @Test
  fun scanScreenManualDialogValidatesEmptyInputAndPromoWorks() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)

    var watchedSource: String? = null
    var watchedCode: String? = null
    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { source, code ->
            watchedSource = source
            watchedCode = code
          },
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("enable_camera_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("scanner_manual_entry_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_barcode_error")
      .assertIsDisplayed()
      .assertTextContains("Enter a barcode or QR value first.")

    composeTestRule.onNodeWithTag("manual_barcode_input").performTextInput("PROMO:BONUS100")
    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Promo Code Detected").assertIsDisplayed()
    composeTestRule.onNodeWithTag("scanner_watch_rewarded_ad_button")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals("QR_SCAN", watchedSource)
    assertEquals("BONUS100", watchedCode)
  }

  @Test
  fun adminConsoleMoreTabValidatesCampaignFormInline() {
    val state = MainUiState(
      adminRole = AdminRole(
        id = "uid_abir",
        userId = "uid_abir",
        roleName = AdminRoleName.SUPER_ADMIN.name,
        permissions = listOf("CAMPAIGN_MANAGE"),
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        AdminConsoleScreen(
          uiState = state,
          onBack = {},
          onReviewPayout = { _, _, _ -> },
          onUpdateUserStatus = { _, _, _ -> },
          onCreditBonusPoints = { _, _, _ -> },
          onApproveReceipt = { _, _ -> },
          onRejectReceipt = { _, _ -> },
          onCreateCampaign = { _, _, _, _, _ -> },
          onUpdateCampaignStatus = { _, _ -> },
          onVerifyProduct = {},
          onCompleteDeletion = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_tab_more").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Publish Active Campaign"))
    composeTestRule.onNodeWithText("Publish Active Campaign").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Enter a partner brand name.").assertIsDisplayed()
  }

  @Test
  fun earningsScreenDisplaysBalanceAdHistoryAndWithdrawals() {
    val state = MainUiState(
      earningsWallet = EarningsWallet(
        availableMicros = 1_450_000L, // $1.45
        lifetimeEarnedMicros = 2_450_000L,
        pendingWithdrawalMicros = 1_000_000L,
        withdrawnMicros = 0L,
        adCompletionCount = 4L,
      ),
      adRewards = listOf(
        RewardedAdCompletion(
          id = "ad_1",
          triggerSource = "QR_SCAN",
          scannedCode = "PROMO:BONUS100",
          adValueMicros = 500_000L,
          userShareMicros = 50_000L,
          currencyCode = "USD",
        ),
      ),
      withdrawalRequests = listOf(
        WithdrawalRequest(
          id = "wd_1",
          network = "BEP20",
          asset = "USDT",
          walletAddress = "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
          amountMicros = 1_000_000L,
          status = WithdrawalStatus.PENDING.name,
        ),
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        EarningsScreen(
          uiState = state,
          adLoadState = RewardedAdLoadState.Ready,
          onWatchRewardedAd = {},
          onOpenScan = {},
          onOpenRewards = {},
          onRequestWithdrawal = { _, _ -> },
          onSignInRequested = {},
          isSignedIn = true,
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("earnings_total_balance").assertIsDisplayed().assertTextContains("$1.45")

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("withdrawal_history_section"))
    composeTestRule.onNodeWithText("$1.00 USDT (BEP20)").assertIsDisplayed()
    composeTestRule.onNodeWithText("PENDING").assertIsDisplayed()

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("ad_rewards_history_section"))
    composeTestRule.onNodeWithText("QR Code Scan Reward").assertIsDisplayed()
    composeTestRule.onNodeWithText("+$0.05").assertIsDisplayed()
  }

  @Test
  fun earningsScreenValidatesOneDollarMinimumAndBep20Address() {
    var submittedAddress: String? = null
    var submittedAmountMicros: Long? = null

    val lowBalanceState = MainUiState(
      earningsWallet = EarningsWallet(availableMicros = 500_000L), // $0.50
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        EarningsScreen(
          uiState = lowBalanceState,
          adLoadState = RewardedAdLoadState.Ready,
          onWatchRewardedAd = {},
          onOpenScan = {},
          onOpenRewards = {},
          onRequestWithdrawal = { addr, amt ->
            submittedAddress = addr
            submittedAmountMicros = amt
          },
          onSignInRequested = {},
          isSignedIn = true,
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("withdrawal_submit_button"))
    composeTestRule.onNodeWithTag("withdrawal_address_input")
      .performTextInput("0x71C7656EC7ab88b098defB751B7401B5f6d8976F")
    composeTestRule.onNodeWithTag("withdrawal_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("withdrawal_validation_error")
      .assertIsDisplayed()
      .assertTextContains("Minimum balance of $1.00 USD", substring = true)
    assertEquals(null, submittedAddress)
    assertEquals(null, submittedAmountMicros)
  }

  @Test
  fun earningsScreenSubmitsValidBinanceBep20Withdrawal() {
    var submittedAddress: String? = null
    var submittedAmountMicros: Long? = null

    val eligibleState = MainUiState(
      earningsWallet = EarningsWallet(availableMicros = 2_500_000L), // $2.50
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        EarningsScreen(
          uiState = eligibleState,
          adLoadState = RewardedAdLoadState.Ready,
          onWatchRewardedAd = {},
          onOpenScan = {},
          onOpenRewards = {},
          onRequestWithdrawal = { addr, amt ->
            submittedAddress = addr
            submittedAmountMicros = amt
          },
          onSignInRequested = {},
          isSignedIn = true,
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("withdrawal_submit_button"))

    // Reject invalid address first
    composeTestRule.onNodeWithTag("withdrawal_address_input").performTextInput("0xBAD")
    composeTestRule.onNodeWithTag("withdrawal_submit_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("withdrawal_validation_error")
      .assertIsDisplayed()
      .assertTextContains("BEP-20", substring = true)

    // Enter valid Binance USDT BEP-20 address & amount $1.50
    val validAddress = "0x71C7656EC7ab88b098defB751B7401B5f6d8976F"
    composeTestRule.onNodeWithTag("withdrawal_address_input").performTextClearance()
    composeTestRule.onNodeWithTag("withdrawal_address_input").performTextInput(validAddress)
    composeTestRule.onNodeWithTag("withdrawal_amount_input").performTextClearance()
    composeTestRule.onNodeWithTag("withdrawal_amount_input").performTextInput("1.50")
    composeTestRule.onNodeWithTag("withdrawal_submit_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(validAddress, submittedAddress)
    assertEquals(1_500_000L, submittedAmountMicros)
  }

  @Test
  fun lightModeRendersHomeAndEarningsWithExtendedLightColors() {
    var observedDarkFlag: Boolean? = null
    val state = MainUiState(
      earningsWallet = EarningsWallet(availableMicros = 2_100_000L),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        observedDarkFlag = com.example.ui.theme.LocalExtendedColors.current.isDark
        com.example.ui.screens.HomeScreen(
          uiState = state,
          onOpenScan = {},
          onRescan = {},
          onOpenDiscover = {},
          onOpenEarnings = {},
          onWatchRewardedAd = {},
          onOpenRewards = {},
          onOpenReceiptSubmit = {},
          onOpenProduct = {},
          onOpenNotifications = {},
          onOpenScanHistory = {},
          onOpenAdmin = {},
          onSignInRequested = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(false, observedDarkFlag)
    composeTestRule.onNodeWithTag("home_earnings_balance_value")
      .assertIsDisplayed()
      .assertTextContains("$2.10")
    composeTestRule.onNodeWithTag("home_scan_item_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_open_earnings_button").assertIsDisplayed()
  }

  @Test
  fun onboardingScreenRendersCompactWhiteModeByDefault() {
    var darkModeActive: Boolean? = null
    var completedCountry: String? = null

    composeTestRule.setContent {
      Scan2MoneyTheme(reducedMotion = true) {
        darkModeActive = com.example.ui.theme.LocalExtendedColors.current.isDark
        com.example.ui.screens.OnboardingScreen(
          selectedCountryCode = "US",
          reducedMotion = true,
          onComplete = { completedCountry = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(false, darkModeActive)
    composeTestRule.onNodeWithText("Live Barcode & QR Radar").assertIsDisplayed()

    composeTestRule.onNodeWithTag("onboarding_step_tab_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("10% Share on Every Ad").assertIsDisplayed()

    composeTestRule.onNodeWithTag("onboarding_market_GB").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("onboarding_continue_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals("GB", completedCountry)
  }

  @Test
  fun authScreenTriggersGoogleSignInAndGuestMode() {
    var googleClicked = false
    var guestClicked = false

    composeTestRule.setContent {
      Scan2MoneyTheme(reducedMotion = true) {
        com.example.ui.screens.AuthScreen(
          isSigningIn = false,
          onGoogleSignIn = { googleClicked = true },
          onContinueGuest = { guestClicked = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Protected by Google Sign-In").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(googleClicked)

    composeTestRule.onNodeWithTag("continue_guest_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(guestClicked)
  }

  @Test
  fun profileScreenTogglesDarkAppearanceSwitch() {
    var toggledTo: Boolean? = null
    val lightState = MainUiState(
      preferences = com.example.data.model.AppPreferences(darkThemeEnabled = false),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.ProfileScreen(
          uiState = lightState,
          onOpenScanHistory = {},
          onOpenNotifications = {},
          onOpenCountryLanguage = {},
          onOpenPrivacy = {},
          onOpenTerms = {},
          onOpenHelp = {},
          onOpenAdmin = {},
          onToggleDarkTheme = { toggledTo = it },
          onToggleReducedMotion = {},
          onSignIn = {},
          onSignOut = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("profile_dark_theme_switch"))
    composeTestRule.onNodeWithText("Clean white light theme").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_dark_theme_switch").performClick()
    composeTestRule.waitForIdle()
    assertEquals(true, toggledTo)
  }

  @Test
  fun aboutScreenDisplaysVersionPrivacyPolicyAndSupportActions() {
    var privacyClicked = false
    var termsClicked = false
    var helpClicked = false
    var backClicked = false
    var copiedMessage: String? = null

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.AboutScreen(
          onBack = { backClicked = true },
          onOpenPrivacyPolicy = { privacyClicked = true },
          onOpenTerms = { termsClicked = true },
          onOpenHelp = { helpClicked = true },
          onShowMessage = { copiedMessage = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("about_version_text")
      .assertIsDisplayed()
      .assertTextContains("Version ${BuildConfig.VERSION_NAME}", substring = true)

    composeTestRule.onNodeWithTag("about_privacy_policy_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue(privacyClicked)

    composeTestRule.onNodeWithTag("about_terms_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue(termsClicked)

    composeTestRule.onNodeWithTag("about_help_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue(helpClicked)

    composeTestRule.onNodeWithTag("about_support_email_text")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("abirmahmudm11@gmail.com", substring = true)

    composeTestRule.onNodeWithTag("about_copy_support_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals("Copied abirmahmudm11@gmail.com", copiedMessage)

    composeTestRule.onNodeWithTag("about_back_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(backClicked)
  }

  @Test
  fun tutorialScreenStepsThroughAllFiveStepsAndCompletes() {
    var completed = false
    var launchedRoute: String? = null
    var backClicked = false

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.TutorialScreen(
          reducedMotion = true,
          onBack = { backClicked = true },
          onComplete = { completed = true },
          onLaunchRoute = { launchedRoute = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_step_counter")
      .assertIsDisplayed()
      .assertTextContains("Step 1 of 5")
    composeTestRule.onNodeWithTag("tutorial_step_title")
      .assertTextContains("Scan Any Product Barcode or QR")

    // Test "Try Live Scanner" action on step 1
    composeTestRule.onNodeWithTag("tutorial_try_action_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.ui.navigation.Routes.SCAN, launchedRoute)

    // Advance with Next button and test Previous
    composeTestRule.onNodeWithTag("tutorial_next_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_step_counter").assertTextContains("Step 2 of 5")

    composeTestRule.onNodeWithTag("tutorial_prev_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_step_counter").assertTextContains("Step 1 of 5")

    // Jump straight to step 5 via pill and complete tutorial
    composeTestRule.onNodeWithTag("tutorial_step_pill_4").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_step_counter").assertTextContains("Step 5 of 5")
    composeTestRule.onNodeWithTag("tutorial_step_title")
      .assertTextContains("Cash Out via Binance USDT (BEP-20)")

    composeTestRule.onNodeWithTag("tutorial_next_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(completed)

    composeTestRule.onNodeWithTag("tutorial_back_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(backClicked)
  }

  @Test
  fun homeScreenShowsNewUserTutorialBannerUntilCompleted() {
    var startClicked = false
    var dismissClicked = false
    val state = MainUiState(
      preferences = com.example.data.model.AppPreferences(tutorialCompleted = false),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.HomeScreen(
          uiState = state,
          onOpenScan = {},
          onRescan = {},
          onOpenDiscover = {},
          onOpenEarnings = {},
          onWatchRewardedAd = {},
          onOpenRewards = {},
          onOpenReceiptSubmit = {},
          onOpenProduct = {},
          onOpenNotifications = {},
          onOpenScanHistory = {},
          onOpenAdmin = {},
          onSignInRequested = {},
          onOpenTutorial = { startClicked = true },
          onDismissTutorial = { dismissClicked = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_tutorial_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_start_tutorial_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(startClicked)

    composeTestRule.onNodeWithTag("home_dismiss_tutorial_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(dismissClicked)
  }

  @Test
  fun tutorialScreenSkipButtonCompletesImmediatelyAndStep5LaunchesEarnings() {
    var completed = false
    var launchedRoute: String? = null

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.TutorialScreen(
          reducedMotion = true,
          onBack = {},
          onComplete = { completed = true },
          onLaunchRoute = { launchedRoute = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_step_pill_4").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_try_action_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.ui.navigation.Routes.EARNINGS, launchedRoute)

    composeTestRule.onNodeWithTag("tutorial_skip_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(completed)
  }

  @Test
  fun scanScreenDecodesWifiQrAndHomeQuickSearchDispatchesQuery() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          adLoadState = RewardedAdLoadState.Unavailable("Offline"),
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { _, _ -> },
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_manual_entry_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_barcode_input")
      .performTextInput("WIFI:T:WPA;S:ShopWiFi;P:scan2026;;")
    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Wi-Fi QR Network").assertIsDisplayed()
    composeTestRule.onNodeWithText("SSID: ShopWiFi").assertIsDisplayed()
    composeTestRule.onNodeWithTag("scanner_watch_rewarded_ad_button")
      .assertTextContains("Retry Rewarded Ad (+10% Share)")
  }

  @Test
  fun homeScreenQuickSearchSubmitsToCatalog() {
    var searchedQuery: String? = null
    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.HomeScreen(
          uiState = MainUiState(),
          onOpenScan = {},
          onRescan = {},
          onOpenDiscover = {},
          onOpenRewards = {},
          onOpenReceiptSubmit = {},
          onOpenProduct = {},
          onOpenNotifications = {},
          onOpenScanHistory = {},
          onOpenAdmin = {},
          onSignInRequested = {},
          onSearchCatalog = { searchedQuery = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("home_quick_search_input"))
    composeTestRule.onNodeWithTag("home_quick_search_input").performTextInput("Nutella")
    composeTestRule.onNodeWithTag("home_quick_search_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("Nutella", searchedQuery)
  }

  @Test
  fun scanScreenAutoTriggersRewardedAdAfterSuccessfulScanAndDisplaysQrProductCard() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)

    var autoAdSource: String? = null
    var autoAdCode: String? = null
    var toggledAutoAd: Boolean? = null

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          adLoadState = RewardedAdLoadState.Ready,
          autoRewardedAdOnScan = true,
          isSignedIn = true,
          onToggleAutoRewardedAd = { toggledAutoAd = it },
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { source, code ->
            autoAdSource = source
            autoAdCode = code
          },
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_ad_status_pill")
      .assertIsDisplayed()
      .assertTextContains("Rewarded Ad Ready (+10%)")
    composeTestRule.onNodeWithTag("scanner_auto_ad_toggle")
      .assertIsDisplayed()
      .assertTextContains("Auto-Ad On")
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(false, toggledAutoAd)

    composeTestRule.onNodeWithTag("scanner_manual_entry_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_barcode_input")
      .performTextInput("https://world.openfoodfacts.org/product/3017620422003")
    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("QR Product Link").assertIsDisplayed()
    composeTestRule.onNodeWithTag("scanner_qr_linked_product_card").assertIsDisplayed()
    assertEquals("QR_SCAN", autoAdSource)
    assertEquals("https://world.openfoodfacts.org/product/3017620422003", autoAdCode)
  }

  @Test
  fun scanHistoryRepositoryPersistsRichDetailsInRoomAndDisplaysMetadataChips() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, LocalCacheDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = ScanHistoryRepository(db.scanHistoryDao())
      val savedList: List<ScanRecord>
      val searchedList: List<ScanRecord>
      val latestByBarcode: ScanRecord?
      val totalCount: Int

      runBlocking {
        repo.saveScan(
          userId = "guest_1",
          barcodeValue = "3017620422003",
          barcodeFormat = "EAN_13",
          productName = "Nutella Hazelnut Spread",
          brand = "Ferrero",
          category = "Spreads",
          description = "Hazelnut cocoa spread",
          imageUrl = "",
          dataProvider = "Open Food Facts",
          verificationStatus = "VERIFIED",
          scanResult = "MATCHED",
          scannedAtMs = 1_700_000_000_000L,
          quantity = "400 g",
          nutriscoreGrade = "E",
          ecoscoreGrade = "C",
          packaging = "Glass jar",
          stores = "Walmart, Target",
        )
        savedList = repo.observeHistory().first()
        searchedList = repo.searchHistory("Spreads").first()
        latestByBarcode = repo.findLatestByBarcode("3017620422003")
        totalCount = repo.observeScanCount().first()
      }

      assertEquals(1, totalCount)
      assertEquals(1, savedList.size)
      assertEquals(1, searchedList.size)
      assertNotNull(latestByBarcode)
      assertEquals("C", latestByBarcode?.ecoscoreGrade)
      assertEquals("Glass jar", latestByBarcode?.packaging)
      assertEquals("Walmart, Target", latestByBarcode?.stores)

      composeTestRule.setContent {
        Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
          ScanHistoryScreen(
            uiState = MainUiState(
              recentScans = savedList,
              localScanHistory = savedList,
            ),
            onBack = {},
            onOpenScanItem = {},
            onRescan = {},
            onDeleteEntry = {},
            onClearAll = {},
            onOpenScan = {},
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNode(hasScrollToNodeAction())
        .performScrollToNode(hasTestTag("history_item_3017620422003"))
      composeTestRule.onNodeWithTag("history_item_3017620422003").assertIsDisplayed()
      composeTestRule.onNodeWithText("Nutella Hazelnut Spread").assertIsDisplayed()
      composeTestRule.onNodeWithText("Eco-Score: C").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithText("Stores: Walmart, Target").performScrollTo().assertIsDisplayed()
    } finally {
      db.close()
    }
  }

  @Test
  fun productDetailScreenDispatchesShareIntentAndScanScreenTogglesBeepSound() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    runBlocking {
      container.localDatabase.cachedProductDao().upsertAll(
        listOf(
          CachedProductEntity(
            barcode = "3017620422003",
            name = "Nutella Hazelnut Spread",
            brand = "Ferrero",
            category = "Spreads",
            description = "Rich hazelnut chocolate spread",
            imageUrl = "",
            manufacturer = "Ferrero",
            countryOfOrigin = "IT",
            dataProvider = "Open Food Facts",
            attributionText = "Open Food Facts (ODbL)",
            verificationStatus = "VERIFIED",
            submittedBy = "system",
            updatedAtMs = System.currentTimeMillis(),
          ),
        ),
      )
    }

    val scannerViewModel = ScannerViewModel(container)
    val productDetailViewModel = ProductDetailViewModel(container)
    val showProductDetail = androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        if (!showProductDetail.value) {
          ScanScreen(
            scannerViewModel = scannerViewModel,
            scanContext = null,
            reducedMotion = true,
            onClearScanContext = {},
            onOpenProductDetail = {},
            onOpenHistory = {},
            onOpenRewardsOrPromo = {},
            onWatchRewardedAdForScan = { _, _ -> },
            onShowMessage = {},
          )
        } else {
          ProductDetailScreen(
            barcode = "3017620422003",
            mainUiState = MainUiState(),
            productDetailViewModel = productDetailViewModel,
            onBack = {},
            onOpenOfferDetail = { _, _ -> },
            onOpenReceiptSubmit = {},
            onSignInRequested = {},
            onShowMessage = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_sound_toggle_button")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()

    showProductDetail.value = true
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(timeoutMillis = 12_000L) {
      composeTestRule.onAllNodesWithText("Nutella", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("product_share_icon_button")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()

    val appShadow = Shadows.shadowOf(context as Application)
    val chooserIntent = appShadow.nextStartedActivity
    assertNotNull(chooserIntent)
    assertEquals(Intent.ACTION_CHOOSER, chooserIntent?.action)
    @Suppress("DEPRECATION")
    val wrappedSendIntent = chooserIntent?.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
    assertNotNull(wrappedSendIntent)
    assertEquals(Intent.ACTION_SEND, wrappedSendIntent?.action)
    assertEquals("text/plain", wrappedSendIntent?.type)
    val sharedText = wrappedSendIntent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
    assertTrue(sharedText.contains("3017620422003"))
    assertTrue(sharedText.contains("Nutella"))
  }

  @Test
  fun scanScreenFlashlightFabAndCopyToClipboardPersistsRoomScan() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)
    val messages = mutableListOf<String>()

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { _, _ -> },
          onShowMessage = { messages += it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_flashlight_fab")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue(messages.any { it.contains("flashlight", ignoreCase = true) })

    composeTestRule.onNodeWithTag("scanner_manual_entry_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_barcode_input").performTextInput("PROMO:SAVE50")
    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("scanner_copy_to_clipboard_button")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("Copy to Clipboard")
      .performClick()
    composeTestRule.waitForIdle()

    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clipText = cm.primaryClip?.getItemAt(0)?.text?.toString()
    assertEquals("SAVE50", clipText)
    assertTrue(messages.any { it.contains("SAVE50") && it.contains("clipboard", ignoreCase = true) })

    val storedScans = runBlocking { container.scanHistoryRepository.observeHistory().first() }
    assertTrue(storedScans.any { it.barcodeValue == "PROMO:SAVE50" && it.productName.contains("SAVE50") })
  }

  @Test
  fun scanHistoryScreenFiltersByKeywordAndDateRange() {
    val nowMs = System.currentTimeMillis()
    val oldMs = nowMs - 40L * 86_400_000L
    val scans = listOf(
      ScanRecord(
        id = "local_1",
        localHistoryId = 1L,
        barcodeValue = "3017620422003",
        barcodeFormat = "EAN_13",
        productName = "Nutella Hazelnut Spread",
        brand = "Ferrero",
        category = "Spreads",
        scanResult = "MATCHED",
        localTimestampMs = nowMs,
      ),
      ScanRecord(
        id = "local_2",
        localHistoryId = 2L,
        barcodeValue = "5449000000996",
        barcodeFormat = "EAN_13",
        productName = "Classic Sparkling Cola",
        brand = "Coca-Cola",
        category = "Beverages",
        scanResult = "MATCHED",
        localTimestampMs = oldMs,
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanHistoryScreen(
          uiState = MainUiState(
            recentScans = scans,
            localScanHistory = scans,
          ),
          onBack = {},
          onOpenScanItem = {},
          onRescan = {},
          onDeleteEntry = {},
          onClearAll = {},
          onOpenScan = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Nutella Hazelnut Spread").assertIsDisplayed()
    composeTestRule.onNodeWithText("Classic Sparkling Cola").assertIsDisplayed()

    // Filter by Today date chip
    composeTestRule.onNodeWithTag("history_date_filter_today").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Nutella Hazelnut Spread").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText("Classic Sparkling Cola").fetchSemanticsNodes().isEmpty())

    // Reset back to All Time
    composeTestRule.onNodeWithTag("history_date_filter_all").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Classic Sparkling Cola").assertIsDisplayed()

    // Search by keyword
    composeTestRule.onNodeWithTag("history_search_input").performTextInput("Cola")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Classic Sparkling Cola").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText("Nutella Hazelnut Spread").fetchSemanticsNodes().isEmpty())

    // Clear search restores both items
    composeTestRule.onNodeWithTag("history_clear_search_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Nutella Hazelnut Spread").assertIsDisplayed()
  }

  @Test
  fun qrGeneratorScreenValidatesEncodesCopiesAndSharesQrCode() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val messages = mutableListOf<String>()

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.QrGeneratorScreen(
          onBack = {},
          onShowMessage = { messages += it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("qr_generator_empty_state").assertIsDisplayed()

    // Blank submission shows inline validation error
    composeTestRule.onNodeWithTag("qr_generator_generate_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("qr_generator_error")
      .assertTextContains("Enter text or a URL to generate a QR code.")

    // Enter URL and generate QR code
    val urlPayload = "https://scan2money.app/offer/42"
    composeTestRule.onNodeWithTag("qr_generator_input").performTextInput(urlPayload)
    composeTestRule.onNodeWithTag("qr_generator_generate_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("qr_generator_preview_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("qr_generator_qr_image").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("qr_generator_encoded_text").assertTextContains(urlPayload)

    // Copy text writes to ClipboardManager
    composeTestRule.onNodeWithTag("qr_generator_copy_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    assertEquals(urlPayload, cm.primaryClip?.getItemAt(0)?.text?.toString())

    // Share QR launches ACTION_CHOOSER wrapping ACTION_SEND
    composeTestRule.onNodeWithTag("qr_generator_share_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    val chooser = Shadows.shadowOf(context as Application).nextStartedActivity
    assertNotNull(chooser)
    assertEquals(Intent.ACTION_CHOOSER, chooser?.action)
    @Suppress("DEPRECATION")
    val sendIntent = chooser?.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
    assertNotNull(sendIntent)
    assertEquals(Intent.ACTION_SEND, sendIntent?.action)
    assertEquals(urlPayload, sendIntent?.getStringExtra(Intent.EXTRA_TEXT))
  }

  @Test
  fun scanResultDialogShareButtonDispatchesScannedContentIntent() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { _, _ -> },
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_manual_entry_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_barcode_input").performTextInput("PROMO:SHARE99")
    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("scanner_share_result_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()

    val chooser = Shadows.shadowOf(context as Application).nextStartedActivity
    assertNotNull(chooser)
    assertEquals(Intent.ACTION_CHOOSER, chooser?.action)
    @Suppress("DEPRECATION")
    val sendIntent = chooser?.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
    assertNotNull(sendIntent)
    assertEquals(Intent.ACTION_SEND, sendIntent?.action)
    assertEquals("text/plain", sendIntent?.type)
    assertTrue(sendIntent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("PROMO:SHARE99"))
  }

  @Test
  fun scanScreenAutoOpensDetectedWebUrlWhenSettingEnabled() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          autoOpenQrUrls = true,
          scanBeepEnabled = true,
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { _, _ -> },
          onShowMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_manual_entry_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manual_barcode_input")
      .performTextInput("https://world.openfoodfacts.org/product/3017620422003")
    composeTestRule.onNodeWithTag("manual_barcode_submit_button").performClick()
    composeTestRule.waitForIdle()

    val launched = Shadows.shadowOf(context as Application).nextStartedActivity
    assertNotNull(launched)
    assertEquals(Intent.ACTION_VIEW, launched?.action)
    assertEquals(
      "https://world.openfoodfacts.org/product/3017620422003",
      launched?.dataString,
    )
  }

  @Test
  fun qrGeneratorScreenDisplaysAndTriggersSaveToGallery() {
    val messages = mutableListOf<String>()
    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.QrGeneratorScreen(
          onBack = {},
          onShowMessage = { messages += it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("qr_generator_input").performTextInput("https://scan2money.app/save")
    composeTestRule.onNodeWithTag("qr_generator_generate_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("qr_generator_export_gallery_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()

    assertTrue(messages.any { it.contains("Gallery", ignoreCase = true) })
  }

  @Test
  fun profileScreenTogglesBeepAutoOpenAndDailyReminderWithSchedulerLogic() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    var beepSet: Boolean? = null
    var autoOpenSet: Boolean? = null
    var reminderConfig: Triple<Boolean, Int, Int>? = null
    var testReminderTriggered = false

    val state = MainUiState(
      preferences = com.example.data.model.AppPreferences(
        scanBeepEnabled = true,
        autoOpenQrUrls = false,
        dailyReminderEnabled = true,
        dailyReminderHour = 19,
        dailyReminderMinute = 0,
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.ProfileScreen(
          uiState = state,
          onOpenScanHistory = {},
          onOpenNotifications = {},
          onOpenCountryLanguage = {},
          onOpenPrivacy = {},
          onOpenTerms = {},
          onOpenHelp = {},
          onOpenAdmin = {},
          onToggleDarkTheme = {},
          onToggleReducedMotion = {},
          onToggleScanBeep = { beepSet = it },
          onToggleAutoOpenQrUrls = { autoOpenSet = it },
          onToggleDailyReminder = { en, h, m -> reminderConfig = Triple(en, h, m) },
          onSendReminderNow = { testReminderTriggered = true },
          onSignIn = {},
          onSignOut = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("profile_scanner_reminders_card"))

    composeTestRule.onNodeWithTag("profile_scan_beep_switch").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(false, beepSet)

    composeTestRule.onNodeWithTag("profile_auto_open_url_switch").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(true, autoOpenSet)

    composeTestRule.onNodeWithTag("profile_reminder_preset_9_0").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(Triple(true, 9, 0), reminderConfig)

    composeTestRule.onNodeWithTag("profile_test_reminder_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(testReminderTriggered)

    assertEquals(
      "7:00 PM",
      com.example.notifications.DailyReminderScheduler.formatTimeLabel(19, 0),
    )
    val now = 1_700_000_000_000L
    val nextTrigger = com.example.notifications.DailyReminderScheduler.computeNextTriggerMillis(19, 0, now)
    assertTrue(nextTrigger > now)
    assertTrue(com.example.notifications.DailyReminderScheduler.sendReminderNotificationNow(app))
  }

  @Test
  @Config(sdk = [35], qualifiers = "w320dp-h568dp-mdpi")
  fun narrowPhoneQualifiersRenderAllPrimaryScreensWithoutOverflow() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)
    val state = MainUiState(
      earningsWallet = EarningsWallet(availableMicros = 1_250_000L, lifetimeEarnedMicros = 2_500_000L, adCompletionCount = 5L),
      wallet = RewardWallet(availablePoints = 420L, pendingPoints = 30L, redeemedPoints = 100L),
    )
    val pageState = androidx.compose.runtime.mutableIntStateOf(0)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        when (pageState.intValue) {
          0 -> com.example.ui.screens.HomeScreen(
            uiState = state,
            onOpenScan = {},
            onRescan = {},
            onOpenDiscover = {},
            onOpenRewards = {},
            onOpenReceiptSubmit = {},
            onOpenProduct = {},
            onOpenNotifications = {},
            onOpenScanHistory = {},
            onOpenAdmin = {},
            onSignInRequested = {},
          )
          1 -> com.example.ui.screens.TutorialScreen(
            reducedMotion = true,
            onBack = {},
            onComplete = {},
            onLaunchRoute = {},
          )
          2 -> EarningsScreen(
            uiState = state,
            adLoadState = RewardedAdLoadState.Ready,
            onWatchRewardedAd = {},
            onOpenScan = {},
            onOpenRewards = {},
            onRequestWithdrawal = { _, _ -> },
            onSignInRequested = {},
          )
          3 -> RewardsScreen(
            uiState = state,
            onSubmitReceipt = {},
            onRedeemVoucher = { _, _ -> },
            onRequestPayout = { _, _, _, _ -> },
            onOpenTransaction = {},
            onSignInRequested = {},
          )
          else -> ScanScreen(
            scannerViewModel = scannerViewModel,
            scanContext = null,
            reducedMotion = true,
            onClearScanContext = {},
            onOpenProductDetail = {},
            onOpenHistory = {},
            onOpenRewardsOrPromo = {},
            onWatchRewardedAdForScan = { _, _ -> },
            onShowMessage = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_earnings_balance_value").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_scan_item_button").performScrollTo().assertIsDisplayed()

    composeTestRule.runOnUiThread { pageState.intValue = 1 }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutorial_step_pill_4").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_step_counter").assertTextContains("Step 5 of 5")

    composeTestRule.runOnUiThread { pageState.intValue = 2 }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("earnings_watch_ad_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("withdrawal_submit_button"))
    composeTestRule.onNodeWithTag("withdrawal_submit_button").assertIsDisplayed()

    composeTestRule.runOnUiThread { pageState.intValue = 3 }
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("rewards_log_receipt_button"))
    composeTestRule.onNodeWithTag("rewards_log_receipt_button").assertIsDisplayed()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("rewards_request_payout_button"))
    composeTestRule.onNodeWithTag("rewards_request_payout_button").assertIsDisplayed()

    composeTestRule.runOnUiThread { pageState.intValue = 4 }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_manual_entry_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(sdk = [35], qualifiers = "w840dp-h1000dp-xxhdpi")
  fun tabletQualifiersRenderTwoPaneAndExpandedLayoutsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val scannerViewModel = ScannerViewModel(container)
    val state = MainUiState(
      earningsWallet = EarningsWallet(availableMicros = 3_400_000L, adCompletionCount = 12L),
      wallet = RewardWallet(availablePoints = 850L),
    )
    val pageState = androidx.compose.runtime.mutableIntStateOf(0)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        if (pageState.intValue == 0) {
          com.example.ui.screens.HomeScreen(
            uiState = state,
            onOpenScan = {},
            onRescan = {},
            onOpenDiscover = {},
            onOpenRewards = {},
            onOpenReceiptSubmit = {},
            onOpenProduct = {},
            onOpenNotifications = {},
            onOpenScanHistory = {},
            onOpenAdmin = {},
            onSignInRequested = {},
          )
        } else {
          ScanScreen(
            scannerViewModel = scannerViewModel,
            scanContext = null,
            reducedMotion = true,
            onClearScanContext = {},
            onOpenProductDetail = {},
            onOpenHistory = {},
            onOpenRewardsOrPromo = {},
            onWatchRewardedAdForScan = { _, _ -> },
            onShowMessage = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_earnings_balance_value").assertIsDisplayed()

    composeTestRule.runOnUiThread { pageState.intValue = 1 }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_manual_entry_button").assertIsDisplayed()
  }

  @Test
  fun cloudSyncErrorBannerInvokesRetryAndHideCallbacks() {
    var retried = false
    var dismissed = false

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        CloudSyncErrorBanner(
          syncError = "Missing or insufficient Firestore permissions.",
          onRetry = { retried = true },
          onDismiss = { dismissed = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cloud_sync_error_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("cloud_sync_retry_button").performClick()
    composeTestRule.onNodeWithTag("cloud_sync_dismiss_button").performClick()
    assertTrue(retried)
    assertTrue(dismissed)
  }

  @Test
  fun mainAppViewModelCancelSignInAndGuestModeResetSigningInState() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val vm = com.example.ui.viewmodel.MainAppViewModel(container)

    vm.cancelSignIn()
    assertEquals(false, vm.uiState.value.isSigningIn)
    assertEquals(null, vm.uiState.value.authError)

    vm.enterGuestMode()
    assertEquals(false, vm.uiState.value.isSigningIn)
    assertEquals(null, vm.uiState.value.cloudSyncError)
    vm.clearCloudSyncError()
    assertEquals(null, vm.uiState.value.cloudSyncError)
  }

  @Test
  fun mainAppViewModelEnterGuestModeWithCountryPersistsRegionAndGuestPrefs() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val vm = com.example.ui.viewmodel.MainAppViewModel(container)

    vm.enterGuestMode("JP")
    val future = java.util.concurrent.CompletableFuture.supplyAsync {
      runBlocking {
        kotlinx.coroutines.withTimeout(15_000L) {
          container.preferencesDataStore.preferencesFlow.first {
            it.onboardingCompleted && it.guestMode && it.countryCode == "JP"
          }
        }
      }
    }
    val deadline = System.currentTimeMillis() + 15_000L
    while (!future.isDone && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(25L)
    }
    val prefs = future.get(2L, java.util.concurrent.TimeUnit.SECONDS)
    assertEquals("JP", prefs.countryCode)
    assertTrue(prefs.onboardingCompleted)
    assertTrue(prefs.guestMode)
  }

  @Test
  fun discoverScreenDisplaysHoistedSearchQueryAndResultsFromHomeSearch() {
    val nutella = com.example.data.model.CatalogProduct(
      barcode = "3017620422003",
      name = "Nutella Hazelnut Spread",
      brand = "Ferrero",
      category = "Spreads",
    )
    val cachedOther = com.example.data.model.CatalogProduct(
      barcode = "5449000000996",
      name = "Classic Cola",
      brand = "Coca-Cola",
      category = "Beverages",
    )
    val state = MainUiState(
      catalogSearchQuery = "Nutella",
      catalogCategoryLabel = "All",
      searchResults = listOf(nutella),
      cachedCatalog = listOf(cachedOther),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.DiscoverScreen(
          uiState = state,
          onQueryChange = {},
          onSearch = {},
          onOpenProduct = {},
          onOpenScan = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Nutella Hazelnut Spread").assertIsDisplayed()
    composeTestRule.onNodeWithText("Results (1)").assertIsDisplayed()
    assertTrue(composeTestRule.onAllNodesWithText("Classic Cola").fetchSemanticsNodes().isEmpty())
  }

  @Test
  @Config(sdk = [35], qualifiers = "w320dp-h568dp-mdpi")
  fun rewardsScreenRendersVoucherCardsAndLongTitlesWithoutClippingBadges() {
    val state = MainUiState(
      wallet = RewardWallet(availablePoints = 500L),
      payoutRequests = listOf(
        PayoutRequest(
          id = "p_long",
          userId = "u_1",
          rewardTitle = "Supermarket Seasonal Loyalty Partner Promo Voucher",
          pointsAmount = 250L,
          payoutMethod = com.example.data.model.PayoutMethod.GIFT_VOUCHER.name,
          destinationHandle = "shopper@example.com",
          status = com.example.data.model.PayoutStatus.APPROVED.name,
        ),
      ),
      receipts = listOf(
        com.example.data.model.ReceiptSubmission(
          id = "r_long",
          userId = "u_1",
          storeName = "Neighborhood Organic Grocery & Bakery Flagship Store",
          transactionDate = "2026-12-01",
          currencyCode = "USD",
          totalAmount = 24.5,
          receiptReference = "INV-8821",
          reviewStatus = com.example.data.model.ReceiptReviewStatus.PENDING.name,
        ),
      ),
    )
    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        RewardsScreen(
          uiState = state,
          onSubmitReceipt = {},
          onRedeemVoucher = { _, _ -> },
          onRequestPayout = { _, _, _, _ -> },
          onOpenTransaction = {},
          onSignInRequested = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Grocery Partner Voucher"))
    composeTestRule.onNodeWithText("Grocery Partner Voucher").assertIsDisplayed()

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("APPROVED"))
    composeTestRule.onNodeWithText("APPROVED").assertIsDisplayed()

    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Pending Review"))
    composeTestRule.onNodeWithText("Pending Review").assertIsDisplayed()
  }

  @Test
  fun credentialManagerAuthValidatesConfigAndMapsDiagnosticErrors() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val webClientId = context.getString(R.string.default_web_client_id).trim()
    assertTrue("default_web_client_id must be generated and non-blank", webClientId.endsWith(".apps.googleusercontent.com"))

    val app = com.google.firebase.FirebaseApp.getApps(context).firstOrNull()
      ?: com.google.firebase.FirebaseApp.initializeApp(context)!!
    val credentialAuth = com.example.auth.CredentialManagerAuth(
      com.google.firebase.auth.FirebaseAuth.getInstance(app),
    )

    val nonActivityResult = kotlinx.coroutines.runBlocking {
      credentialAuth.signInWithGoogle(context)
    }
    assertTrue(nonActivityResult.isFailure)
    assertTrue(
      nonActivityResult.exceptionOrNull()?.message.orEmpty().contains("foreground screen", ignoreCase = true),
    )

    val devErrMsg = credentialAuth.mapGetCredentialException(
      androidx.credentials.exceptions.GetCredentialCustomException("TYPE", "10: DEVELOPER_ERROR"),
    )
    assertTrue(devErrMsg.contains("SHA-1", ignoreCase = true))

    val cancelMsg = credentialAuth.mapGetCredentialException(
      androidx.credentials.exceptions.GetCredentialCustomException("TYPE", "16: Caller cancelled"),
    )
    assertTrue(cancelMsg.contains("cancelled", ignoreCase = true))

    val disabledProviderMsg = credentialAuth.mapFirebaseAuthExceptionMessage(
      com.google.firebase.auth.FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "Operation not allowed"),
    )
    assertTrue(disabledProviderMsg.contains("Firebase Console", ignoreCase = true))

    val apiDevErrMsg = credentialAuth.mapApiExceptionMessage(
      com.google.android.gms.common.api.ApiException(
        com.google.android.gms.common.api.Status(com.google.android.gms.common.api.CommonStatusCodes.DEVELOPER_ERROR),
      ),
    )
    assertTrue(apiDevErrMsg.contains("SHA-1", ignoreCase = true))
  }

  @Test
  fun backgroundWorkSchedulerEnqueuesPeriodicAndImmediateWork() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val workConfig = androidx.work.Configuration.Builder()
      .setMinimumLoggingLevel(android.util.Log.DEBUG)
      .build()
    androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(context, workConfig)

    val periodicScheduled = com.example.workers.BackgroundWorkScheduler.schedulePeriodicSync(context)
    assertTrue("Periodic WorkManager sync should schedule cleanly", periodicScheduled)

    val workManager = androidx.work.WorkManager.getInstance(context)
    val periodicInfos = workManager
      .getWorkInfosForUniqueWork(com.example.workers.BackgroundWorkScheduler.PERIODIC_SYNC_WORK_NAME)
      .get()
    assertEquals(1, periodicInfos.size)
    assertEquals(androidx.work.WorkInfo.State.ENQUEUED, periodicInfos.first().state)

    val immediateQueued = com.example.workers.BackgroundWorkScheduler.triggerImmediateSync(context)
    assertTrue("Immediate WorkManager sync should enqueue cleanly", immediateQueued)

    val immediateInfos = workManager
      .getWorkInfosForUniqueWork(com.example.workers.BackgroundWorkScheduler.IMMEDIATE_SYNC_WORK_NAME)
      .get()
    assertEquals(1, immediateInfos.size)
    assertEquals(androidx.work.WorkInfo.State.ENQUEUED, immediateInfos.first().state)

    com.example.workers.BackgroundSyncStatusStore.recordSuccess(context, cachedProductCount = 24)
    val hydrated = com.example.workers.BackgroundSyncStatusStore.snapshotFlow.value
    assertEquals(24, hydrated.cachedProductCount)
    assertTrue(hydrated.formattedSummary().contains("24 catalog items"))
  }

  @Test
  @Config(sdk = [35], qualifiers = "w360dp-h740dp-xxhdpi")
  fun qualityAuditNarrowPhoneScreensAndNutriGradeSanitizationWorkCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val productRepo = container.productRepository
    assertEquals("B", productRepo.sanitizeScoreGrade(" b "))
    assertEquals("", productRepo.sanitizeScoreGrade("unknown"))
    assertEquals("", productRepo.sanitizeScoreGrade("not-applicable"))
    assertEquals("", productRepo.sanitizeScoreGrade(null))

    val state = MainUiState(
      earningsWallet = EarningsWallet(availableMicros = 2_400_000L, lifetimeEarnedMicros = 3_100_000L, adCompletionCount = 8L),
      wallet = RewardWallet(availablePoints = 500L),
    )
    val screenState = androidx.compose.runtime.mutableIntStateOf(0)

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        when (screenState.intValue) {
          0 -> EarningsScreen(
            uiState = state,
            adLoadState = RewardedAdLoadState.Ready,
            onWatchRewardedAd = {},
            onOpenScan = {},
            onOpenRewards = {},
            onRequestWithdrawal = { _, _ -> },
            onSignInRequested = {},
          )
          1 -> com.example.ui.screens.QrGeneratorScreen(
            onBack = {},
            onShowMessage = {},
          )
          else -> com.example.ui.screens.PrivacySettingsScreen(
            uiState = state,
            onBack = {},
            onToggleMarketing = {},
            onRequestDeletion = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("withdrawal_max_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("withdrawal_submit_button"))
    composeTestRule.onNodeWithText("Sign in to Withdraw USDT").assertIsDisplayed()

    composeTestRule.runOnUiThread { screenState.intValue = 1 }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("qr_generator_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("qr_template_url").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Copy Text").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Save Image").performScrollTo().assertIsDisplayed()

    composeTestRule.runOnUiThread { screenState.intValue = 2 }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Privacy & Data Safety").assertIsDisplayed()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText("Request Account Deletion"))
    composeTestRule.onNodeWithText("Request Account Deletion").assertIsDisplayed()
    composeTestRule.onNodeWithText("Sign In Required").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun referralHubCardSupportsShareCopyAndClaimingInviteCodes() {
    var claimedCode: String? = null
    var pendingClaimed = false
    var feedback: String? = null
    val sent = listOf(
      com.example.data.model.ReferralClaim(
        id = "friend_1",
        referredUserId = "friend_1",
        referredDisplayName = "Rafi",
        referrerUserId = "uid_me",
        referrerDisplayName = "Abir",
        referrerCode = "S2M-ABC123",
        referrerBonusPoints = 50L,
        referredBonusPoints = 50L,
        status = com.example.data.model.ReferralStatus.PENDING_REFERRER_CLAIM.name,
      ),
    )

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        com.example.ui.components.ReferralHubCard(
          myReferralCode = "S2M-ABC123",
          userDisplayName = "Abir",
          isSignedIn = true,
          sentReferrals = sent,
          claimedReferral = null,
          isClaimingReferral = false,
          onClaimCode = { claimedCode = it },
          onClaimPendingBonuses = { pendingClaimed = true },
          onSignInRequested = {},
          onShowMessage = { feedback = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("referral_my_code_text").assertTextContains("S2M-ABC123")
    composeTestRule.onNodeWithTag("referral_copy_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("Referral code S2M-ABC123 copied.", feedback)

    composeTestRule.onNodeWithTag("referral_claim_pending_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(pendingClaimed)

    composeTestRule.onNodeWithTag("referral_code_input").performTextInput("S2M-FF9911")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("referral_claim_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("S2M-FF9911", claimedCode)
  }

  @Test
  fun allOnOffPreferencesAndScannerPausePersistAcrossAppRestarts() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val store = container.preferencesDataStore

    val futureWrite = java.util.concurrent.CompletableFuture.supplyAsync {
      runBlocking {
        store.setScannerPaused(true)
        store.setExplicitlySignedOut(true)
        store.setScanBeepEnabled(false)
        store.setAutoOpenQrUrls(true)
        store.setAutoRewardedAdOnScan(true)
        store.setDarkTheme(true)
        store.setReducedMotion(true)
        store.setMarketingConsent(true)
        store.setDailyReminder(enabled = true, hour = 8, minute = 30)
        // Simulate fresh DataStore reader after app restart
        com.example.data.local.AppPreferencesDataStore(context).preferencesFlow.first()
      }
    }
    val deadline = System.currentTimeMillis() + 15_000L
    while (!futureWrite.isDone && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(25L)
    }
    val afterRestart = futureWrite.get(2L, java.util.concurrent.TimeUnit.SECONDS)
    assertTrue(afterRestart.scannerPaused)
    assertTrue(afterRestart.explicitlySignedOut)
    assertFalse(afterRestart.scanBeepEnabled)
    assertTrue(afterRestart.autoOpenQrUrls)
    assertTrue(afterRestart.autoRewardedAdOnScan)
    assertTrue(afterRestart.darkThemeEnabled)
    assertTrue(afterRestart.reducedMotionEnabled)
    assertTrue(afterRestart.marketingConsent)
    assertTrue(afterRestart.dailyReminderEnabled)
    assertEquals(8, afterRestart.dailyReminderHour)
    assertEquals(30, afterRestart.dailyReminderMinute)
  }

  @Test
  fun signOutPersistsExplicitlySignedOutAndScanScreenPreservesInitialPausedState() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val vm = com.example.ui.viewmodel.MainAppViewModel(container)
    val scannerViewModel = ScannerViewModel(container)

    vm.signOut(context)
    val future = java.util.concurrent.CompletableFuture.supplyAsync {
      runBlocking {
        kotlinx.coroutines.withTimeout(15_000L) {
          container.preferencesDataStore.preferencesFlow.first {
            it.explicitlySignedOut && !it.guestMode
          }
        }
      }
    }
    val deadline = System.currentTimeMillis() + 15_000L
    while (!future.isDone && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(25L)
    }
    val prefsAfterSignOut = future.get(2L, java.util.concurrent.TimeUnit.SECONDS)
    assertTrue(prefsAfterSignOut.explicitlySignedOut)
    assertFalse(prefsAfterSignOut.guestMode)

    // Verify ScanScreen honors persisted scannerPaused = true and notifies callback on toggle
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.CAMERA)
    var toggledPauseValue: Boolean? = null
    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        ScanScreen(
          scannerViewModel = scannerViewModel,
          scanContext = null,
          reducedMotion = true,
          scannerPaused = true,
          onToggleScannerPaused = { toggledPauseValue = it },
          onClearScanContext = {},
          onOpenProductDetail = {},
          onOpenHistory = {},
          onOpenRewardsOrPromo = {},
          onWatchRewardedAdForScan = { _, _ -> },
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("scanner_live_status_pill")
      .assertTextContains("Paused · Tap to Resume")
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(false, toggledPauseValue)
  }

  @Test
  fun scannerViewModelPreventsInfiniteSameBarcodeRescanLoopWhenPausedOrDismissed() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val vm = ScannerViewModel(container)

    // Camera pause blocks detections cleanly
    vm.setCameraPaused(true)
    vm.processScannedBarcode(
      rawValue = "PROMO:LOOP1",
      format = com.example.domain.SupportedBarcodeFormat.QR_CODE,
      fromCamera = true,
    )
    assertEquals(com.example.ui.viewmodel.ScannerUiState.Idle, vm.uiState.value)

    // Unpause -> processes scan normally
    vm.setCameraPaused(false)
    vm.processScannedBarcode(
      rawValue = "PROMO:LOOP1",
      format = com.example.domain.SupportedBarcodeFormat.QR_CODE,
      fromCamera = true,
    )
    assertTrue(vm.uiState.value is com.example.ui.viewmodel.ScannerUiState.QrPromoDetected)

    // Normal dismiss (allowSameCode = false) suppresses infinite loop on same barcode in viewfinder
    vm.resetScanner(allowSameCode = false)
    assertEquals(com.example.ui.viewmodel.ScannerUiState.Idle, vm.uiState.value)
    vm.processScannedBarcode(
      rawValue = "PROMO:LOOP1",
      format = com.example.domain.SupportedBarcodeFormat.QR_CODE,
      fromCamera = true,
    )
    assertEquals(com.example.ui.viewmodel.ScannerUiState.Idle, vm.uiState.value)

    // Moving camera away (empty frame) allows scanning that barcode again
    vm.onEmptyCameraFrame()
    vm.resetScanner(allowSameCode = true)
    vm.processScannedBarcode(
      rawValue = "PROMO:LOOP1",
      format = com.example.domain.SupportedBarcodeFormat.QR_CODE,
      fromCamera = true,
    )
    assertTrue(vm.uiState.value is com.example.ui.viewmodel.ScannerUiState.QrPromoDetected)
  }

  @Test
  fun aiCompanionPreferencesAndChatHistoryPersistOfflineAcrossRestarts() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val store = container.preferencesDataStore

    val futureWrite = java.util.concurrent.CompletableFuture.supplyAsync {
      runBlocking {
        store.setAiVoiceEnabled(false)
        store.setAiSoundEffectsEnabled(false)
        store.setLiveLocationEnabled(true)

        container.localDatabase.aiChatMessageDao().insert(
          com.example.data.local.AiChatMessageEntity(
            id = "msg_test_1",
            ownerKey = "guest",
            role = "user",
            text = "What should I scan at the grocery store?",
            locationLabel = "Dhaka, BD",
            createdAtMs = 1_700_000_000_000L,
          ),
        )
        container.localDatabase.aiChatMessageDao().insert(
          com.example.data.local.AiChatMessageEntity(
            id = "msg_test_2",
            ownerKey = "guest",
            role = "model",
            text = "Try EAN-13 snacks and drinks for instant nutrition comparison!",
            locationLabel = "Dhaka, BD",
            createdAtMs = 1_700_000_005_000L,
          ),
        )

        val reloadedPrefs = com.example.data.local.AppPreferencesDataStore(context).preferencesFlow.first()
        val savedMsgs = container.localDatabase.aiChatMessageDao().observeByOwner("guest").first()
        Pair(reloadedPrefs, savedMsgs)
      }
    }
    val deadline = System.currentTimeMillis() + 15_000L
    while (!futureWrite.isDone && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(25L)
    }
    val resultPair = futureWrite.get(2L, java.util.concurrent.TimeUnit.SECONDS)
    val afterRestart = resultPair.first
    val savedMsgs = resultPair.second
    assertFalse(afterRestart.aiVoiceEnabled)
    assertFalse(afterRestart.aiSoundEffectsEnabled)
    assertTrue(afterRestart.liveLocationEnabled)
    assertEquals(2, savedMsgs.size)
    assertEquals("What should I scan at the grocery store?", savedMsgs[0].text)
    assertEquals("model", savedMsgs[1].role)
  }

  @Test
  fun aiAgentScreenAndRobotCompanionRenderControlsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)
    val aiVm = com.example.ui.viewmodel.AiAgentViewModel(container)
    var voiceToggled: Boolean? = null
    var fxToggled: Boolean? = null

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        com.example.ui.screens.AiAgentScreen(
          mainUiState = MainUiState(
            preferences = com.example.data.model.AppPreferences(
              aiVoiceEnabled = true,
              aiSoundEffectsEnabled = true,
              liveLocationEnabled = false,
            ),
          ),
          aiAgentViewModel = aiVm,
          onToggleAiVoice = { voiceToggled = it },
          onToggleAiSoundEffects = { fxToggled = it },
          onToggleLiveLocation = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("ai_agent_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("robot_companion_avatar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ai_voice_toggle_chip").performClick()
    composeTestRule.onNodeWithTag("ai_fx_toggle_chip").performClick()
    composeTestRule.onNodeWithTag("ai_location_toggle_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ai_chat_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ai_empty_welcome_card").assertIsDisplayed()

    composeTestRule.waitForIdle()
    assertEquals(false, voiceToggled)
    assertEquals(false, fxToggled)
  }

  @Test
  fun tutorialScreenRendersScanBotTutorAndTriggersCallbacks() {
    var explainedStep = -1
    var openedAgent = false
    var stopped = false

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = true, reducedMotion = true) {
        com.example.ui.screens.TutorialScreen(
          reducedMotion = true,
          onBack = {},
          onComplete = {},
          onLaunchRoute = {},
          aiState = com.example.ui.viewmodel.AiAgentUiState(
            tutorialExplainedStep = 0,
            tutorialState = com.example.ui.viewmodel.AiInferenceState.Success(
              "Hold the barcode 15 cm away inside the blue frame.",
            ),
          ),
          onExplainStep = { idx, _, _, _ -> explainedStep = idx },
          onStopSpeaking = { stopped = true },
          onOpenAiAgent = { openedAgent = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tutorial_ai_tutor_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutorial_robot_avatar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutorial_ai_explanation_box")
      .performScrollTo()
      .assertTextContains("Hold the barcode 15 cm away inside the blue frame.")

    composeTestRule.onNodeWithTag("tutorial_ai_explain_button").performScrollTo().performClick()
    assertEquals(0, explainedStep)

    composeTestRule.onNodeWithTag("tutorial_open_ai_agent_button").performScrollTo().performClick()
    assertTrue(stopped)
    assertTrue(openedAgent)
  }

  @Test
  fun homeAndProfileExposeAiCompanionEntryPointsAndToggles() {
    val screenState = androidx.compose.runtime.mutableIntStateOf(0)
    var openedFromHome = false
    var openedFromProfile = false
    var toggledVoice: Boolean? = null

    composeTestRule.setContent {
      Scan2MoneyTheme(darkTheme = false, reducedMotion = true) {
        if (screenState.intValue == 0) {
          com.example.ui.screens.HomeScreen(
            uiState = MainUiState(),
            onOpenScan = {},
            onRescan = {},
            onOpenDiscover = {},
            onOpenRewards = {},
            onOpenReceiptSubmit = {},
            onOpenProduct = {},
            onOpenNotifications = {},
            onOpenScanHistory = {},
            onOpenAdmin = {},
            onSignInRequested = {},
            onOpenAiAgent = { openedFromHome = true },
          )
        } else {
          com.example.ui.screens.ProfileScreen(
            uiState = MainUiState(),
            onOpenScanHistory = {},
            onOpenNotifications = {},
            onOpenCountryLanguage = {},
            onOpenPrivacy = {},
            onOpenTerms = {},
            onOpenHelp = {},
            onOpenAiAgent = { openedFromProfile = true },
            onOpenAdmin = {},
            onToggleDarkTheme = {},
            onToggleReducedMotion = {},
            onToggleAiVoice = { toggledVoice = it },
            onSignIn = {},
            onSignOut = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_ai_agent_button").assertIsDisplayed().performClick()
    assertTrue(openedFromHome)
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("home_ai_companion_card"))
    composeTestRule.onNodeWithTag("home_ai_companion_card").assertIsDisplayed()

    composeTestRule.runOnUiThread { screenState.intValue = 1 }
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("profile_ai_companion_card"))
    composeTestRule.onNodeWithTag("profile_ai_agent_row").performScrollTo().performClick()
    assertTrue(openedFromProfile)
    composeTestRule.onNodeWithTag("profile_ai_voice_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("profile_ai_fx_switch").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_live_location_switch").performScrollTo().assertIsDisplayed()
    assertEquals(false, toggledVoice)
  }
}
