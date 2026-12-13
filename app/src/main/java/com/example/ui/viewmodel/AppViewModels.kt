package com.example.ui.viewmodel

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminRole
import com.example.data.model.AppNotification
import com.example.data.model.AppPreferences
import com.example.data.model.AuditLog
import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
import com.example.data.model.CatalogProduct
import com.example.data.model.DeletionRequest
import com.example.data.model.EarningsWallet
import com.example.data.model.PayoutMethod
import com.example.data.model.PayoutRequest
import com.example.data.model.PayoutStatus
import com.example.data.model.ReceiptSubmission
import com.example.data.model.ReferralClaim
import com.example.data.model.RewardTransaction
import com.example.data.model.RewardWallet
import com.example.data.model.RewardedAdCompletion
import com.example.data.model.ScanContext
import com.example.data.model.ScanRecord
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
import com.example.data.repository.FirestoreErrorHandler
import com.example.di.AppContainer
import com.example.domain.EarningsEngine
import com.example.domain.MarketConfig
import com.example.domain.QuestMissionEngine
import com.example.domain.ReferralEngine
import com.example.domain.ShopperMission
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class MainUiState(
  val firebaseUser: FirebaseUser? = null,
  val preferencesLoaded: Boolean = false,
  val preferences: AppPreferences = AppPreferences(),
  val userProfile: UserProfile? = null,
  val wallet: RewardWallet = RewardWallet(),
  val earningsWallet: EarningsWallet = EarningsWallet(),
  val adRewards: List<RewardedAdCompletion> = emptyList(),
  val withdrawalRequests: List<WithdrawalRequest> = emptyList(),
  val transactions: List<RewardTransaction> = emptyList(),
  val receipts: List<ReceiptSubmission> = emptyList(),
  val payoutRequests: List<PayoutRequest> = emptyList(),
  val notifications: List<AppNotification> = emptyList(),
  val campaigns: List<Campaign> = emptyList(),
  val recentScans: List<ScanRecord> = emptyList(),
  val localScanHistory: List<ScanRecord> = emptyList(),
  val cachedCatalog: List<CatalogProduct> = emptyList(),
  val shopperMissions: List<ShopperMission> = emptyList(),
  val adminRole: AdminRole? = null,
  val allUsers: List<UserProfile> = emptyList(),
  val allPayoutRequests: List<PayoutRequest> = emptyList(),
  val allWithdrawalRequests: List<WithdrawalRequest> = emptyList(),
  val pendingReceipts: List<ReceiptSubmission> = emptyList(),
  val allReceipts: List<ReceiptSubmission> = emptyList(),
  val allCampaigns: List<Campaign> = emptyList(),
  val unverifiedCatalog: List<CatalogProduct> = emptyList(),
  val deletionRequests: List<DeletionRequest> = emptyList(),
  val auditLogs: List<AuditLog> = emptyList(),
  val searchResults: List<CatalogProduct> = emptyList(),
  val catalogSearchQuery: String = "",
  val catalogCategoryLabel: String = "All",
  val isSearching: Boolean = false,
  val searchError: String? = null,
  val isSigningIn: Boolean = false,
  val authError: String? = null,
  val cloudSyncError: String? = null,
  val activeScanContext: ScanContext? = null,
  val feedbackMessage: String? = null,
  val myReferralCode: String = "",
  val sentReferrals: List<ReferralClaim> = emptyList(),
  val claimedReferral: ReferralClaim? = null,
  val isClaimingReferral: Boolean = false,
)

private data class CoreSessionData(
  val user: FirebaseUser?,
  val prefsLoaded: Boolean,
  val prefs: AppPreferences,
  val profile: UserProfile?,
  val wallet: RewardWallet,
  val transactions: List<RewardTransaction>,
  val earningsWallet: EarningsWallet,
)

private data class SecondarySessionData(
  val receipts: List<ReceiptSubmission>,
  val payoutRequests: List<PayoutRequest>,
  val notifications: List<AppNotification>,
  val campaigns: List<Campaign>,
  val cloudScans: List<ScanRecord>,
  val localScans: List<ScanRecord>,
  val cachedCatalog: List<CatalogProduct>,
  val adRewards: List<RewardedAdCompletion>,
  val withdrawalRequests: List<WithdrawalRequest>,
  val sentReferrals: List<ReferralClaim>,
  val claimedReferral: ReferralClaim?,
)

