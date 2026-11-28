package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian Black & Metallic Grey Palette (Inspired by Vibeo Max Metallic Logo)
val ObsidianBackground = Color(0xFF0A0A0D)
val TrueOledBlack = Color(0xFF000000)
val GlassSurfaceBase = Color(0xFF141519)
val CharcoalSurface = Color(0xFF1E2026)
val GunmetalBorder = Color(0xFF2B2E37)
val GlassBorderLight = Color(0x33FFFFFF)

// Metallic Silver & Chrome Accents
val MetallicSilver = Color(0xFFE5E7EB)
val BrushedChrome = Color(0xFF9CA3AF)
val TitaniumGrey = Color(0xFF6B7280)

// Brand & Semantic Accents
val VibeoPink = Color(0xFFE1306C)
val VibeoOrange = Color(0xFFF58529)
val VibeoPurple = Color(0xFF833AB4)
val VerifiedBlue = Color(0xFF0095F6)
val CloseFriendsGreen = Color(0xFF10B981)
val HeartRed = Color(0xFFFF3040)
val MutedGreyRing = Color(0xFF3A3D46)
val TextPrimaryWhite = Color(0xFFF9FAFB)
val TextSecondarySlate = Color(0xFF9CA3AF)

val MetallicBrandGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF4B5563))
)

val InstagramStoryGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFEDA75),
        Color(0xFFFA7E1E),
        Color(0xFFD62976),
        Color(0xFF962FBF),
        Color(0xFF4F5BD5)
    )
)

val ClassicInstaGradient = Brush.linearGradient(
    colors = listOf(VibeoOrange, VibeoPink, VibeoPurple)
)

val CloseFriendsGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF10B981), Color(0xFF059669))
)

val SeenStoryBrush = Brush.linearGradient(
    colors = listOf(MutedGreyRing, MutedGreyRing)
)
