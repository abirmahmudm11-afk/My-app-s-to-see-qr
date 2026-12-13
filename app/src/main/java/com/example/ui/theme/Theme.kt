@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@Immutable
data class Scan2MoneyExtendedColors(
  val isDark: Boolean,
  val heroBrush: Brush,
  val heroBorderBrush: Brush,
  val heroPrimaryText: Color,
  val heroSecondaryText: Color,
  val heroBadgeBg: Color,
  val heroBadgeText: Color,
  val heroChipBg: Color,
  val heroChipBorder: Color,
  val heroCtaBg: Color,
  val heroCtaFg: Color,
  val heroSecondaryBtnBg: Color,
  val heroSecondaryBtnBorder: Color,
  val heroSecondaryBtnFg: Color,
  val heroPositiveAccent: Color,
  val heroWarningAccent: Color,
  val heroProgressTrack: Color,
  val heroRadialTint: Color,
  val bentoDiscoverAccent: Color,
  val bentoEarningsAccent: Color,
  val bentoWalletAccent: Color,
  val bentoHistoryAccent: Color,
  val cardBorder: Color,
  val dividerSubtle: Color,
  val heroImageOverlayBottom: Color,
)

private val LightExtendedColors = Scan2MoneyExtendedColors(
  isDark = false,
  heroBrush = Brush.linearGradient(
    colors = listOf(
      Color(0xFFFFFFFF),
      Color(0xFFF1F6FF),
      Color(0xFFE6F0FE),
    ),
  ),
  heroBorderBrush = Brush.linearGradient(
    colors = listOf(
      Color(0xFF1D4ED8).copy(alpha = 0.28f),
      Color(0xFF0284C7).copy(alpha = 0.22f),
      Color(0xFFD5E1F2),
    ),
  ),
  heroPrimaryText = Color(0xFF0F172A),
  heroSecondaryText = Color(0xFF475569),
  heroBadgeBg = Color(0xFFDBEAFE),
  heroBadgeText = Color(0xFF1E40AF),
  heroChipBg = Color(0xFFF0F5FC),
  heroChipBorder = Color(0xFFD3E0F1),
  heroCtaBg = Color(0xFF1D4ED8),
  heroCtaFg = Color(0xFFFFFFFF),
  heroSecondaryBtnBg = Color(0xFFFFFFFF),
  heroSecondaryBtnBorder = Color(0xFFCBD8EB),
  heroSecondaryBtnFg = Color(0xFF0F172A),
  heroPositiveAccent = VerifiedEmerald,
  heroWarningAccent = PrecisionAmber,
  heroProgressTrack = Color(0xFFDCE7F7),
  heroRadialTint = Color(0xFF0284C7).copy(alpha = 0.08f),
  bentoDiscoverAccent = SignalIndigo,
  bentoEarningsAccent = VerifiedEmerald,
  bentoWalletAccent = LedgerJade,
  bentoHistoryAccent = PrecisionAmber,
  cardBorder = HairlineBorder,
  dividerSubtle = HairlineBorder.copy(alpha = 0.7f),
  heroImageOverlayBottom = Color(0xFF0F172A).copy(alpha = 0.16f),
)

