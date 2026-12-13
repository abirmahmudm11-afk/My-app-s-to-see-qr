package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.viewmodel.RobotMood
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun RobotCompanionAvatar(
  mood: RobotMood = RobotMood.IDLE,
  size: Dp = 112.dp,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  testTagName: String = "robot_companion_avatar",
) {
  val isTestEnv = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
  val reducedMotion = LocalReducedMotion.current || isTestEnv

  val transition = rememberInfiniteTransition(label = "robotCompanionMotion")
  val floatPhase by if (reducedMotion) {
    remember { mutableFloatStateOf(0f) }
  } else {
    transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "robotFloat",
    )
  }

  val pulsePhase by if (reducedMotion) {
    remember { mutableFloatStateOf(0.5f) }
  } else {
    transition.animateFloat(
      initialValue = 0.25f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(
          durationMillis = if (mood == RobotMood.SPEAKING || mood == RobotMood.THINKING) 420 else 1100,
          easing = FastOutSlowInEasing,
        ),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "robotPulse",
    )
  }

  val speakPhase by if (reducedMotion) {
    remember { mutableFloatStateOf(0.4f) }
  } else {
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 360, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "robotSpeak",
    )
  }

  var blinkTarget by remember { mutableFloatStateOf(1f) }
  LaunchedEffect(reducedMotion, mood) {
    if (reducedMotion) {
      blinkTarget = 1f
      return@LaunchedEffect
    }
    while (true) {
      delay(3100L)
      blinkTarget = 0.1f
      delay(130L)
      blinkTarget = 1f
    }
  }
  val eyeOpenness by animateFloatAsState(
    targetValue = blinkTarget,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 95),
    label = "robotEyeBlink",
  )

  val interactionModifier = if (onClick != null) {
    Modifier
      .minimumInteractiveComponentSize()
      .clip(CircleShape)
      .bounceClickable(onClick = onClick)
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .size(size)
      .then(interactionModifier)
      .semantics {
        contentDescription = when (mood) {
          RobotMood.SPEAKING -> "ScanBot blue robot with headphones speaking"
          RobotMood.LISTENING -> "ScanBot blue robot listening"
          RobotMood.THINKING -> "ScanBot blue robot thinking"
          RobotMood.HAPPY -> "ScanBot blue robot happy"
          RobotMood.ERROR -> "ScanBot blue robot alert"
          RobotMood.IDLE -> "ScanBot blue robot companion"
        }
      }
      .testTag(testTagName),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size)) {
      val w = this.size.width
      val h = this.size.height

      val bobY = if (reducedMotion) 0f else sin(floatPhase.toDouble()).toFloat() * h * 0.025f
      val stepShift = if (reducedMotion) 0f else sin(floatPhase.toDouble() * 2.0).toFloat() * h * 0.022f

      val headBlueLight = Color(0xFF60A5FA)
      val headBlueMid = Color(0xFF2563EB)
      val bodyBlueDeep = Color(0xFF1E3A8A)
      val headphoneDark = Color(0xFF0F172A)
      val visorBg = Color(0xFF071426)
      val eyeCyan = when (mood) {
        RobotMood.ERROR -> Color(0xFFFBBF24)
        else -> Color(0xFF38BDF8)
      }
      val eyeCore = when (mood) {
        RobotMood.ERROR -> Color(0xFFFEF3C7)
        else -> Color(0xFFE0F2FE)
      }

      // Soft ambient blue aura behind the robot
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            eyeCyan.copy(alpha = 0.18f + 0.12f * pulsePhase),
            Color.Transparent,
          ),
          center = Offset(w * 0.5f, h * 0.52f),
          radius = w * 0.48f,
        ),
        radius = w * 0.48f,
        center = Offset(w * 0.5f, h * 0.52f),
      )

      // Shadow ellipse beneath two feet
      drawOval(
        color = Color(0xFF0F172A).copy(alpha = 0.18f),
        topLeft = Offset(w * 0.28f, h * 0.905f),
        size = Size(w * 0.44f, h * 0.06f),
      )

      // ---- Two Cute Bipedal Legs & Rounded Boots ----
      val legWidth = w * 0.105f
      val legTopY = h * 0.72f + bobY * 0.5f
      val leftLegH = h * 0.15f + (if (mood == RobotMood.SPEAKING || mood == RobotMood.HAPPY) stepShift else 0f)
      val rightLegH = h * 0.15f - (if (mood == RobotMood.SPEAKING || mood == RobotMood.HAPPY) stepShift else 0f)

      // Left leg + boot
      val leftX = w * 0.365f
      drawRoundRect(
        color = headBlueMid,
        topLeft = Offset(leftX, legTopY),
        size = Size(legWidth, leftLegH.coerceAtLeast(h * 0.08f)),
        cornerRadius = CornerRadius(legWidth * 0.4f, legWidth * 0.4f),
      )
      drawRoundRect(
        color = bodyBlueDeep,
        topLeft = Offset(leftX - w * 0.03f, legTopY + leftLegH - h * 0.015f),
        size = Size(legWidth + w * 0.05f, h * 0.075f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
      )
      drawLine(
        color = eyeCyan.copy(alpha = 0.85f),
        start = Offset(leftX - w * 0.015f, legTopY + leftLegH + h * 0.045f),
        end = Offset(leftX + legWidth + w * 0.01f, legTopY + leftLegH + h * 0.045f),
        strokeWidth = (h * 0.014f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )

      // Right leg + boot
      val rightX = w * 0.53f
      drawRoundRect(
        color = headBlueMid,
        topLeft = Offset(rightX, legTopY),
        size = Size(legWidth, rightLegH.coerceAtLeast(h * 0.08f)),
        cornerRadius = CornerRadius(legWidth * 0.4f, legWidth * 0.4f),
      )
      drawRoundRect(
        color = bodyBlueDeep,
        topLeft = Offset(rightX - w * 0.02f, legTopY + rightLegH - h * 0.015f),
        size = Size(legWidth + w * 0.05f, h * 0.075f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
      )
      drawLine(
        color = eyeCyan.copy(alpha = 0.85f),
        start = Offset(rightX - w * 0.005f, legTopY + rightLegH + h * 0.045f),
        end = Offset(rightX + legWidth + w * 0.02f, legTopY + rightLegH + h * 0.045f),
        strokeWidth = (h * 0.014f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )

      // ---- Stubby Articulated Robot Arms ----
      val armSwing = if (reducedMotion) 0f else sin(floatPhase.toDouble()).toFloat() * h * 0.022f
      drawRoundRect(
        color = headBlueLight,
        topLeft = Offset(w * 0.21f, h * 0.57f + bobY + armSwing),
        size = Size(w * 0.085f, h * 0.145f),
        cornerRadius = CornerRadius(w * 0.045f, w * 0.045f),
      )
      drawRoundRect(
        color = headBlueLight,
        topLeft = Offset(w * 0.705f, h * 0.57f + bobY - armSwing),
        size = Size(w * 0.085f, h * 0.145f),
        cornerRadius = CornerRadius(w * 0.045f, w * 0.045f),
      )

      // ---- Compact Rounded Torso ----
      val torsoTop = h * 0.53f + bobY
      val torsoW = w * 0.38f
      val torsoH = h * 0.23f
      val torsoLeft = (w - torsoW) / 2f
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(headBlueLight, headBlueMid, bodyBlueDeep),
          startY = torsoTop,
          endY = torsoTop + torsoH,
        ),
        topLeft = Offset(torsoLeft, torsoTop),
        size = Size(torsoW, torsoH),
        cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
      )
      // Chest Core Power Node
      val chestCenter = Offset(w * 0.5f, torsoTop + torsoH * 0.54f)
      drawCircle(
        color = visorBg,
        radius = w * 0.068f,
        center = chestCenter,
      )
      drawCircle(
        color = eyeCyan.copy(alpha = 0.7f + 0.3f * pulsePhase),
        radius = w * 0.042f,
        center = chestCenter,
      )

      // ---- Headphone Arch Over Head ----
      val headLeft = w * 0.20f
      val headTop = h * 0.15f + bobY
      val headW = w * 0.60f
      val headH = h * 0.40f
      drawArc(
        color = headphoneDark,
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(w * 0.13f, headTop - h * 0.08f),
        size = Size(w * 0.74f, headH * 1.1f),
        style = Stroke(width = (w * 0.055f).coerceAtLeast(3f), cap = StrokeCap.Round),
      )
      // Blue highlight accent on headphone band
      drawArc(
        color = eyeCyan.copy(alpha = 0.75f),
        startAngle = 215f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(w * 0.145f, headTop - h * 0.072f),
        size = Size(w * 0.71f, headH * 1.05f),
        style = Stroke(width = (w * 0.018f).coerceAtLeast(1.5f), cap = StrokeCap.Round),
      )

      // Small Glowing Antenna
      drawLine(
        color = bodyBlueDeep,
        start = Offset(w * 0.5f, headTop - h * 0.01f),
        end = Offset(w * 0.5f, headTop - h * 0.09f),
        strokeWidth = (w * 0.025f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
      )
      drawCircle(
        color = eyeCyan.copy(alpha = 0.7f + 0.3f * pulsePhase),
        radius = w * 0.032f,
        center = Offset(w * 0.5f, headTop - h * 0.10f),
      )

      // ---- Metallic Blue Rounded Head ----
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color(0xFF93C5FD), headBlueLight, headBlueMid),
          startY = headTop,
          endY = headTop + headH,
        ),
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(w * 0.15f, w * 0.15f),
      )
      drawRoundRect(
        color = Color.White.copy(alpha = 0.25f),
        topLeft = Offset(headLeft + w * 0.06f, headTop + h * 0.025f),
        size = Size(headW - w * 0.12f, h * 0.035f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
      )

      // ---- Dark Glass Visor Screen ----
      val visorPadX = w * 0.065f
      val visorPadY = h * 0.07f
      val visorLeft = headLeft + visorPadX
      val visorTop = headTop + visorPadY
      val visorW = headW - visorPadX * 2f
      val visorH = headH - visorPadY * 1.75f
      drawRoundRect(
        color = visorBg,
        topLeft = Offset(visorLeft, visorTop),
        size = Size(visorW, visorH),
        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
      )

      // ---- Two Glowing Blue Eyes Inside Visor ----
      val eyeCenterY = visorTop + visorH * 0.44f
      val leftEyeX = visorLeft + visorW * 0.30f
      val rightEyeX = visorLeft + visorW * 0.70f
      val eyeRadiusX = visorW * 0.12f
      val eyeRadiusY = visorH * 0.24f * eyeOpenness

      if (mood == RobotMood.HAPPY) {
        val happyStroke = (w * 0.032f).coerceAtLeast(2f)
        drawArc(
          color = eyeCyan,
          startAngle = 195f,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(leftEyeX - eyeRadiusX, eyeCenterY - eyeRadiusX * 0.7f),
          size = Size(eyeRadiusX * 2f, eyeRadiusX * 1.6f),
          style = Stroke(width = happyStroke, cap = StrokeCap.Round),
        )
        drawArc(
          color = eyeCyan,
          startAngle = 195f,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(rightEyeX - eyeRadiusX, eyeCenterY - eyeRadiusX * 0.7f),
          size = Size(eyeRadiusX * 2f, eyeRadiusX * 1.6f),
          style = Stroke(width = happyStroke, cap = StrokeCap.Round),
        )
      } else {
        val thinkingShift = if (mood == RobotMood.THINKING && !reducedMotion) {
          (speakPhase - 0.5f) * visorW * 0.06f
        } else {
          0f
        }
        val eyeGlowRadius = eyeRadiusX * (1.7f + 0.3f * pulsePhase)
        listOf(leftEyeX + thinkingShift, rightEyeX + thinkingShift).forEach { cx ->
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(eyeCyan.copy(alpha = 0.55f), Color.Transparent),
              center = Offset(cx, eyeCenterY),
              radius = eyeGlowRadius,
            ),
            radius = eyeGlowRadius,
            center = Offset(cx, eyeCenterY),
          )
          drawOval(
            color = eyeCyan,
            topLeft = Offset(cx - eyeRadiusX, eyeCenterY - eyeRadiusY),
            size = Size(eyeRadiusX * 2f, (eyeRadiusY * 2f).coerceAtLeast(2f)),
          )
          drawOval(
            color = eyeCore,
            topLeft = Offset(cx - eyeRadiusX * 0.52f, eyeCenterY - eyeRadiusY * 0.56f),
            size = Size(eyeRadiusX * 1.04f, (eyeRadiusY * 1.12f).coerceAtLeast(1.5f)),
          )
        }
      }

      // ---- Animated Mouth / Speaking Waveform Inside Visor ----
      val mouthY = visorTop + visorH * 0.80f
      when (mood) {
        RobotMood.SPEAKING -> {
          val barCount = 5
          val totalBarSpan = visorW * 0.38f
          val barSpacing = totalBarSpan / barCount
          for (i in 0 until barCount) {
            val wave = if (reducedMotion) 0.55f else {
              (0.3f + 0.7f * kotlin.math.abs(sin((speakPhase * PI + i * 0.85).toDouble()).toFloat()))
            }
            val barH = visorH * 0.16f * wave
            val bx = w * 0.5f - totalBarSpan / 2f + barSpacing * (i + 0.5f)
            drawLine(
              color = eyeCyan,
              start = Offset(bx, mouthY - barH / 2f),
              end = Offset(bx, mouthY + barH / 2f),
              strokeWidth = (w * 0.024f).coerceAtLeast(1.8f),
              cap = StrokeCap.Round,
            )
          }
        }
        RobotMood.THINKING -> {
          for (i in -1..1) {
            val active = if (reducedMotion) true else (((speakPhase * 3f).toInt() % 3) == (i + 1))
            drawCircle(
              color = eyeCyan.copy(alpha = if (active) 1f else 0.35f),
              radius = w * 0.018f,
              center = Offset(w * 0.5f + i * w * 0.055f, mouthY),
            )
          }
        }
        else -> {
          val smilePath = Path().apply {
            val halfSmile = visorW * 0.13f
            moveTo(w * 0.5f - halfSmile, mouthY - visorH * 0.02f)
            quadraticTo(w * 0.5f, mouthY + visorH * 0.08f, w * 0.5f + halfSmile, mouthY - visorH * 0.02f)
          }
          drawPath(
            path = smilePath,
            color = eyeCyan.copy(alpha = 0.9f),
            style = Stroke(width = (w * 0.022f).coerceAtLeast(1.6f), cap = StrokeCap.Round),
          )
        }
      }

      // ---- Headphone Ear-Cups (Left & Right Over Ears) ----
      val cupW = w * 0.095f
      val cupH = h * 0.21f
      val cupY = headTop + (headH - cupH) / 2f
      val cupGlowAlpha = if (mood == RobotMood.SPEAKING || mood == RobotMood.LISTENING) {
        0.75f + 0.25f * pulsePhase
      } else {
        0.55f
      }
      // Left ear-cup
      drawRoundRect(
        color = headphoneDark,
        topLeft = Offset(headLeft - cupW * 0.65f, cupY),
        size = Size(cupW, cupH),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
      )
      drawRoundRect(
        color = eyeCyan.copy(alpha = cupGlowAlpha),
        topLeft = Offset(headLeft - cupW * 0.42f, cupY + cupH * 0.22f),
        size = Size(cupW * 0.32f, cupH * 0.56f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
      )
      // Right ear-cup
      drawRoundRect(
        color = headphoneDark,
        topLeft = Offset(headLeft + headW - cupW * 0.35f, cupY),
        size = Size(cupW, cupH),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
      )
      drawRoundRect(
        color = eyeCyan.copy(alpha = cupGlowAlpha),
        topLeft = Offset(headLeft + headW + cupW * 0.10f, cupY + cupH * 0.22f),
        size = Size(cupW * 0.32f, cupH * 0.56f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
      )
    }
  }
}
