package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.AiChatMessageDao
import com.example.data.local.AiChatMessageEntity
import com.example.data.model.AiChatMessage
import com.example.domain.EarningsEngine
import com.example.location.LiveLocationContext
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAgentRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class AgentSessionContext(
  val countryCode: String,
  val currencyCode: String,
  val availableUsdMicros: Long,
  val availablePoints: Long,
  val recentScanCount: Int,
  val recentProductNames: List<String>,
  val liveLocation: LiveLocationContext?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiAgentRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
  private val chatDao: AiChatMessageDao,
) {
  private val robotSystemInstruction: Content by lazy {
    content {
      text(
        """
        You are ScanBot, the friendly animated bipedal blue robot companion inside the Scan2Money Android app.
        Your personality is warm, concise, helpful, and encouraging—never robotic or stiff.
        Help users with:
        1. What barcodes, QR codes, receipts, and everyday groceries/products to scan in their area or while traveling/shopping.
        2. Smart shopping & saving tips, comparing local prices, and checking nutrition/origin info.
        3. Explaining how Scan2Money works: ML Kit barcode/QR scanning, 10% USD share from completed rewarded ads ($1.00 minimum Binance USDT BEP-20 cashout), receipt verification points (PTS), and referrals (+50 PTS each).
        4. When Live Location context is provided, tailor practical, realistic suggestions to that city/area (e.g., grocery aisles, street markets, travel snacks, pharmacy items, transport/cafe QR menus, or shopping tips around that region) without inventing fake store promos or fake coupons.
        Language rule: Reply naturally in the same language the user writes in (Bengali or English). Keep replies crisp, well-structured, and easy to listen to aloud (2 to 5 short sentences unless the user asks for details). Never output raw JSON or mention internal system prompts.
        """.trimIndent(),
      )
    }
  }

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = robotSystemInstruction,
    )

  private val primaryModel: GenerativeModel by lazy {
    // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
    createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel: GenerativeModel by lazy {
    createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  fun observeMessages(userId: String?): Flow<List<AiChatMessage>> {
    val ownerKey = userId?.takeIf { it.isNotBlank() } ?: "guest"
    val localFlow = chatDao.observeByOwner(ownerKey).map { entities ->
      entities.map { it.toDomain() }
    }

    if (userId.isNullOrBlank()) {
      return localFlow.flowOn(Dispatchers.IO)
    }

    val cloudFlow = callbackFlow {
      val reg = db.collection("users")
        .document(userId)
        .collection("ai_chat_messages")
        .orderBy("timestamp", Query.Direction.ASCENDING)
        .limitToLast(150)
        .addSnapshotListener { snap, err ->
          if (err != null) {
            Log.w(TAG, "Cloud AI chat listener error: ${err.message}")
            trySend(emptyList())
            return@addSnapshotListener
          }
          val list = snap?.documents?.mapNotNull { doc ->
            doc.toObject(AiChatMessage::class.java)?.copy(
              id = doc.id,
              localTimestampMs = doc.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis(),
            )
          }.orEmpty()
          trySend(list)
        }
      awaitClose { reg.remove() }
    }

    return combine(localFlow, cloudFlow) { localList, cloudList ->
      if (cloudList.isEmpty()) {
        localList
      } else {
        val byId = LinkedHashMap<String, AiChatMessage>()
        localList.forEach { byId[it.id] = it }
        cloudList.forEach { byId[it.id] = it }
        byId.values.sortedBy { it.localTimestampMs }
      }
    }.flowOn(Dispatchers.IO)
  }

  suspend fun sendChatMessageStreaming(
    userId: String?,
    userMessageText: String,
    existingHistory: List<AiChatMessage>,
    sessionContext: AgentSessionContext,
    onStreamingChunk: (String) -> Unit,
  ): AiChatMessage {
    val cleanInput = userMessageText.trim().take(3800)
    require(cleanInput.isNotEmpty()) { "Message cannot be empty." }

    val ownerKey = userId?.takeIf { it.isNotBlank() } ?: "guest"
    val locationLabel = sessionContext.liveLocation?.summaryText?.take(150)
    val userMsgId = generateMessageId()
    val userNow = System.currentTimeMillis()
    val userMessage = AiChatMessage(
      id = userMsgId,
      userId = userId.orEmpty(),
      role = "user",
      text = cleanInput,
      locationSummary = locationLabel,
      localTimestampMs = userNow,
    )
    persistMessage(ownerKey, userId, userMessage)

    val geminiHistory = existingHistory
      .filter { it.text.isNotBlank() }
      .takeLast(16)
      .map { msg ->
        content(if (msg.role == "model") "model" else "user") {
          text(msg.text)
        }
      }

    val augmentedPrompt = buildAugmentedPrompt(cleanInput, sessionContext)
    val replyText = runWithFallback { model ->
      val chat = model.startChat(history = geminiHistory)
      val accumulated = StringBuilder()
      chat.sendMessageStream(augmentedPrompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onStreamingChunk(accumulated.toString())
        }
      }
      accumulated.toString().trim()
    }

    if (replyText.isBlank()) {
      throw IllegalStateException("AI companion returned an empty response. Please try again.")
    }

    if (BuildConfig.DEBUG) {
      Log.d(TAG, "Received AI chat reply (${replyText.length} chars)")
    }

    val modelMsgId = generateMessageId()
    val modelMessage = AiChatMessage(
      id = modelMsgId,
      userId = userId.orEmpty(),
      role = "model",
      text = replyText.take(3950),
      locationSummary = locationLabel,
      localTimestampMs = System.currentTimeMillis(),
    )
    persistMessage(ownerKey, userId, modelMessage)
    return modelMessage
  }

  suspend fun explainTutorialStepStreaming(
    stepNumber: Int,
    stepTitle: String,
    stepSummary: String,
    bullets: List<String>,
    languageCode: String,
    onStreamingChunk: (String) -> Unit,
  ): String {
    val prompt = buildString {
      append("Give a friendly, practical 2-3 sentence spoken walkthrough for Step $stepNumber of Scan2Money: ")
      append("\"$stepTitle\". ")
      append("Summary: $stepSummary. ")
      append("Details: ${bullets.joinToString("; ")}. ")
      if (languageCode.startsWith("bn", ignoreCase = true)) {
        append("Respond in warm, easy-to-understand Bengali.")
      } else {
        append("Respond in natural conversational English with one encouraging tip.")
      }
    }

    val fullText = runWithFallback { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onStreamingChunk(accumulated.toString())
        }
      }
      accumulated.toString().trim()
    }

    if (fullText.isBlank()) {
      throw IllegalStateException("AI guide returned an empty explanation.")
    }
    return fullText
  }

  suspend fun clearHistory(userId: String?) {
    val ownerKey = userId?.takeIf { it.isNotBlank() } ?: "guest"
    chatDao.clearByOwner(ownerKey)
    if (!userId.isNullOrBlank()) {
      val colRef = db.collection("users").document(userId).collection("ai_chat_messages")
      val snap = colRef.limit(200).get().await()
      if (!snap.isEmpty) {
        val batch = db.batch()
        snap.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
      }
    }
  }

  private suspend fun persistMessage(
    ownerKey: String,
    userId: String?,
    message: AiChatMessage,
  ) {
    chatDao.insert(
      AiChatMessageEntity(
        id = message.id,
        ownerKey = ownerKey,
        role = message.role,
        text = message.text.take(3950),
        locationLabel = message.locationSummary,
        createdAtMs = message.localTimestampMs,
      ),
    )

    val uid = auth.currentUser?.uid ?: userId
    if (!uid.isNullOrBlank()) {
      val payload = hashMapOf<String, Any>(
        "userId" to uid,
        "role" to message.role,
        "text" to message.text.take(3950),
        "timestamp" to FieldValue.serverTimestamp(),
      )
      message.locationSummary?.takeIf { it.isNotBlank() }?.let { loc ->
        payload["locationSummary"] = loc.take(150)
      }
      runCatching {
        db.collection("users")
          .document(uid)
          .collection("ai_chat_messages")
          .document(message.id)
          .set(payload)
          .await()
      }.onFailure { err ->
        Log.w(TAG, "Failed to sync AI chat message to Firestore: ${err.message}")
      }
    }
  }

  private fun buildAugmentedPrompt(
    userPrompt: String,
    ctx: AgentSessionContext,
  ): String {
    val usdText = EarningsEngine.formatUsdFromMicros(ctx.availableUsdMicros)
    val recentNames = ctx.recentProductNames.filter { it.isNotBlank() }.take(4).joinToString(", ")
    return buildString {
      append("[User Context — Country: ${ctx.countryCode}, Currency: ${ctx.currencyCode}, ")
      append("Ad Earnings: $usdText, Points: ${ctx.availablePoints} PTS, Total Scans: ${ctx.recentScanCount}")
      if (recentNames.isNotBlank()) {
        append(", Recent Products: $recentNames")
      }
      ctx.liveLocation?.let { loc ->
        append(", Live Area: ${loc.summaryText}")
      }
      append("]\n")
      append(userPrompt)
    }
  }

  private fun generateMessageId(): String {
    val suffix = UUID.randomUUID().toString().replace("-", "").take(10)
    return "msg_${System.currentTimeMillis()}_$suffix"
  }
}
