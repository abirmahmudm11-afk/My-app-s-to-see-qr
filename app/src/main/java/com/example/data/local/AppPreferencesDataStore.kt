package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "scan2money_prefs")

class AppPreferencesDataStore(private val context: Context) {
  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
    val GUEST_MODE = booleanPreferencesKey("guest_mode")
    val COUNTRY_CODE = stringPreferencesKey("country_code")
    val LANGUAGE_CODE = stringPreferencesKey("language_code")
    val MARKETING_CONSENT = booleanPreferencesKey("marketing_consent")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    val AUTO_REWARDED_AD_ON_SCAN = booleanPreferencesKey("auto_rewarded_ad_on_scan")
  }

  val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
    AppPreferences(
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      tutorialCompleted = prefs[Keys.TUTORIAL_COMPLETED] ?: false,
      guestMode = prefs[Keys.GUEST_MODE] ?: false,
      countryCode = prefs[Keys.COUNTRY_CODE] ?: "US",
      languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
      marketingConsent = prefs[Keys.MARKETING_CONSENT] ?: false,
      darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
      reducedMotionEnabled = prefs[Keys.REDUCED_MOTION] ?: false,
      autoRewardedAdOnScan = prefs[Keys.AUTO_REWARDED_AD_ON_SCAN] ?: false,
    )
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setTutorialCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.TUTORIAL_COMPLETED] = completed }
  }

  suspend fun setGuestMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.GUEST_MODE] = enabled }
  }

  suspend fun setRegion(countryCode: String, languageCode: String) {
    context.dataStore.edit {
      it[Keys.COUNTRY_CODE] = countryCode.uppercase().take(2)
      it[Keys.LANGUAGE_CODE] = languageCode.lowercase().take(10)
    }
  }

  suspend fun setMarketingConsent(enabled: Boolean) {
    context.dataStore.edit { it[Keys.MARKETING_CONSENT] = enabled }
  }

  suspend fun setDarkTheme(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
  }

  suspend fun setReducedMotion(enabled: Boolean) {
    context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
  }

  suspend fun setAutoRewardedAdOnScan(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_REWARDED_AD_ON_SCAN] = enabled }
  }
}