private val DarkExtendedColors = Scan2MoneyExtendedColors(
  isDark = true,
  heroBrush = Brush.linearGradient(
    colors = listOf(
      Color(0xFF17284B),
      Color(0xFF111D37),
      Color(0xFF0D1528),
    ),
  ),
  heroBorderBrush = Brush.linearGradient(
    colors = listOf(
      Color(0xFF60A5FA).copy(alpha = 0.45f),
      Color(0xFF38BDF8).copy(alpha = 0.30f),
      Color(0xFF253554),
    ),
  ),
  heroPrimaryText = Color(0xFFF1F5FB),
  heroSecondaryText = Color(0xFF94A3B8),
  heroBadgeBg = Color(0xFF60A5FA).copy(alpha = 0.18f),
  heroBadgeText = Color(0xFF93C5FD),
  heroChipBg = Color(0xFFFFFFFF).copy(alpha = 0.07f),
  heroChipBorder = Color(0xFFFFFFFF).copy(alpha = 0.13f),
  heroCtaBg = Color(0xFF60A5FA),
  heroCtaFg = Color(0xFF071630),
  heroSecondaryBtnBg = Color(0xFFFFFFFF).copy(alpha = 0.07f),
  heroSecondaryBtnBorder = Color(0xFFFFFFFF).copy(alpha = 0.20f),
  heroSecondaryBtnFg = Color(0xFFF1F5FB),
  heroPositiveAccent = VerifiedEmeraldDark,
  heroWarningAccent = PrecisionAmberDark,
  heroProgressTrack = Color(0xFF1F2F4F),
  heroRadialTint = Color(0xFF38BDF8).copy(alpha = 0.16f),
  bentoDiscoverAccent = SignalIndigoDark,
  bentoEarningsAccent = VerifiedEmeraldDark,
  bentoWalletAccent = LedgerJadeDark,
  bentoHistoryAccent = PrecisionAmberDark,
  cardBorder = CarbonHairline,
  dividerSubtle = CarbonHairline.copy(alpha = 0.7f),
  heroImageOverlayBottom = Color(0xFF090F1D).copy(alpha = 0.62f),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
  primary = SignalIndigo,
  onPrimary = Color.White,
  primaryContainer = SignalIndigoSoft,
  onPrimaryContainer = Color(0xFF0F2557),
  secondary = LedgerJade,
  onSecondary = Color.White,
  secondaryContainer = LedgerJadeSoft,
  onSecondaryContainer = Color(0xFF082F49),
  tertiary = PrecisionAmber,
  onTertiary = Color.White,
  tertiaryContainer = PrecisionAmberSoft,
  onTertiaryContainer = Color(0xFF451A03),
  background = LedgerCanvas,
  onBackground = InkPrimary,
  surface = PaperSheet,
  onSurface = InkPrimary,
  surfaceVariant = RecessedTrack,
  onSurfaceVariant = InkSecondary,
  outline = HairlineBorder,
  error = LedgerRed,
  onError = Color.White,
  errorContainer = LedgerRedSoft,
  onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColorScheme = darkColorScheme(
  primary = SignalIndigoDark,
  onPrimary = MintOnDarkText,
  primaryContainer = SignalIndigoDarkContainer,
  onPrimaryContainer = Color(0xFFDBEAFE),
  secondary = LedgerJadeDark,
  onSecondary = MintOnDarkText,
  secondaryContainer = LedgerJadeDarkContainer,
  onSecondaryContainer = Color(0xFFE0F2FE),
  tertiary = PrecisionAmberDark,
  onTertiary = ReticleAmberText,
  tertiaryContainer = PrecisionAmberDarkContainer,
  onTertiaryContainer = Color(0xFFFDE68A),
  background = CarbonCanvas,
  onBackground = CarbonInkPrimary,
  surface = CarbonSurface,
  onSurface = CarbonInkPrimary,
  surfaceVariant = CarbonElevated,
  onSurfaceVariant = CarbonInkSecondary,
  outline = CarbonHairline,
  error = LedgerRedDark,
  onError = Color(0xFF2D0A0A),
  errorContainer = LedgerRedDarkContainer,
  onErrorContainer = Color(0xFFFECACA),
)

val Scan2MoneyShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun Scan2MoneyTheme(
  darkTheme: Boolean = false,
  reducedMotion: Boolean = false,
  content: @Composable () -> Unit,
) {
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
  CompositionLocalProvider(
    LocalReducedMotion provides reducedMotion,
    LocalExtendedColors provides extendedColors,
  ) {
    MaterialTheme(
      colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
      typography = Scan2MoneyTypography,
      shapes = Scan2MoneyShapes,
      content = content,
    )
  }
}
