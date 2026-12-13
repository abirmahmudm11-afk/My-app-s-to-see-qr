package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// SCAN2MONEY Multi-Tone Electric Sapphire & Ocean Cyan Palette
// Light Mode: Crisp Cool Alabaster (#F7FAFF) + Pure White Cards + Electric Sapphire (#1D4ED8) + Ocean Cyan (#0284C7)
// Dark Mode: Deep Midnight Navy (#090F1D) + Slate-Cobalt Cards + Sky Cobalt (#60A5FA) + Luminous Cyan (#38BDF8)
// ============================================================================

// Light Mode Surface & Ink Hierarchy
val LedgerCanvas = Color(0xFFF7FAFF)
val PaperSheet = Color(0xFFFFFFFF)
val RecessedTrack = Color(0xFFECF2FA)
val HairlineBorder = Color(0xFFD9E3F0)
val InkPrimary = Color(0xFF0F172A)
val InkSecondary = Color(0xFF475569)

// Dark Mode Deep Midnight Navy Surface & Ink Hierarchy
val CarbonCanvas = Color(0xFF090F1D)
val CarbonSurface = Color(0xFF10192D)
val CarbonElevated = Color(0xFF17233D)
val CarbonHairline = Color(0xFF253554)
val CarbonInkPrimary = Color(0xFFF1F5FB)
val CarbonInkSecondary = Color(0xFF94A3B8)

// Primary Brand Hue — Electric Sapphire (Light) & Sky Cobalt (Dark)
val SignalIndigo = Color(0xFF1D4ED8)
val SignalIndigoSoft = Color(0xFFDBEAFE)
val SignalIndigoDark = Color(0xFF60A5FA)
val SignalIndigoDarkContainer = Color(0xFF172B54)

// Secondary Accent — Vivid Ocean Cyan (Light) & Luminous Ice Cyan (Dark)
val LedgerJade = Color(0xFF0284C7)
val LedgerJadeSoft = Color(0xFFE0F2FE)
val LedgerJadeDark = Color(0xFF38BDF8)
val LedgerJadeDarkContainer = Color(0xFF0D2E47)
val CobaltAccent = Color(0xFF4F46E5)
val CobaltAccentDark = Color(0xFF818CF8)

// Restrained Semantic Positive Accent (Financial USD / Verified Badges)
val VerifiedEmerald = Color(0xFF059669)
val VerifiedEmeraldDark = Color(0xFF34D399)

// Tertiary & Status Hues — Warm Amber & Coral Crimson
val PrecisionAmber = Color(0xFFD97706)
val PrecisionAmberSoft = Color(0xFFFEF3C7)
val PrecisionAmberDark = Color(0xFFFBBF24)
val PrecisionAmberDarkContainer = Color(0xFF332308)

val LedgerRed = Color(0xFFDC2626)
val LedgerRedSoft = Color(0xFFFEE2E2)
val LedgerRedDark = Color(0xFFF87171)
val LedgerRedDarkContainer = Color(0xFF3B1214)

// Optical Camera Viewfinder Hardware Tokens (Always Dark Surround for Reticle Contrast)
val ViewfinderVoid = Color(0xFF080E1B)
val ViewfinderSurface = Color(0xFF121C32)
val ViewfinderMuted = Color(0xFF93A5C4)
val ReticleAmber = Color(0xFFFBBF24)
val ReticleAmberText = Color(0xFF1A1102)
val MintOnDarkText = Color(0xFF071630)

// Shared Gradient Border Brush
val MintGlowBorderBrush = Brush.linearGradient(
  colors = listOf(
    Color(0xFF60A5FA).copy(alpha = 0.48f),
    Color(0xFF253554),
  ),
)