private data class AdminSessionData(
  val role: AdminRole?,
  val allUsers: List<UserProfile>,
  val allPayoutRequests: List<PayoutRequest>,
  val allWithdrawalRequests: List<WithdrawalRequest>,
  val pendingReceipts: List<ReceiptSubmission>,
  val allReceipts: List<ReceiptSubmission>,
  val allCampaigns: List<Campaign>,
  val unverifiedCatalog: List<CatalogProduct>,
  val deletionRequests: List<DeletionRequest>,
  val auditLogs: List<AuditLog>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainAppViewModel(private val container: AppContainer) : ViewModel() {
  private val authUserFlow = MutableStateFlow(container.auth.currentUser)
  private val adminRoleFlow = MutableStateFlow<AdminRole?>(null)
  private val searchResultsFlow = MutableStateFlow<List<CatalogProduct>>(emptyList())
  private val catalogSearchQueryFlow = MutableStateFlow("")
  private val catalogCategoryLabelFlow = MutableStateFlow("All")
  private val isSearchingFlow = MutableStateFlow(false)
  private val searchErrorFlow = MutableStateFlow<String?>(null)
  private val isSigningInFlow = MutableStateFlow(false)
  private val authErrorFlow = MutableStateFlow<String?>(null)
  private val cloudSyncErrorFlow = MutableStateFlow<String?>(null)
  private val activeScanContextFlow = MutableStateFlow<ScanContext?>(null)
  private val feedbackMessageFlow = MutableStateFlow<String?>(null)
  private val myReferralCodeFlow = MutableStateFlow("")
  private val isClaimingReferralFlow = MutableStateFlow(false)
  private var autoSignInJob: Job? = null
  private var signInJob: Job? = null
  private var syncUserJob: Job? = null
  private var receiptSubmitJob: Job? = null
  private var payoutSubmitJob: Job? = null
  private var withdrawalSubmitJob: Job? = null
  private var deletionSubmitJob: Job? = null
  private var referralClaimJob: Job? = null
  private var lastSyncedUid: String? = null
  private var hasAttemptedAutoSignIn = false

  private val nullablePrefsState: StateFlow<AppPreferences?> = container.preferencesDataStore.preferencesFlow
    .map<AppPreferences, AppPreferences?> { it }
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private val currentPrefs: AppPreferences
    get() = nullablePrefsState.value ?: AppPreferences()

  private fun scheduleUserSync(user: FirebaseUser) {
    if (lastSyncedUid == user.uid && syncUserJob?.isActive == true) return
    if (lastSyncedUid == user.uid && adminRoleFlow.value != null && cloudSyncErrorFlow.value == null) return
    lastSyncedUid = user.uid
    syncUserJob?.cancel()
    syncUserJob = viewModelScope.launch {
      try {
        withTimeoutOrNull(8_000L) {
          val prefs = currentPrefs
          container.userWalletRepository.ensureAccountInitialized(
            userId = user.uid,
            displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Shopper",
            countryCode = prefs.countryCode,
            languageCode = prefs.languageCode,
            darkThemeEnabled = prefs.darkThemeEnabled,
          )
        }
        cloudSyncErrorFlow.value = null
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w("MainAppViewModel", "Account cloud sync failed for ${user.uid}: ${e.message}", e)
        cloudSyncErrorFlow.value = FirestoreErrorHandler.userFacingMessage(
          e,
          "Cloud account sync failed. Check your internet connection or try again.",
        )
      }

      adminRoleFlow.value = try {
        withTimeoutOrNull(5_000L) {
          container.adminRepository.resolveAdminRole()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w("MainAppViewModel", "Admin role resolution failed: ${e.message}", e)
        null
      }

      myReferralCodeFlow.value = ReferralEngine.generateReferralCode(user.uid)
      runCatching {
        withTimeoutOrNull(6_000L) {
          container.referralRepository.ensureMyReferralCode(
            userId = user.uid,
            displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Shopper",
          )
        }
      }
    }
  }

  private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    val user = firebaseAuth.currentUser
    authUserFlow.value = user
    if (user != null) {
      myReferralCodeFlow.value = ReferralEngine.generateReferralCode(user.uid)
      scheduleUserSync(user)
    } else {
      syncUserJob?.cancel()
      syncUserJob = null
      lastSyncedUid = null
      adminRoleFlow.value = null
      cloudSyncErrorFlow.value = null
      myReferralCodeFlow.value = ""
    }
  }

  init {
    container.auth.addAuthStateListener(authListener)
    viewModelScope.launch {
      runCatching { container.productRepository.preloadLiveCatalog() }
    }
    container.auth.currentUser?.let { existing ->
      scheduleUserSync(existing)
    }
  }

  override fun onCleared() {
    container.auth.removeAuthStateListener(authListener)
    super.onCleared()
  }

  private fun Throwable.unwrapFirestoreCause(): Throwable {
    var cur: Throwable = this
    while (cur is CancellationException && cur.cause != null) {
      cur = cur.cause!!
    }
    return cur
  }

  private fun <T> Flow<T>.safeDefault(default: T, label: String = "cloud"): Flow<T> =
    onStart { emit(default) }.catch { err ->
      val root = err.unwrapFirestoreCause()
      if (root is CancellationException) throw err
      Log.w("MainAppViewModel", "Firestore stream error ($label): ${root.message}", root)
      cloudSyncErrorFlow.value = FirestoreErrorHandler.userFacingMessage(
        root,
        "Cloud sync interrupted ($label). Check your internet connection or try again.",
      )
      emit(default)
    }

  private val coreFlow = authUserFlow.flatMapLatest { user ->
    if (user == null) {
      combine(authUserFlow, nullablePrefsState) { u, prefs ->
        CoreSessionData(
          user = u,
          prefsLoaded = prefs != null,
          prefs = prefs ?: AppPreferences(),
          profile = null,
          wallet = RewardWallet(),
          transactions = emptyList(),
          earningsWallet = EarningsWallet(),
        )
      }
    } else {
      combine(
        combine(
          authUserFlow,
          nullablePrefsState,
          container.userWalletRepository.observeUserProfile(user.uid).safeDefault(null),
        ) { u, prefs, profile -> Triple(u, prefs, profile) },
        combine(
          container.userWalletRepository.observeWallet(user.uid).safeDefault(RewardWallet(userId = user.uid)),
          container.userWalletRepository.observeTransactions(user.uid).safeDefault(emptyList()),
          container.earningsRepository.observeEarningsWallet(user.uid).safeDefault(EarningsWallet(userId = user.uid)),
        ) { wallet, txs, earnings -> Triple(wallet, txs, earnings) },
      ) { left, right ->
        CoreSessionData(
          user = left.first,
          prefsLoaded = left.second != null,
          prefs = left.second ?: AppPreferences(),
          profile = left.third,
          wallet = right.first,
          transactions = right.second,
          earningsWallet = right.third,
        )
      }
    }
  }

  private val secondaryFlow = authUserFlow.flatMapLatest { user ->
    val localScansFlow = container.userWalletRepository.observeLocalScans().safeDefault(emptyList())
    val catalogFlow = container.productRepository.observeCachedCatalog().safeDefault(emptyList())
    if (user == null) {
      combine(localScansFlow, catalogFlow) { localScans, catalog ->
        SecondarySessionData(
          receipts = emptyList(),
          payoutRequests = emptyList(),
          notifications = emptyList(),
          campaigns = emptyList(),
          cloudScans = emptyList(),
          localScans = localScans,
          cachedCatalog = catalog,
          adRewards = emptyList(),
          withdrawalRequests = emptyList(),
          sentReferrals = emptyList(),
          claimedReferral = null,
        )
      }
    } else {
      combine(
        combine(
          container.receiptCampaignRepository.observeUserReceipts(user.uid).safeDefault(emptyList()),
          container.userWalletRepository.observeUserPayoutRequests(user.uid).safeDefault(emptyList()),
          container.userWalletRepository.observeNotifications(user.uid).safeDefault(emptyList()),
          container.receiptCampaignRepository.observeActiveCampaigns().safeDefault(emptyList()),
        ) { receipts, payouts, notifs, campaigns ->
          arrayOf(receipts, payouts, notifs, campaigns)
        },
        combine(
          container.userWalletRepository.observeCloudScans(user.uid).safeDefault(emptyList()),
          localScansFlow,
          catalogFlow,
          container.earningsRepository.observeRewardedAdCompletions(user.uid).safeDefault(emptyList()),
          container.earningsRepository.observeUserWithdrawals(user.uid).safeDefault(emptyList()),
        ) { cloudScans, localScans, catalog, adRewards, withdrawals ->
          arrayOf(cloudScans, localScans, catalog, adRewards, withdrawals)
        },
        combine(
          container.referralRepository.observeMySentReferrals(user.uid).safeDefault(emptyList()),
          container.referralRepository.observeMyClaimedReferral(user.uid).safeDefault(null),
        ) { sent, claimed ->
          sent to claimed
        },
      ) { first, second, referralsPair ->
        @Suppress("UNCHECKED_CAST")
        SecondarySessionData(
          receipts = first[0] as List<ReceiptSubmission>,
          payoutRequests = first[1] as List<PayoutRequest>,
          notifications = first[2] as List<AppNotification>,
          campaigns = first[3] as List<Campaign>,
          cloudScans = second[0] as List<ScanRecord>,
          localScans = second[1] as List<ScanRecord>,
          cachedCatalog = second[2] as List<CatalogProduct>,
          adRewards = second[3] as List<RewardedAdCompletion>,
          withdrawalRequests = second[4] as List<WithdrawalRequest>,
          sentReferrals = referralsPair.first,
          claimedReferral = referralsPair.second,
        )
      }
    }
  }

  private val adminFlow = adminRoleFlow.flatMapLatest { role ->
    if (role == null) {
      flowOf(
        AdminSessionData(
          role = null,
          allUsers = emptyList(),
          allPayoutRequests = emptyList(),
          allWithdrawalRequests = emptyList(),
          pendingReceipts = emptyList(),
          allReceipts = emptyList(),
          allCampaigns = emptyList(),
          unverifiedCatalog = emptyList(),
          deletionRequests = emptyList(),
          auditLogs = emptyList(),
        ),
      )
    } else {
      combine(
        combine(
          container.adminRepository.observeAllUsers().safeDefault(emptyList()),
          container.adminRepository.observeAllPayoutRequests().safeDefault(emptyList()),
          container.adminRepository.observeAllWithdrawalRequests().safeDefault(emptyList()),
          container.adminRepository.observePendingReceipts().safeDefault(emptyList()),
          container.adminRepository.observeAllReceipts().safeDefault(emptyList()),
        ) { users, payouts, withdrawals, pendingR, allR -> arrayOf(users, payouts, withdrawals, pendingR, allR) },
        combine(
          container.adminRepository.observeAllCampaigns().safeDefault(emptyList()),
          container.adminRepository.observeUnverifiedCatalog().safeDefault(emptyList()),
          container.adminRepository.observeDeletionRequests().safeDefault(emptyList()),
          container.adminRepository.observeAuditLogs().safeDefault(emptyList()),
        ) { camps, unverified, deletions, logs -> arrayOf(camps, unverified, deletions, logs) },
      ) { a, b ->
        @Suppress("UNCHECKED_CAST")
        AdminSessionData(
          role = role,
          allUsers = a[0] as List<UserProfile>,
          allPayoutRequests = a[1] as List<PayoutRequest>,
          allWithdrawalRequests = a[2] as List<WithdrawalRequest>,
          pendingReceipts = a[3] as List<ReceiptSubmission>,
          allReceipts = a[4] as List<ReceiptSubmission>,
          allCampaigns = b[0] as List<Campaign>,
          unverifiedCatalog = b[1] as List<CatalogProduct>,
          deletionRequests = b[2] as List<DeletionRequest>,
          auditLogs = b[3] as List<AuditLog>,
        )
      }
    }
  }

  val uiState: StateFlow<MainUiState> = combine(
    combine(coreFlow, secondaryFlow, adminFlow) { c, s, a -> Triple(c, s, a) },
    combine(
      searchResultsFlow,
      catalogSearchQueryFlow,
      catalogCategoryLabelFlow,
      isSearchingFlow,
      searchErrorFlow,
    ) { results, query, categoryLabel, searching, searchErr ->
      arrayOf<Any?>(results, query, categoryLabel, searching, searchErr)
    },
    combine(
      isSigningInFlow,
      activeScanContextFlow,
      feedbackMessageFlow,
      authErrorFlow,
      cloudSyncErrorFlow,
    ) { signingIn, scanCtx, feedback, authErr, cloudErr ->
      arrayOf<Any?>(signingIn, scanCtx, feedback, authErr, cloudErr)
    },
    combine(
      myReferralCodeFlow,
      isClaimingReferralFlow,
    ) { refCode, claimingRef ->
      refCode to claimingRef
    },
  ) { session, searchUi, statusUi, refUi ->
    val core = session.first
    val sec = session.second
    val admin = session.third
    @Suppress("UNCHECKED_CAST")
    val searchResults = searchUi[0] as List<CatalogProduct>
    val catalogSearchQuery = searchUi[1] as String
    val catalogCategoryLabel = searchUi[2] as String
    val isSearching = searchUi[3] as Boolean
    val searchError = searchUi[4] as String?
    val isSigningIn = statusUi[0] as Boolean
    val scanContext = statusUi[1] as ScanContext?
    val feedback = statusUi[2] as String?
    val authErr = statusUi[3] as String?
    val cloudErr = statusUi[4] as String?

    // Prefer Room localScans when deduplicating because localScans carry richer product details & delete IDs
    val mergedScans = (sec.localScans + sec.cloudScans)
      .distinctBy { "${it.barcodeValue}|${it.scannedAt?.seconds ?: (it.localTimestampMs / 1000L)}" }
      .sortedByDescending { it.scannedAt?.seconds ?: (it.localTimestampMs / 1000L) }

    val missions = QuestMissionEngine.computeMissions(
      scans = mergedScans,
      receipts = sec.receipts,
      wallet = core.wallet,
    )

    MainUiState(
      firebaseUser = core.user,
      preferencesLoaded = core.prefsLoaded,
      preferences = core.prefs,
      userProfile = core.profile,
      wallet = core.wallet,
      earningsWallet = core.earningsWallet,
      adRewards = sec.adRewards,
      withdrawalRequests = sec.withdrawalRequests,
      transactions = core.transactions,
      receipts = sec.receipts,
      payoutRequests = sec.payoutRequests,
      notifications = sec.notifications,
      campaigns = sec.campaigns,
      recentScans = mergedScans,
      localScanHistory = sec.localScans,
      cachedCatalog = sec.cachedCatalog,
      shopperMissions = missions,
      adminRole = admin.role,
      allUsers = admin.allUsers,
      allPayoutRequests = admin.allPayoutRequests,
      allWithdrawalRequests = admin.allWithdrawalRequests,
      pendingReceipts = admin.pendingReceipts,
      allReceipts = admin.allReceipts,
      allCampaigns = admin.allCampaigns,
      unverifiedCatalog = admin.unverifiedCatalog,
      deletionRequests = admin.deletionRequests,
      auditLogs = admin.auditLogs,
      searchResults = searchResults,
      catalogSearchQuery = catalogSearchQuery,
      catalogCategoryLabel = catalogCategoryLabel,
      isSearching = isSearching,
      searchError = searchError,
      isSigningIn = isSigningIn,
      authError = authErr,
      cloudSyncError = cloudErr,
      activeScanContext = scanContext,
      feedbackMessage = feedback,
      myReferralCode = refUi.first.ifEmpty {
        core.user?.uid?.let { ReferralEngine.generateReferralCode(it) }.orEmpty()
      },
      sentReferrals = sec.sentReferrals,
      claimedReferral = sec.claimedReferral,
      isClaimingReferral = refUi.second,
    )
  }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

  fun setScanContext(context: ScanContext) {
    activeScanContextFlow.value = context
  }

  fun clearScanContext() {
    activeScanContextFlow.value = null
  }

  fun clearFeedback() {
    feedbackMessageFlow.value = null
  }

  fun showFeedback(message: String) {
    feedbackMessageFlow.value = message
  }

  fun completeOnboarding(countryCode: String? = null) {
    hasAttemptedAutoSignIn = true
    viewModelScope.launch {
      if (countryCode != null) {
        val market = MarketConfig.findByCountry(countryCode)
        container.preferencesDataStore.setRegion(market.countryCode, market.defaultLanguage)
      }
      container.preferencesDataStore.setOnboardingCompleted(true)
    }
  }

  fun setTutorialCompleted(completed: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setTutorialCompleted(completed)
    }
  }

  fun clearCloudSyncError() {
    cloudSyncErrorFlow.value = null
  }

  fun retryCloudSync() {
    cloudSyncErrorFlow.value = null
    val user = container.auth.currentUser ?: return
    lastSyncedUid = null
    scheduleUserSync(user)
  }

  fun enterGuestMode(countryCode: String? = null) {
    autoSignInJob?.cancel()
    autoSignInJob = null
    signInJob?.cancel()
    signInJob = null
    isSigningInFlow.value = false
    authErrorFlow.value = null
    cloudSyncErrorFlow.value = null
    viewModelScope.launch {
      val market = countryCode?.let { MarketConfig.findByCountry(it) }
      container.preferencesDataStore.completeOnboardingAndEnterGuest(
        countryCode = market?.countryCode,
        languageCode = market?.defaultLanguage,
      )
    }
  }

  fun cancelSignIn() {
    autoSignInJob?.cancel()
    autoSignInJob = null
    signInJob?.cancel()
    signInJob = null
    isSigningInFlow.value = false
    authErrorFlow.value = null
  }

  fun clearAuthError() {
    authErrorFlow.value = null
  }

  private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
  }

  fun attemptAutoSignIn(activityContext: Context) {
    if (hasAttemptedAutoSignIn || isSigningInFlow.value || container.auth.currentUser != null) return
    val prefs = currentPrefs
    if (!prefs.onboardingCompleted || prefs.guestMode || prefs.explicitlySignedOut) return
    val owner = activityContext.findLifecycleOwner()
    if (owner != null && !owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
    hasAttemptedAutoSignIn = true
    autoSignInJob?.cancel()
    val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
      if (container.auth.currentUser == null && !isSigningInFlow.value) {
        val user = container.credentialAuth.attemptAutoSignIn(activityContext)
        if (user != null) {
          handleAuthenticatedUser(user, "Signed in as ${user.displayName ?: user.email ?: "Shopper"}")
        }
      }
    }
    autoSignInJob = job
    job.start()
  }

  fun signInWithGoogle(activityContext: Context) {
    if (isSigningInFlow.value) return
    val pendingAutoJob = autoSignInJob
    autoSignInJob = null
    signInJob?.cancel()
    val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
      authErrorFlow.value = null
      isSigningInFlow.value = true
      try {
        if (pendingAutoJob != null) {
          pendingAutoJob.cancel()
          withTimeoutOrNull(200L) { pendingAutoJob.join() }
        }
        val existingUser = container.auth.currentUser
        if (existingUser != null) {
          authErrorFlow.value = null
          handleAuthenticatedUser(existingUser, "Signed in as ${existingUser.displayName ?: existingUser.email ?: "Shopper"}")
          return@launch
        }
        val result = container.credentialAuth.signInWithGoogle(activityContext)
        result.onSuccess { user ->
          authErrorFlow.value = null
          handleAuthenticatedUser(user, "Signed in as ${user.displayName ?: user.email ?: "Shopper"}")
        }.onFailure { err ->
          val msg = err.message ?: "Google sign-in cancelled or unavailable."
          authErrorFlow.value = msg
          feedbackMessageFlow.value = msg
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val msg = e.message ?: "Unable to connect your Google account. Please try again."
        authErrorFlow.value = msg
        feedbackMessageFlow.value = msg
      } finally {
        if (signInJob === coroutineContext[Job]) {
          isSigningInFlow.value = false
        }
      }
    }
    signInJob = job
    job.start()
  }

  private suspend fun handleAuthenticatedUser(user: FirebaseUser, message: String) {
    authUserFlow.value = user
    container.preferencesDataStore.setOnboardingCompleted(true)
    container.preferencesDataStore.setGuestMode(false)
    container.preferencesDataStore.setExplicitlySignedOut(false)
    feedbackMessageFlow.value = message
    scheduleUserSync(user)
  }

  fun signOut(context: Context) {
    autoSignInJob?.cancel()
    autoSignInJob = null
    hasAttemptedAutoSignIn = true
    signInJob?.cancel()
    signInJob = null
    syncUserJob?.cancel()
    syncUserJob = null
    lastSyncedUid = null
    isSigningInFlow.value = false
    authErrorFlow.value = null
    cloudSyncErrorFlow.value = null
    viewModelScope.launch {
      container.preferencesDataStore.setExplicitlySignedOut(true)
      container.preferencesDataStore.setGuestMode(false)
      feedbackMessageFlow.value = "Signed out of Scan2Money."
      container.credentialAuth.signOut(context)
    }
  }

  fun deleteHistoryEntry(localHistoryId: Long) {
    viewModelScope.launch {
      runCatching { container.userWalletRepository.deleteLocalHistoryEntry(localHistoryId) }
        .onSuccess { feedbackMessageFlow.value = "Removed entry from Scan History." }
        .onFailure { feedbackMessageFlow.value = it.message ?: "Could not delete entry." }
    }
  }

  fun clearScanHistory() {
    viewModelScope.launch {
      runCatching { container.userWalletRepository.clearLocalHistory() }
        .onSuccess { feedbackMessageFlow.value = "Cleared local Scan History." }
        .onFailure { feedbackMessageFlow.value = it.message ?: "Could not clear history." }
    }
  }

  fun updateRegion(countryCode: String, languageCode: String) {
    viewModelScope.launch {
      val market = MarketConfig.findByCountry(countryCode)
      container.preferencesDataStore.setRegion(market.countryCode, languageCode)
      runCatching {
        container.userWalletRepository.updatePreferences(
          countryCode = market.countryCode,
          languageCode = languageCode,
          currencyCode = market.currencyCode,
        )
      }
      feedbackMessageFlow.value = "Region updated to ${market.countryName} (${market.currencyCode})."
    }
  }

  fun setDarkTheme(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setDarkTheme(enabled)
      runCatching { container.userWalletRepository.updatePreferences(darkThemeEnabled = enabled) }
    }
  }

  fun setReducedMotion(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setReducedMotion(enabled)
      runCatching { container.userWalletRepository.updatePreferences(reducedMotionEnabled = enabled) }
    }
  }

  fun setAutoRewardedAdOnScan(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setAutoRewardedAdOnScan(enabled)
    }
  }

  fun setAutoOpenQrUrls(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setAutoOpenQrUrls(enabled)
      feedbackMessageFlow.value = if (enabled) {
        "Detected QR web links will open in browser automatically."
      } else {
        "Auto-open detected QR links disabled."
      }
    }
  }

  fun setScanBeepEnabled(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setScanBeepEnabled(enabled)
    }
  }

  fun setScannerPaused(paused: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setScannerPaused(paused)
    }
  }

  fun setAiVoiceEnabled(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setAiVoiceEnabled(enabled)
      if (!enabled) {
        container.audioController.stopSpeaking()
      }
    }
  }

  fun setAiSoundEffectsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setAiSoundEffectsEnabled(enabled)
    }
  }

  fun setLiveLocationEnabled(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setLiveLocationEnabled(enabled)
    }
  }

  fun setDailyReminder(
    context: Context,
    enabled: Boolean,
    hour: Int = currentPrefs.dailyReminderHour,
    minute: Int = currentPrefs.dailyReminderMinute,
  ) {
    viewModelScope.launch {
      container.preferencesDataStore.setDailyReminder(enabled, hour, minute)
      if (enabled) {
        com.example.notifications.DailyReminderScheduler.scheduleDailyReminder(context, hour, minute)
        feedbackMessageFlow.value = "Daily scan reminder set for ${com.example.notifications.DailyReminderScheduler.formatTimeLabel(hour, minute)}."
      } else {
        com.example.notifications.DailyReminderScheduler.cancelDailyReminder(context)
        feedbackMessageFlow.value = "Daily scan reminder turned off."
      }
    }
  }

  fun setMarketingConsent(enabled: Boolean) {
    viewModelScope.launch {
      container.preferencesDataStore.setMarketingConsent(enabled)
      runCatching { container.userWalletRepository.updatePreferences(marketingConsent = enabled) }
      feedbackMessageFlow.value = if (enabled) "Marketing notices enabled." else "Marketing notices turned off."
    }
  }

  fun updateCatalogSearchQuery(query: String) {
    catalogSearchQueryFlow.value = query
    if (query.isEmpty() && catalogCategoryLabelFlow.value == "All") {
      searchResultsFlow.value = emptyList()
      searchErrorFlow.value = null
    }
  }

  fun searchCatalog(query: String) {
    catalogSearchQueryFlow.value = query
    catalogCategoryLabelFlow.value = "All"
    if (query.trim().isEmpty()) {
      searchResultsFlow.value = emptyList()
      searchErrorFlow.value = null
      return
    }
    viewModelScope.launch {
      isSearchingFlow.value = true
      searchErrorFlow.value = null
      val res = runCatching { container.productRepository.searchCatalog(query) }
        .getOrElse { err ->
          com.example.data.repository.CatalogSearchResult(
            products = emptyList(),
            errorMessage = err.message ?: "Catalog search failed.",
          )
        }
      searchResultsFlow.value = res.products
      searchErrorFlow.value = res.errorMessage
      isSearchingFlow.value = false
    }
  }

  fun filterCatalogCategory(
    categoryTag: String?,
    fallbackKeyword: String,
    categoryLabel: String = "All",
  ) {
    catalogSearchQueryFlow.value = ""
    catalogCategoryLabelFlow.value = if (categoryTag.isNullOrBlank()) "All" else categoryLabel
    if (categoryTag.isNullOrBlank()) {
      searchResultsFlow.value = emptyList()
      searchErrorFlow.value = null
      return
    }
    viewModelScope.launch {
      isSearchingFlow.value = true
      searchErrorFlow.value = null
      val res = runCatching {
        container.productRepository.searchByCategory(categoryTag, fallbackKeyword)
      }.getOrElse { err ->
        com.example.data.repository.CatalogSearchResult(
          products = emptyList(),
          errorMessage = err.message ?: "Category lookup failed.",
        )
      }
      searchResultsFlow.value = res.products
      searchErrorFlow.value = res.errorMessage
      isSearchingFlow.value = false
    }
  }

  fun refreshLiveCatalog() {
    catalogSearchQueryFlow.value = ""
    catalogCategoryLabelFlow.value = "All"
    searchResultsFlow.value = emptyList()
    searchErrorFlow.value = null
    viewModelScope.launch {
      isSearchingFlow.value = true
      runCatching { container.productRepository.preloadLiveCatalog(forceRefresh = true) }
      isSearchingFlow.value = false
    }
  }

  fun submitReceipt(
    storeName: String,
    transactionDate: String,
    currencyCode: String,
    totalAmount: Double,
    receiptReference: String,
    campaignId: String?,
    onSuccess: () -> Unit,
  ) {
    if (receiptSubmitJob?.isActive == true) return
    receiptSubmitJob = viewModelScope.launch {
      runCatching {
        container.receiptCampaignRepository.submitReceipt(
          storeName = storeName,
          transactionDate = transactionDate,
          currencyCode = currencyCode,
          totalAmount = totalAmount,
          receiptReference = receiptReference,
          campaignId = campaignId,
        )
      }.onSuccess {
        feedbackMessageFlow.value = "Receipt submitted for human review (1-3 min typical check)."
        onSuccess()
      }.onFailure { err ->
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Could not submit receipt.")
      }
    }
  }

  fun submitPayoutRequest(
    amountPoints: Long,
    rewardTitle: String,
    payoutMethod: PayoutMethod,
    destinationHandle: String,
  ) {
    if (payoutSubmitJob?.isActive == true) return
    payoutSubmitJob = viewModelScope.launch {
      val name = uiState.value.userProfile?.displayName
        ?: uiState.value.firebaseUser?.displayName
        ?: "Shopper"
      runCatching {
        container.userWalletRepository.submitPayoutRequest(
          currentWallet = uiState.value.wallet,
          amountPoints = amountPoints,
          rewardTitle = rewardTitle,
          payoutMethod = payoutMethod,
          destinationHandle = destinationHandle,
          userDisplayName = name,
        )
      }.onSuccess {
        feedbackMessageFlow.value = "Payout request ($amountPoints PTS) submitted for admin review."
      }.onFailure { err ->
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Could not submit payout request.")
      }
    }
  }

  fun redeemRewardVoucher(amountPoints: Long, rewardTitle: String) {
    if (payoutSubmitJob?.isActive == true) return
    payoutSubmitJob = viewModelScope.launch {
      runCatching {
        container.userWalletRepository.redeemRewardVoucher(
          currentWallet = uiState.value.wallet,
          amountPoints = amountPoints,
          rewardTitle = rewardTitle,
        )
      }.onSuccess {
        feedbackMessageFlow.value = "Redeemed $amountPoints PTS for $rewardTitle."
      }.onFailure { err ->
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Redemption failed.")
      }
    }
  }

  fun claimReferralCode(rawCode: String) {
    if (referralClaimJob?.isActive == true) return
    referralClaimJob = viewModelScope.launch {
      isClaimingReferralFlow.value = true
      try {
        val result = container.referralRepository.claimReferralCode(rawCode)
        result.onSuccess { claim ->
          feedbackMessageFlow.value = "Welcome bonus! +${claim.referredBonusPoints} PTS credited from ${claim.referrerDisplayName}."
        }.onFailure { err ->
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Could not claim referral code.")
        }
      } finally {
        isClaimingReferralFlow.value = false
      }
    }
  }

  fun claimPendingReferrerBonuses() {
    if (referralClaimJob?.isActive == true) return
    val pending = uiState.value.sentReferrals
    if (pending.isEmpty()) return
    referralClaimJob = viewModelScope.launch {
      isClaimingReferralFlow.value = true
      try {
        val result = container.referralRepository.claimAllPendingReferrerBonuses(pending)
        result.onSuccess { count ->
          if (count > 0) {
            feedbackMessageFlow.value = "Credited +${count * ReferralEngine.REFERRER_BONUS_POINTS} PTS from friend invite(s)!"
          }
        }.onFailure { err ->
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Could not claim referral bonus.")
        }
      } finally {
        isClaimingReferralFlow.value = false
      }
    }
  }

  fun markNotificationRead(id: String) {
    viewModelScope.launch {
      runCatching { container.userWalletRepository.markNotificationRead(id) }
    }
  }

  fun requestDeletion(reason: String) {
    if (deletionSubmitJob?.isActive == true) return
    deletionSubmitJob = viewModelScope.launch {
      runCatching { container.userWalletRepository.requestAccountDeletion(reason) }
        .onSuccess { feedbackMessageFlow.value = "Deletion request logged." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Could not submit deletion request.")
        }
    }
  }

  fun recordRewardedAdCompletion(
    adUnitId: String,
    triggerSource: String,
    scannedCode: String,
    adValueMicros: Long,
    currencyCode: String,
    precisionType: Int,
    rewardType: String,
    rewardAmount: Int,
  ) {
    viewModelScope.launch {
      val result = container.earningsRepository.recordRewardedAdCompletion(
        adUnitId = adUnitId,
        triggerSource = triggerSource,
        scannedCode = scannedCode,
        adValueMicros = adValueMicros,
        currencyCode = currencyCode,
        precisionType = precisionType,
        rewardType = rewardType,
        rewardAmount = rewardAmount,
      )
      result.onSuccess { reward ->
        val shareText = EarningsEngine.formatUsdFromMicros(reward.userShareMicros)
        val totalText = EarningsEngine.formatUsdFromMicros(reward.adValueMicros)
        feedbackMessageFlow.value = "Ad completed! Credited +$shareText (10% of $totalText ad value)."
      }.onFailure { err ->
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Unable to record ad completion reward.")
      }
    }
  }

  fun submitUsdtWithdrawal(
    walletAddress: String,
    amountMicros: Long,
    onSuccess: () -> Unit = {},
  ) {
    if (withdrawalSubmitJob?.isActive == true) return
    withdrawalSubmitJob = viewModelScope.launch {
      val name = uiState.value.userProfile?.displayName
        ?: uiState.value.firebaseUser?.displayName
        ?: "Shopper"
      val result = container.earningsRepository.submitUsdtWithdrawal(
        walletAddress = walletAddress,
        amountMicros = amountMicros,
        userDisplayName = name,
      )
      result.onSuccess { req ->
        val formatted = EarningsEngine.formatUsdFromMicros(req.amountMicros)
        feedbackMessageFlow.value = "Binance USDT BEP-20 withdrawal ($formatted) submitted for review."
        onSuccess()
      }.onFailure { err ->
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "Could not submit USDT withdrawal.")
      }
    }
  }

  // --- Admin Governance Actions ---
  fun reviewPayoutRequest(request: PayoutRequest, newStatus: PayoutStatus, adminNotes: String) {
    viewModelScope.launch {
      runCatching { container.adminRepository.reviewPayoutRequest(request, newStatus, adminNotes) }
        .onSuccess { feedbackMessageFlow.value = "Payout marked ${newStatus.name}." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Payout update failed.")
        }
    }
  }

  fun reviewUsdtWithdrawal(
    request: WithdrawalRequest,
    newStatus: WithdrawalStatus,
    adminNotes: String,
    txHash: String,
  ) {
    viewModelScope.launch {
      runCatching {
        container.adminRepository.reviewWithdrawalRequest(
          request = request,
          newStatus = newStatus,
          adminNotes = adminNotes,
          txHash = txHash,
        )
      }.onSuccess {
        feedbackMessageFlow.value = "USDT BEP-20 withdrawal marked ${newStatus.name}."
      }.onFailure { err ->
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(err, "USDT withdrawal update failed.")
      }
    }
  }

  fun updateUserAccountStatus(targetUserId: String, newStatus: String, reason: String) {
    viewModelScope.launch {
      runCatching { container.adminRepository.updateUserAccountStatus(targetUserId, newStatus, reason) }
        .onSuccess { feedbackMessageFlow.value = "User account updated to $newStatus." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Could not update user status.")
        }
    }
  }

  fun adminCreditBonusPoints(targetUserId: String, bonusPoints: Long, reason: String) {
    viewModelScope.launch {
      runCatching { container.adminRepository.adminCreditBonusPoints(targetUserId, bonusPoints, reason) }
        .onSuccess { feedbackMessageFlow.value = "+$bonusPoints PTS credited to user wallet." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Could not credit bonus points.")
        }
    }
  }

  fun approveReceipt(receipt: ReceiptSubmission, rewardPoints: Long) {
    viewModelScope.launch {
      runCatching { container.adminRepository.approveReceiptAndCredit(receipt, rewardPoints) }
        .onSuccess { feedbackMessageFlow.value = "Receipt approved & +$rewardPoints PTS credited." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Approval failed.")
        }
    }
  }

  fun rejectReceipt(receipt: ReceiptSubmission, reason: String) {
    viewModelScope.launch {
      runCatching { container.adminRepository.rejectReceipt(receipt, reason) }
        .onSuccess { feedbackMessageFlow.value = "Receipt rejected with audit log." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Rejection failed.")
        }
    }
  }

  fun createCampaign(
    partnerName: String,
    title: String,
    terms: String,
    rewardPoints: Long,
    countries: List<String>,
  ) {
    viewModelScope.launch {
      runCatching {
        container.adminRepository.createCampaign(partnerName, title, terms, rewardPoints, countries)
      }.onSuccess {
        feedbackMessageFlow.value = "Campaign '$title' published."
      }.onFailure {
        feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Campaign creation failed.")
      }
    }
  }

  fun updateCampaignStatus(campaign: Campaign, newStatus: CampaignStatus) {
    viewModelScope.launch {
      runCatching { container.adminRepository.updateCampaignStatus(campaign, newStatus) }
        .onSuccess { feedbackMessageFlow.value = "Campaign updated to ${newStatus.name}." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Campaign update failed.")
        }
    }
  }

  fun verifyCatalogProduct(product: CatalogProduct) {
    viewModelScope.launch {
      runCatching { container.adminRepository.verifyProductRecord(product) }
        .onSuccess { feedbackMessageFlow.value = "${product.name} marked Verified Merchant." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Verification failed.")
        }
    }
  }

  fun completeDeletionRequest(request: DeletionRequest) {
    viewModelScope.launch {
      runCatching { container.adminRepository.completeDeletionRequest(request) }
        .onSuccess { feedbackMessageFlow.value = "Deletion request marked COMPLETED." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Update failed.")
        }
    }
  }

  fun reverseTransaction(tx: RewardTransaction, reason: String) {
    viewModelScope.launch {
      runCatching { container.adminRepository.reverseTransaction(tx, reason) }
        .onSuccess { feedbackMessageFlow.value = "Transaction reversed with audit entry." }
        .onFailure {
          feedbackMessageFlow.value = FirestoreErrorHandler.userFacingMessage(it, "Reversal failed.")
        }
    }
  }

  suspend fun fetchUserLedgerForAdmin(userId: String): Pair<RewardWallet, List<RewardTransaction>> {
    val wallet = container.adminRepository.fetchUserWalletSnapshot(userId)
    val txs = container.adminRepository.fetchUserTransactions(userId)
    return wallet to txs
  }

  companion object {
    fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T = MainAppViewModel(container) as T
    }
  }
}
