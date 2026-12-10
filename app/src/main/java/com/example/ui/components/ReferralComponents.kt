package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ReferralClaim
import com.example.data.model.ReferralStatus
import com.example.domain.ReferralEngine
import com.example.ui.theme.TabularDataStyle
import com.example.ui.theme.TabularFigureLargeStyle

@Composable
fun ReferralHubCard(
  myReferralCode: String,
  userDisplayName: String?,
  isSignedIn: Boolean,
  sentReferrals: List<ReferralClaim>,
  claimedReferral: ReferralClaim?,
  isClaimingReferral: Boolean,
  onClaimCode: (String) -> Unit,
  onClaimPendingBonuses: () -> Unit,
  onSignInRequested: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var codeInput by remember { mutableStateOf("") }
  val pendingCount = remember(sentReferrals) {
    sentReferrals.count { it.status == ReferralStatus.PENDING_REFERRER_CLAIM.name }
  }
  val earnedReferralPts = remember(sentReferrals, claimedReferral) {
    val fromSent = sentReferrals
      .filter { it.status == ReferralStatus.CREDITED.name }
      .sumOf { it.referrerBonusPoints }
    val fromWelcome = claimedReferral?.referredBonusPoints ?: 0L
    fromSent + fromWelcome
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("referral_hub_card"),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.GroupAdd,
            contentDescription = "Referral program",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(10.dp).size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Refer & Earn +50 PTS Each",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Share your invite code. Both you and your friend receive +50 bonus PTS.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (!isSignedIn) {
        AnimatedButton(
          onClick = onSignInRequested,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("referral_signin_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Sign in with Google to Unlock Referral Code")
        }
      } else {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "YOUR INVITE CODE",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = myReferralCode.ifBlank { "Generating..." },
                  style = TabularFigureLargeStyle.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("referral_my_code_text"),
                )
              }
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "${sentReferrals.size} Invited · $earnedReferralPts PTS",
                  style = TabularDataStyle,
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AnimatedOutlinedButton(
                onClick = {
                  if (myReferralCode.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Scan2Money Referral Code", myReferralCode))
                    onShowMessage("Referral code $myReferralCode copied.")
                  }
                },
                enabled = myReferralCode.isNotBlank(),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("referral_copy_button"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Code")
              }

              AnimatedButton(
                onClick = {
                  if (myReferralCode.isNotBlank()) {
                    val shareText = ReferralEngine.buildShareMessage(myReferralCode, userDisplayName)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, "Join Scan2Money (+50 PTS)")
                      putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                      context.startActivity(Intent.createChooser(sendIntent, "Share Scan2Money Invite"))
                    }.onFailure {
                      onShowMessage("Share sheet unavailable; copy code $myReferralCode instead.")
                    }
                  }
                },
                enabled = myReferralCode.isNotBlank(),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("referral_share_button"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Invite")
              }
            }
          }
        }

        AnimatedVisibility(visible = pendingCount > 0) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Rounded.CardGiftcard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "$pendingCount friend invite(s) ready (+${pendingCount * ReferralEngine.REFERRER_BONUS_POINTS} PTS)",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
              )
              AnimatedButton(
                onClick = onClaimPendingBonuses,
                enabled = !isClaimingReferral,
                modifier = Modifier
                  .height(40.dp)
                  .testTag("referral_claim_pending_button"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text("Claim")
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        if (claimedReferral != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Referral claimed",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Welcome bonus +${claimedReferral.referredBonusPoints} PTS claimed with code ${claimedReferral.referrerCode} (${claimedReferral.referrerDisplayName}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Have a friend's invite code?",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it.uppercase().take(16) },
                placeholder = { Text("S2M-XXXXXX") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                  capitalization = KeyboardCapitalization.Characters,
                  imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                  onDone = {
                    if (ReferralEngine.isValidCodeFormat(codeInput) && !isClaimingReferral) {
                      onClaimCode(codeInput)
                    }
                  },
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("referral_code_input"),
              )
              AnimatedButton(
                onClick = { onClaimCode(codeInput) },
                enabled = ReferralEngine.isValidCodeFormat(codeInput) && !isClaimingReferral,
                modifier = Modifier
                  .height(54.dp)
                  .testTag("referral_claim_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Text(if (isClaimingReferral) "Saving..." else "Claim +50")
              }
            }
          }
        }

        if (sentReferrals.isNotEmpty()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Invited Friends (${sentReferrals.size})",
              style = MaterialTheme.typography.labelLarge,
            )
            sentReferrals.take(5).forEach { invite ->
              val isCredited = invite.status == ReferralStatus.CREDITED.name
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = invite.referredDisplayName.ifBlank { "Friend" },
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Surface(
                  color = if (isCredited) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = if (isCredited) "+${invite.referrerBonusPoints} PTS CREDITED" else "READY TO CLAIM",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCredited) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
