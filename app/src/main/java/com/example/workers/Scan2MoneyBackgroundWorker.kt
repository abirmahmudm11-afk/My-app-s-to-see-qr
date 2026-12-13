package com.example.workers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.di.AppContainer
import com.example.notifications.DailyReminderScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class BackgroundSyncSnapshot(
  val lastSyncEpochMs: Long = 0L,
  val cachedProductCount: Int = 0,
  val statusLabel: String = "Auto-syncs every 6h on network",
  val isSyncing: Boolean = false,
) {
  fun formattedSummary(): String {
    if (isSyncing) return "Syncing catalog & cloud reminders in background…"
    if (lastSyncEpochMs <= 0L) return statusLabel
    val timeText = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(lastSyncEpochMs))
    return if (cachedProductCount > 0) {
      "Synced $timeText · $cachedProductCount catalog items"
    } else {
      "Synced $timeText · $statusLabel"
    }
  }
}

object BackgroundSyncStatusStore {
  private const val PREFS_NAME = "scan2money_bg_sync_status"
  private const val KEY_LAST_SYNC_MS = "last_sync_ms"
  private const val KEY_CACHED_COUNT = "cached_count"
  private const val KEY_STATUS_LABEL = "status_label"

  private val _snapshotFlow = MutableStateFlow(BackgroundSyncSnapshot())
  val snapshotFlow: StateFlow<BackgroundSyncSnapshot> = _snapshotFlow.asStateFlow()

  fun hydrate(context: Context) {
    runCatching {
      val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      _snapshotFlow.value = BackgroundSyncSnapshot(
        lastSyncEpochMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L),
        cachedProductCount = prefs.getInt(KEY_CACHED_COUNT, 0),
        statusLabel = prefs.getString(KEY_STATUS_LABEL, null) ?: "Auto-syncs every 6h on network",
        isSyncing = false,
      )
    }
  }

  fun markSyncing(context: Context) {
    hydrateIfNeeded(context)
    _snapshotFlow.value = _snapshotFlow.value.copy(
      isSyncing = true,
      statusLabel = "Syncing catalog & reminders…",
    )
  }

  fun recordSuccess(
    context: Context,
    cachedProductCount: Int,
    detail: String = "Background sync complete",
  ) {
    val now = System.currentTimeMillis()
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putLong(KEY_LAST_SYNC_MS, now)
        .putInt(KEY_CACHED_COUNT, cachedProductCount)
        .putString(KEY_STATUS_LABEL, detail)
        .apply()
    }
    _snapshotFlow.value = BackgroundSyncSnapshot(
      lastSyncEpochMs = now,
      cachedProductCount = cachedProductCount,
      statusLabel = detail,
      isSyncing = false,
    )
  }

  fun recordFailureOrRetry(context: Context, detail: String) {
    hydrateIfNeeded(context)
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_STATUS_LABEL, detail)
        .apply()
    }
    _snapshotFlow.value = _snapshotFlow.value.copy(
      statusLabel = detail,
      isSyncing = false,
    )
  }

  private fun hydrateIfNeeded(context: Context) {
    if (_snapshotFlow.value.lastSyncEpochMs == 0L) {
      hydrate(context)
    }
  }
}

class BackgroundSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
    BackgroundSyncStatusStore.markSyncing(applicationContext)
    try {
      val container = AppContainer(applicationContext)
      val prefs = withTimeoutOrNull(4_000L) {
        container.preferencesDataStore.preferencesFlow.first()
      }

      if (prefs != null) {
        if (prefs.dailyReminderEnabled) {
          DailyReminderScheduler.scheduleDailyReminder(
            context = applicationContext,
            hour = prefs.dailyReminderHour,
            minute = prefs.dailyReminderMinute,
          )
        } else {
          DailyReminderScheduler.cancelDailyReminder(applicationContext)
        }
      }

      withTimeoutOrNull(18_000L) {
        container.productRepository.preloadLiveCatalog(forceRefresh = true)
      }

      val currentUser = container.auth.currentUser
      if (currentUser != null && prefs != null) {
        withTimeoutOrNull(8_000L) {
          container.userWalletRepository.ensureAccountInitialized(
            userId = currentUser.uid,
            displayName = currentUser.displayName ?: currentUser.email?.substringBefore("@") ?: "Shopper",
            countryCode = prefs.countryCode,
            languageCode = prefs.languageCode,
            darkThemeEnabled = prefs.darkThemeEnabled,
          )
        }
      }

      val cachedCount = runCatching { container.localDatabase.cachedProductDao().count() }.getOrDefault(0)
      BackgroundSyncStatusStore.recordSuccess(
        context = applicationContext,
        cachedProductCount = cachedCount,
      )
      Result.success()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Background sync failed (attempt $runAttemptCount): ${e.message}", e)
      if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
        BackgroundSyncStatusStore.recordFailureOrRetry(
          context = applicationContext,
          detail = "Waiting for network to retry sync",
        )
        Result.retry()
      } else {
        BackgroundSyncStatusStore.recordFailureOrRetry(
          context = applicationContext,
          detail = "Last sync skipped; will retry next cycle",
        )
        Result.failure()
      }
    }
  }

  companion object {
    private const val TAG = "BackgroundSyncWorker"
    private const val MAX_RETRY_ATTEMPTS = 3
  }
}

object BackgroundWorkScheduler {
  const val PERIODIC_SYNC_WORK_NAME = "scan2money_periodic_sync"
  const val IMMEDIATE_SYNC_WORK_NAME = "scan2money_immediate_sync"

  fun schedulePeriodicSync(context: Context): Boolean {
    val appCtx = context.applicationContext
    BackgroundSyncStatusStore.hydrate(appCtx)
    val workManager = runCatching { WorkManager.getInstance(appCtx) }.getOrNull() ?: return false

    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .setRequiresBatteryNotLow(true)
      .build()

    val periodicRequest = PeriodicWorkRequestBuilder<BackgroundSyncWorker>(
      6,
      TimeUnit.HOURS,
    )
      .setConstraints(constraints)
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
      .build()

    return runCatching {
      workManager.enqueueUniquePeriodicWork(
        PERIODIC_SYNC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        periodicRequest,
      )
      true
    }.getOrDefault(false)
  }

  fun triggerImmediateSync(context: Context): Boolean {
    val appCtx = context.applicationContext
    BackgroundSyncStatusStore.markSyncing(appCtx)
    val workManager = runCatching { WorkManager.getInstance(appCtx) }.getOrNull()
    if (workManager == null) {
      BackgroundSyncStatusStore.recordFailureOrRetry(appCtx, "Background scheduler unavailable")
      return false
    }

    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()

    val immediateRequest = OneTimeWorkRequestBuilder<BackgroundSyncWorker>()
      .setConstraints(constraints)
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
      .build()

    return runCatching {
      workManager.enqueueUniqueWork(
        IMMEDIATE_SYNC_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        immediateRequest,
      )
      true
    }.getOrDefault(false)
  }
}

class ReminderBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
      return
    }
    val appCtx = context.applicationContext
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        BackgroundWorkScheduler.schedulePeriodicSync(appCtx)
        val prefs = withTimeoutOrNull(4_000L) {
          AppContainer(appCtx).preferencesDataStore.preferencesFlow.first()
        }
        if (prefs != null) {
          if (prefs.dailyReminderEnabled) {
            DailyReminderScheduler.scheduleDailyReminder(
              context = appCtx,
              hour = prefs.dailyReminderHour,
              minute = prefs.dailyReminderMinute,
            )
          } else {
            DailyReminderScheduler.cancelDailyReminder(appCtx)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
