package com.example.data.repository

import com.example.data.model.ReferralClaim
import com.example.data.model.ReferralCodeRecord
import com.example.data.model.ReferralStatus
import com.example.data.model.RewardWallet
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.domain.ReferralEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ReferralRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) {
  suspend fun ensureMyReferralCode(userId: String, displayName: String): Result<ReferralCodeRecord> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Sign in with Google first."))
    if (uid != userId) {
      return Result.failure(IllegalStateException("Authenticated user mismatch."))
    }
    val code = ReferralEngine.generateReferralCode(uid)
    val cleanName = displayName.trim().ifEmpty {
      auth.currentUser?.email?.substringBefore("@") ?: "Shopper"
    }.take(80)
    val codeRef = db.collection("referral_codes").document(code)
    val path = "referral_codes/$code"
    return try {
      val snap = codeRef.get().await()
      if (!snap.exists()) {
        codeRef.set(
          hashMapOf(
            "code" to code,
            "ownerUserId" to uid,
            "ownerDisplayName" to cleanName,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      val fresh = codeRef.get().await()
      val record = fresh.toObject(
        ReferralCodeRecord::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      )?.copy(id = fresh.id)
        ?: ReferralCodeRecord(id = code, code = code, ownerUserId = uid, ownerDisplayName = cleanName)
      Result.success(record)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
      } catch (handled: Exception) {
        Result.failure(handled)
      }
    }
  }

  fun observeMySentReferrals(userId: String): Flow<List<ReferralClaim>> = callbackFlow {
    val reg = db.collection("referrals")
      .whereEqualTo("referrerUserId", userId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          if (auth.currentUser?.uid == userId) close(error)
          return@addSnapshotListener
        }
        val list = snap?.documents?.mapNotNull { doc ->
          doc.toObject(ReferralClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.copy(id = doc.id)
        }?.sortedByDescending { it.createdAt?.seconds ?: 0L } ?: emptyList()
        trySend(list)
      }
    awaitClose { reg.remove() }
  }

  fun observeMyClaimedReferral(userId: String): Flow<ReferralClaim?> = callbackFlow {
    val reg = db.collection("referrals").document(userId)
      .addSnapshotListener { snap, error ->
        if (error != null) {
          if (auth.currentUser?.uid == userId) close(error)
          return@addSnapshotListener
        }
        val claim = if (snap != null && snap.exists()) {
          snap.toObject(ReferralClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.copy(id = snap.id)
        } else {
          null
        }
        trySend(claim)
      }
    awaitClose { reg.remove() }
  }

  suspend fun claimReferralCode(rawCode: String): Result<ReferralClaim> {
    val currentUser = auth.currentUser
      ?: return Result.failure(IllegalStateException("Sign in with Google first to claim a referral code."))
    val uid = currentUser.uid
    val code = ReferralEngine.normalizeCode(rawCode)
    if (!ReferralEngine.isValidCodeFormat(code)) {
      return Result.failure(IllegalArgumentException("Enter a valid invite code (for example, S2M-A1B2C3)."))
    }
    val path = "referrals/$uid"
    return try {
      val codeSnap = db.collection("referral_codes").document(code).get().await()
      if (!codeSnap.exists()) {
        return Result.failure(IllegalArgumentException("Referral code '$code' was not found."))
      }
      val referrerUserId = codeSnap.getString("ownerUserId").orEmpty().trim()
      val referrerName = codeSnap.getString("ownerDisplayName").orEmpty().trim().ifEmpty { "Scan2Money Friend" }
      if (referrerUserId.isEmpty() || referrerUserId == uid) {
        return Result.failure(IllegalArgumentException("You cannot redeem your own referral code."))
      }

      val existingClaimSnap = db.collection("referrals").document(uid).get().await()
      if (existingClaimSnap.exists()) {
        return Result.failure(IllegalStateException("You have already claimed a referral welcome bonus."))
      }

      val userRef = db.collection("users").document(uid)
      val walletRef = userRef.collection("wallet").document("summary")
      val walletSnap = walletRef.get().await()
      if (!walletSnap.exists()) {
        walletRef.set(
          hashMapOf(
            "userId" to uid,
            "unitCode" to "PTS",
            "availablePoints" to 0L,
            "pendingPoints" to 0L,
            "redeemedPoints" to 0L,
            "reversedPoints" to 0L,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      val latestWallet = (if (walletSnap.exists()) {
        walletSnap.toObject(RewardWallet::class.java)
      } else {
        null
      }) ?: RewardWallet(userId = uid)

      val referredName = currentUser.displayName?.trim()?.takeIf { it.isNotBlank() }
        ?: currentUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Shopper"
      val cleanReferredName = referredName.take(80)
      val cleanReferrerName = referrerName.take(80)

      val referralRef = db.collection("referrals").document(uid)
      val txRef = userRef.collection("transactions").document("ref_welcome_$uid")
      val bonus = ReferralEngine.REFERRED_BONUS_POINTS

      val batch = db.batch()
      batch.set(
        referralRef,
        hashMapOf(
          "referredUserId" to uid,
          "referredDisplayName" to cleanReferredName,
          "referrerUserId" to referrerUserId,
          "referrerDisplayName" to cleanReferrerName,
          "referrerCode" to code,
          "referrerBonusPoints" to ReferralEngine.REFERRER_BONUS_POINTS,
          "referredBonusPoints" to bonus,
          "status" to ReferralStatus.PENDING_REFERRER_CLAIM.name,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        walletRef,
        mapOf(
          "availablePoints" to (latestWallet.availablePoints + bonus),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        txRef,
        hashMapOf(
          "userId" to uid,
          "transactionType" to TransactionType.CAMPAIGN_BONUS.name,
          "amount" to bonus,
          "unitCode" to "PTS",
          "sourceActivity" to "Referral Welcome Bonus ($code)".take(120),
          "status" to TransactionStatus.CREDITED.name,
          "idempotencyKey" to "ref_welcome_$uid".take(128),
          "auditReference" to "REF-WELCOME-${uid.take(8).uppercase()}",
          "relatedTransactionId" to uid,
          "notes" to "Invited by $cleanReferrerName ($code)".take(300),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      Result.success(
        ReferralClaim(
          id = uid,
          referredUserId = uid,
          referredDisplayName = cleanReferredName,
          referrerUserId = referrerUserId,
          referrerDisplayName = cleanReferrerName,
          referrerCode = code,
          referrerBonusPoints = ReferralEngine.REFERRER_BONUS_POINTS,
          referredBonusPoints = bonus,
          status = ReferralStatus.PENDING_REFERRER_CLAIM.name,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
      } catch (handled: Exception) {
        Result.failure(handled)
      }
    }
  }

  suspend fun claimReferrerBonus(claim: ReferralClaim): Result<Unit> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Sign in with Google first."))
    if (claim.referrerUserId != uid) {
      return Result.failure(IllegalStateException("Only the referrer can claim this invite bonus."))
    }
    if (claim.status != ReferralStatus.PENDING_REFERRER_CLAIM.name) {
      return Result.success(Unit)
    }
    val referredUid = claim.referredUserId.ifEmpty { claim.id }
    val path = "referrals/$referredUid"
    return try {
      val userRef = db.collection("users").document(uid)
      val walletRef = userRef.collection("wallet").document("summary")
      val walletSnap = walletRef.get().await()
      if (!walletSnap.exists()) {
        walletRef.set(
          hashMapOf(
            "userId" to uid,
            "unitCode" to "PTS",
            "availablePoints" to 0L,
            "pendingPoints" to 0L,
            "redeemedPoints" to 0L,
            "reversedPoints" to 0L,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      val currentAvailable = (walletSnap.getLong("availablePoints") ?: 0L).coerceAtLeast(0L)
      val bonus = claim.referrerBonusPoints.coerceAtLeast(1L)

      val referralRef = db.collection("referrals").document(referredUid)
      val txRef = userRef.collection("transactions").document("ref_bonus_$referredUid")

      val batch = db.batch()
      batch.update(
        referralRef,
        mapOf(
          "status" to ReferralStatus.CREDITED.name,
          "creditedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        walletRef,
        mapOf(
          "availablePoints" to (currentAvailable + bonus),
          "lastReferralClaimId" to referredUid,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        txRef,
        hashMapOf(
          "userId" to uid,
          "transactionType" to TransactionType.CAMPAIGN_BONUS.name,
          "amount" to bonus,
          "unitCode" to "PTS",
          "sourceActivity" to "Referral Invite Bonus (${claim.referredDisplayName})".take(120),
          "status" to TransactionStatus.CREDITED.name,
          "idempotencyKey" to "ref_bonus_$referredUid".take(128),
          "auditReference" to "REF-BONUS-${referredUid.take(8).uppercase()}",
          "relatedTransactionId" to referredUid,
          "notes" to "Invite code ${claim.referrerCode} claimed by ${claim.referredDisplayName}".take(300),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      try {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
      } catch (handled: Exception) {
        Result.failure(handled)
      }
    }
  }

  suspend fun claimAllPendingReferrerBonuses(claims: List<ReferralClaim>): Result<Int> {
    var claimed = 0
    for (claim in claims) {
      if (claim.status == ReferralStatus.PENDING_REFERRER_CLAIM.name) {
        val result = claimReferrerBonus(claim)
        if (result.isFailure) {
          return if (claimed > 0) Result.success(claimed) else Result.failure(result.exceptionOrNull()!!)
        }
        claimed++
      }
    }
    return Result.success(claimed)
  }
}
