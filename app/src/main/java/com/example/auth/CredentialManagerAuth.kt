package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class CredentialManagerAuth(private val auth: FirebaseAuth) {

  private tailrec fun Context.unwrapActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.unwrapActivity()
    else -> null
  }

  private fun checkPlayServicesStatus(context: Context): Int =
    GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)

  private fun isPlayServicesBlocked(status: Int): Boolean = status in setOf(
    ConnectionResult.SERVICE_MISSING,
    ConnectionResult.SERVICE_DISABLED,
    ConnectionResult.SERVICE_INVALID,
  )

  private suspend fun authenticateWithCredential(credential: Credential): Result<FirebaseUser> {
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      val authResult = try {
        withTimeout(25_000L) {
          auth.signInWithCredential(firebaseCred).await()
        }
      } catch (_: TimeoutCancellationException) {
        return Result.failure(
          IllegalStateException(
            "Firebase sign-in timed out while contacting Google servers. Check your internet connection and retry.",
          ),
        )
      }
      val user = authResult.user
        ?: return Result.failure(IllegalStateException("Google sign-in returned no user."))
      return Result.success(user)
    }
    return Result.failure(IllegalStateException("Unsupported credential returned by Credential Manager."))
  }

  private fun isDeveloperOrConfigError(raw: String): Boolean =
    raw.contains("10:") ||
      raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
      raw.contains("reauth", ignoreCase = true) ||
      raw.contains("blocked", ignoreCase = true)

  suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
    val activity = activityContext.unwrapActivity()
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
      return Result.failure(
        IllegalStateException("Sign-in requires an active foreground screen. Please try again."),
      )
    }

    return try {
      val credentialManager = CredentialManager.create(activity)
      val webClientId = activity.getString(R.string.default_web_client_id).trim()
      if (webClientId.isEmpty()) {
        return Result.failure(IllegalStateException("Google Sign-In configuration missing (default_web_client_id)."))
      }

      // Keep exactly one credential option per GetCredentialRequest for API 36 compatibility.
      val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
        .build()
      val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInWithGoogleOption)
        .build()

      val result = try {
        credentialManager.getCredential(activity, primaryRequest)
      } catch (primaryErr: Exception) {
        if (primaryErr is CancellationException || primaryErr is GetCredentialCancellationException) {
          throw primaryErr
        }
        val rawPrimary = (primaryErr as? GetCredentialException)?.errorMessage?.toString().orEmpty() +
          " " + primaryErr.message.orEmpty()
        val isConfigFatal = primaryErr is GetCredentialProviderConfigurationException ||
          isDeveloperOrConfigError(rawPrimary)
        val shouldTryFallback = !isConfigFatal && (
          primaryErr is NoCredentialException ||
            primaryErr is GetCredentialUnsupportedException ||
            primaryErr is GetCredentialInterruptedException ||
            primaryErr is GetCredentialUnknownException ||
            primaryErr is GetCredentialCustomException
          )
        if (!shouldTryFallback || activity.isFinishing || activity.isDestroyed) {
          throw primaryErr
        }
        Log.w(
          "Auth",
          "Primary GetSignInWithGoogleOption fallback (${primaryErr.javaClass.simpleName}), trying GetGoogleIdOption",
          primaryErr,
        )
        if (primaryErr is GetCredentialInterruptedException) {
          delay(120L)
        }
        val fallbackOption = GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(false)
          .setServerClientId(webClientId)
          .setAutoSelectEnabled(false)
          .build()
        val fallbackRequest = GetCredentialRequest.Builder()
          .addCredentialOption(fallbackOption)
          .build()
        credentialManager.getCredential(activity, fallbackRequest)
      }

      authenticateWithCredential(result.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
      val raw = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message.orEmpty()
      val message = if (isDeveloperOrConfigError(raw)) {
        "Google Sign-In OAuth/SHA-1 configuration mismatch. Ensure your signing key SHA-1 is registered and Google Auth is enabled in Firebase."
      } else {
        "Google sign-in was cancelled. Tap Retry Google Sign-In to try again or use Guest Mode."
      }
      Result.failure(IllegalStateException(message))
    } catch (e: GetCredentialInterruptedException) {
      Log.w("Auth", "Google Sign-In interrupted: ${e.message}", e)
      Result.failure(
        IllegalStateException(
          "Google sign-in was interrupted. Please tap Retry Google Sign-In.",
        ),
      )
    } catch (e: GetCredentialUnsupportedException) {
      Log.w("Auth", "Credential Manager unsupported on device: ${e.message}", e)
      Result.failure(
        IllegalStateException(
          "Google Credential Manager is unsupported on this device or emulator image. Update Google Play Services or use Guest Mode.",
        ),
      )
    } catch (e: NoCredentialException) {
      Log.w("Auth", "No Google credentials found on device: ${e.message}", e)
      Result.failure(
        IllegalStateException(
          "No Google account available on this device. Add a Google account in Android Settings or continue in Guest Mode.",
        ),
      )
    } catch (e: GetCredentialException) {
      Log.e("Auth", "Credential Manager error during Google sign-in (${e.type}): ${e.message}", e)
      val playStatus = withContext(Dispatchers.Default) { checkPlayServicesStatus(activity) }
      val availability = GoogleApiAvailability.getInstance()
      if (playStatus != ConnectionResult.SUCCESS && availability.isUserResolvableError(playStatus)) {
        withContext(Dispatchers.Main) {
          if (!activity.isFinishing && !activity.isDestroyed) {
            runCatching {
              availability.getErrorDialog(activity, playStatus, 9001)?.show()
            }
          }
        }
      }
      Result.failure(IllegalStateException(mapGetCredentialException(e)))
    } catch (e: FirebaseAuthException) {
      Log.e("Auth", "Firebase Auth error (${e.errorCode}): ${e.message}", e)
      Result.failure(IllegalStateException(mapFirebaseAuthExceptionMessage(e)))
    } catch (e: FirebaseNetworkException) {
      Log.e("Auth", "Firebase Network error: ${e.message}", e)
      Result.failure(
        IllegalStateException(
          "Network unavailable while verifying your Google account. Check your connection and retry.",
        ),
      )
    } catch (e: ApiException) {
      Log.e("Auth", "Google Play Services ApiException code=${e.statusCode}: ${e.message}", e)
      Result.failure(IllegalStateException(mapApiExceptionMessage(e)))
    } catch (e: Exception) {
      Log.e("Auth", "Firebase sign-in failed: ${e.message}", e)
      Result.failure(
        IllegalStateException(
          e.message ?: "Unable to connect your Google account. Please try again.",
        ),
      )
    }
  }

  internal fun mapFirebaseAuthExceptionMessage(e: FirebaseAuthException): String = when (e.errorCode) {
    "ERROR_OPERATION_NOT_ALLOWED" ->
      "Google Sign-In is not enabled in Firebase Authentication for this project. Enable the Google provider in Firebase Console."
    "ERROR_INVALID_CREDENTIAL" ->
      "Google credential was rejected by Firebase Auth. Verify Web Client ID and SHA-1 fingerprints in Firebase Console."
    "ERROR_NETWORK_REQUEST_FAILED" ->
      "Network unavailable while verifying your Google account."
    "ERROR_USER_DISABLED" ->
      "This account has been disabled by an administrator."
    else -> e.localizedMessage ?: "Firebase rejected the Google credential. Please try again."
  }

  internal fun mapGetCredentialException(e: GetCredentialException): String {
    val raw = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message.orEmpty()
    return when {
      isDeveloperOrConfigError(raw) ->
        "Google Sign-In OAuth configuration mismatch (verify app SHA-1 fingerprint & Web Client ID in Firebase Console)."
      raw.contains("network", ignoreCase = true) || raw.contains("7:") ->
        "Network error connecting to Google Sign-In. Check your internet connection."
      raw.contains("16:") || raw.contains("cancel", ignoreCase = true) ->
        "Google sign-in was cancelled. Tap Retry Google Sign-In or continue as Guest."
      raw.isNotBlank() -> raw
      else -> "Google sign-in unavailable. Please check Google Play Services."
    }
  }

  internal fun mapApiExceptionMessage(e: ApiException): String = when (e.statusCode) {
    CommonStatusCodes.NETWORK_ERROR -> "Network error communicating with Google Play Services."
    CommonStatusCodes.CANCELED -> "Google sign-in was cancelled."
    CommonStatusCodes.DEVELOPER_ERROR -> "Google Sign-In OAuth/SHA-1 mismatch detected. Verify Firebase app configuration."
    CommonStatusCodes.SIGN_IN_REQUIRED -> "Sign-in is required on your Google account."
    12500 -> "Google Sign-In failed. Ensure Google Play Services is updated and an account is logged in."
    12501 -> "Google sign-in was cancelled."
    else -> "Google Play Services error (${e.statusCode}). Check connection or use Guest Mode."
  }

  suspend fun attemptAutoSignIn(activityContext: Context): FirebaseUser? {
    if (auth.currentUser != null) return auth.currentUser
    val activity = activityContext.unwrapActivity() ?: return null
    if (activity.isFinishing || activity.isDestroyed) return null
    if (activity is LifecycleOwner && !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
      return null
    }
    val playStatus = withContext(Dispatchers.Default) { checkPlayServicesStatus(activity) }
    if (isPlayServicesBlocked(playStatus)) return null
    return try {
      val credentialManager = CredentialManager.create(activity)
      val webClientId = activity.getString(R.string.default_web_client_id).trim()
      if (webClientId.isEmpty()) return null
      val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()

      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

      val result = withTimeoutOrNull(8_000L) {
        credentialManager.getCredential(activity, request)
      } ?: return null
      authenticateWithCredential(result.credential).getOrNull()
    } catch (e: CancellationException) {
      throw e
    } catch (_: NoCredentialException) {
      null
    } catch (_: GetCredentialCancellationException) {
      null
    } catch (_: Exception) {
      null
    }
  }

  suspend fun signOut(context: Context) {
    auth.signOut()
    withContext(NonCancellable) {
      runCatching {
        withTimeoutOrNull(3_000L) {
          CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
      }.onFailure { err ->
        Log.w("Auth", "Failed to clear credential state on sign-out", err)
      }
    }
  }
}
