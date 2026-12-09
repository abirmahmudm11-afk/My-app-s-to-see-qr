package com.example.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

class FirestoreStructuredException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

object FirestoreErrorHandler {
  fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth,
  ): Nothing {
    val user = auth.currentUser
    val providerArray = JSONArray()
    user?.providerData?.forEach { info ->
      providerArray.put(
        JSONObject().apply {
          put("providerId", info.providerId)
          put("email", info.email)
        },
      )
    }

    val authJson = JSONObject().apply {
      put("userId", user?.uid)
      put("email", user?.email)
      put("emailVerified", user?.isEmailVerified)
      put("isAnonymous", user?.isAnonymous)
      put("tenantId", user?.tenantId)
      put("providerInfo", providerArray)
    }

    val payload = JSONObject().apply {
      put("error", error.message ?: error.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authJson)
    }

    val jsonString = payload.toString()
    Log.e("FirestoreErrorHandler", "Firestore Error: $jsonString")
    throw FirestoreStructuredException(jsonString, error)
  }

  fun userFacingMessage(error: Throwable, fallback: String): String {
    val root = (error as? FirestoreStructuredException)?.cause ?: error
    val extractedError = runCatching {
      val msg = error.message.orEmpty().trim()
      if (msg.startsWith("{")) {
        JSONObject(msg).optString("error").ifBlank { msg }
      } else {
        msg
      }
    }.getOrElse { error.message.orEmpty() }

    val lower = "${root.message.orEmpty()} $extractedError".lowercase()
    return when {
      lower.contains("permission_denied") || lower.contains("missing or insufficient permissions") ->
        "Action blocked by permissions. Make sure you are signed in with the right account."
      lower.contains("unauthenticated") ->
        "Please sign in with Google to save cloud changes."
      lower.contains("unavailable") || lower.contains("deadline_exceeded") || lower.contains("offline") || lower.contains("network") ->
        "Cloud sync is temporarily unreachable. Check your internet connection and try again."
      lower.contains("already_exists") ->
        "This record has already been submitted."
      extractedError.isNotBlank() && !extractedError.trimStart().startsWith("{") ->
        extractedError.substringAfter(": ").takeIf {
          extractedError.startsWith("PERMISSION_DENIED:") || extractedError.startsWith("FAILED_PRECONDITION:")
        }?.ifBlank { fallback } ?: extractedError
      else -> fallback
    }
  }
}
