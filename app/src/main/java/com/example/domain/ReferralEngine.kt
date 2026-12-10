package com.example.domain

import java.security.MessageDigest

object ReferralEngine {
  const val REFERRER_BONUS_POINTS = 50L
  const val REFERRED_BONUS_POINTS = 50L

  private val CODE_REGEX = Regex("^S2M-[A-Z0-9]{6,10}$")

  fun generateReferralCode(userId: String): String {
    val cleanUid = userId.trim()
    if (cleanUid.isEmpty()) return ""
    val digest = MessageDigest.getInstance("SHA-256")
      .digest("scan2money_ref_v1:$cleanUid".toByteArray(Charsets.UTF_8))
    val hexPrefix = digest.take(3).joinToString("") { "%02X".format(it) }
    return "S2M-$hexPrefix"
  }

  fun normalizeCode(raw: String): String =
    raw.trim().uppercase().replace("\\s+".toRegex(), "")

  fun isValidCodeFormat(raw: String): Boolean =
    CODE_REGEX.matches(normalizeCode(raw))

  fun buildShareMessage(code: String, displayName: String?): String {
    val sender = displayName?.trim()?.takeIf { it.isNotBlank() } ?: "a friend"
    return "Join $sender on Scan2Money! Sign in with Google and enter referral code $code in Rewards to claim +50 bonus PTS. Scan barcodes, compare store prices, and earn rewards."
  }
}
