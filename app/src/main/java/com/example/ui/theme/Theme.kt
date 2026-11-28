package com.example.ui.theme

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun contrastingContentColor(background: Color): Color {
    return if (background.luminance() > 0.45f) Color.Black else Color.White
}

enum class UiPerformanceMode(val id: String, val title: String, val subtitle: String, val badge: String) {
    LITE("LITE", "Lite Mode", "Zero animations & effects • Ultra-smooth max FPS for low-end devices", "⚡ Fast Lite"),
    BALANCED("BALANCED", "Balanced (Clean Floating UI)", "Floating slider nav dock with light crisp animations • Zero Liquid Glass", "⚡ Balanced Floating"),
    MAX("MAX", "Max (Liquid Glass Pro)", "Full iOS 18 Liquid Glass refraction, aurora glow & fluid spring animations", "✨ Flagship Max");

    companion object {
        fun fromId(id: String): UiPerformanceMode = entries.find { it.id == id } ?: BALANCED
    }
}

enum class ThemePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val bgHex: Color,
    val surfaceHex: Color,
    val cardHex: Color,
    val previewAccent: Color,
    val isLight: Boolean = false,
    val isInstagramTheme: Boolean = false
) {
    OBSIDIAN_GREY("OBSIDIAN_GREY", "Midnight Sapphire Dark", "Default balanced midnight navy-obsidian with crisp iOS contrast", Color(0xFF060A14), Color(0xFF0E1526), Color(0xFF162038), Color(0xFF0095F6)),
    PURE_AMOLED("PURE_AMOLED", "Pure AMOLED Pitch Black", "True #000000 zero-pixel power saver with deep indigo cards", Color(0xFF000000), Color(0xFF080B12), Color(0xFF101522), Color(0xFF38BDF8)),
    ROYAL_VIOLET("ROYAL_VIOLET", "Royal Cyber Violet", "Deep cosmic amethyst backdrop with neon lavender surfaces", Color(0xFF0B0518), Color(0xFF150B2B), Color(0xFF211240), Color(0xFFA855F7)),
    CRIMSON_VELVET("CRIMSON_VELVET", "Crimson Rose Velvet", "Luxury deep ruby night palette with warm rose highlights", Color(0xFF14050B), Color(0xFF220A14), Color(0xFF331020), Color(0xFFE1306C)),
    EMERALD_LUXE("EMERALD_LUXE", "Emerald Aurora Night", "Deep forest jade surfaces with luminous mint contrast", Color(0xFF04120E), Color(0xFF092019), Color(0xFF103026), Color(0xFF10B981)),
    TITANIUM_SLATE("TITANIUM_SLATE", "Oceanic Cyan Abyss", "Deep Pacific teal palette with electric aqua refraction", Color(0xFF041017), Color(0xFF0A1D29), Color(0xFF112C3D), Color(0xFF06B6D4)),
    GRAPHITE_CARBON("GRAPHITE_CARBON", "Sunset Golden Hour", "Warm espresso bronze backdrop with champagne gold glow", Color(0xFF130B05), Color(0xFF21140A), Color(0xFF301E10), Color(0xFFF59E0B)),
    DIWALI_UTSAV("DIWALI_UTSAV", "Royal Amber Gold", "Warm royal amber night with golden highlights", Color(0xFF140608), Color(0xFF230B10), Color(0xFF331118), Color(0xFFFBBF24)),
    CLASSIC_LIGHT("CLASSIC_LIGHT", "Pearl Daylight Studio", "Crisp alabaster pearl mode with royal sapphire contrast", Color(0xFFF4F6FB), Color(0xFFFFFFFF), Color(0xFFE8ECF7), Color(0xFF0095F6), isLight = true),
    INSTA_DARK_CLASSIC("INSTA_DARK_CLASSIC", "Instagram Classic Dark", "Authentic IG OLED dark (#000000) with crisp #262626 cards & IG Blue", Color(0xFF000000), Color(0xFF121212), Color(0xFF262626), Color(0xFF0095F6), isLight = false, isInstagramTheme = true),
    INSTA_LIGHT_CLEAN("INSTA_LIGHT_CLEAN", "Instagram Crisp White", "Iconic Instagram pure white studio with soft #EFEFEF surfaces", Color(0xFFFFFFFF), Color(0xFFFAFAFA), Color(0xFFEFEFEF), Color(0xFF0095F6), isLight = true, isInstagramTheme = true),
    INSTA_STORY_MAGENTA("INSTA_STORY_MAGENTA", "Insta Story Magenta", "Deep plum velvet inspired by the iconic Instagram Story gradient", Color(0xFF120618), Color(0xFF1E0B29), Color(0xFF2D123D), Color(0xFFE1306C), isLight = false, isInstagramTheme = true),
    INSTA_SUNSET_GLOW("INSTA_SUNSET_GLOW", "Insta Sunset Horizon", "Rich twilight burgundy with warm Instagram Reels amber-orange glow", Color(0xFF16090B), Color(0xFF240F14), Color(0xFF36171E), Color(0xFFF58529), isLight = false, isInstagramTheme = true),
    INSTA_LAVENDER_HAZE("INSTA_LAVENDER_HAZE", "Insta Lavender Pastel", "Soft creator pastel lavender studio with dreamy violet surfaces", Color(0xFFF5F3FF), Color(0xFFFFFFFF), Color(0xFFEDE9FE), Color(0xFF8B5CF6), isLight = true, isInstagramTheme = true),
    INSTA_PEACH_BLUSH("INSTA_PEACH_BLUSH", "Insta Peach Coral", "Warm Instagram Story peach blush daylight palette with rose coral", Color(0xFFFFF5F2), Color(0xFFFFFFFF), Color(0xFFFFE4E6), Color(0xFFE1306C), isLight = true, isInstagramTheme = true);

    companion object {
        fun fromId(id: String): ThemePreset = entries.find { it.id == id } ?: OBSIDIAN_GREY
    }
}

enum class AccentColorPreset(
    val id: String,
    val title: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val isInstagramTheme: Boolean = false
) {
    INSTAGRAM_BLUE("INSTAGRAM_BLUE", "Instagram Blue", Color(0xFF0095F6), Color(0xFF38BDF8), isInstagramTheme = true),
    DIWALI_GOLD("DIWALI_GOLD", "Solar Amber Gold", Color(0xFFF59E0B), Color(0xFFFBBF24)),
    CRIMSON_ROSE("CRIMSON_ROSE", "Insta Rose Pink", Color(0xFFE1306C), Color(0xFFF58529), isInstagramTheme = true),
    VIOLET_PULSE("VIOLET_PULSE", "Cyber Violet", Color(0xFF8B5CF6), Color(0xFFC084FC)),
    EMERALD_MINT("EMERALD_MINT", "Emerald Neon", Color(0xFF10B981), Color(0xFF34D399)),
    ROYAL_GOLD("ROYAL_GOLD", "Champagne Gold", Color(0xFFF59E0B), Color(0xFFFBBF24)),
    SUNSET_CORAL("SUNSET_CORAL", "Sunset Coral", Color(0xFFFF5722), Color(0xFFFF8A65)),
    AQUA_CYAN("AQUA_CYAN", "Electric Aqua", Color(0xFF06B6D4), Color(0xFF67E8F9)),
    METALLIC_CHROME("METALLIC_CHROME", "Ice Platinum", Color(0xFF93C5FD), Color(0xFFE0F2FE)),
    INSTA_STORY_MAGENTA("INSTA_STORY_MAGENTA", "Insta Story Pink", Color(0xFFE1306C), Color(0xFF833AB4), isInstagramTheme = true),
    INSTA_SUNSET_ORANGE("INSTA_SUNSET_ORANGE", "Insta Sunset Spark", Color(0xFFF58529), Color(0xFFFEDA77), isInstagramTheme = true),
    INSTA_BERRY_GRADIENT("INSTA_BERRY_GRADIENT", "Insta Royal Berry", Color(0xFFC13584), Color(0xFF5851DB), isInstagramTheme = true),
    INSTA_PASTEL_SKY("INSTA_PASTEL_SKY", "Insta Pastel Sky", Color(0xFF38BDF8), Color(0xFFA855F7), isInstagramTheme = true),
    INSTA_LIVE_CORAL("INSTA_LIVE_CORAL", "Insta Live Coral", Color(0xFFFD1D1D), Color(0xFFF77737), isInstagramTheme = true);

    companion object {
        fun fromId(id: String): AccentColorPreset = entries.find { it.id == id } ?: INSTAGRAM_BLUE
    }
}

enum class ProfileBannerPreset(
    val id: String,
    val title: String,
    val startColor: Color,
    val midColor: Color,
    val endColor: Color,
    val ringColor: Color
) {
    MIDNIGHT_SAPPHIRE("MIDNIGHT_SAPPHIRE", "Midnight Sapphire", Color(0xFF0C4A6E), Color(0xFF090D16), Color(0xFF1D4ED8), Color(0xFF38BDF8)),
    CYBER_NEON_PULSE("CYBER_NEON_PULSE", "Cyber Violet Pulse", Color(0xFF3B0764), Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFFA855F7)),
    CRIMSON_VELVET("CRIMSON_VELVET", "Crimson Velvet", Color(0xFF4C0519), Color(0xFF18181B), Color(0xFF881337), Color(0xFFF43F5E)),
    ROYAL_GOLD_LUXE("ROYAL_GOLD_LUXE", "Royal Gold Luxe", Color(0xFF451A03), Color(0xFF1C1917), Color(0xFF78350F), Color(0xFFFBBF24)),
    EMERALD_AURORA("EMERALD_AURORA", "Emerald Aurora", Color(0xFF064E3B), Color(0xFF0F172A), Color(0xFF047857), Color(0xFF10B981)),
    OBSIDIAN_CHROME("OBSIDIAN_CHROME", "Deep Indigo Chrome", Color(0xFF172554), Color(0xFF0B1120), Color(0xFF1E3A8A), Color(0xFF60A5FA));

    val brush: Brush
        get() = Brush.linearGradient(colors = listOf(startColor, midColor, endColor))

    companion object {
        fun fromId(id: String): ProfileBannerPreset = entries.find { it.id == id } ?: MIDNIGHT_SAPPHIRE
    }
}

enum class VibeAuraMood(
    val id: String,
    val label: String,
    val emoji: String,
    val badgeColor: Color
) {
    CREATOR_GRIND("CREATOR_GRIND", "Creator Mode", "⚡", Color(0xFFF59E0B)),
    CHILL_VIBES("CHILL_VIBES", "Chill Vibes", "🌙", Color(0xFF38BDF8)),
    GAMING_MODE("GAMING_MODE", "Squad Gaming", "🎮", Color(0xFF10B981)),
    MUSIC_FLOW("MUSIC_FLOW", "In The Studio", "🎧", Color(0xFFA855F7)),
    PARTY_ENERGY("PARTY_ENERGY", "Lit Tonight", "🔥", Color(0xFFF43F5E)),
    DO_NOT_DISTURB("DO_NOT_DISTURB", "Deep Focus", "🛡️", Color(0xFF60A5FA));

    companion object {
        fun fromId(id: String): VibeAuraMood = entries.find { it.id == id } ?: CREATOR_GRIND
    }
}

@Immutable
data class LiquidGlassState(
    val performanceMode: UiPerformanceMode = UiPerformanceMode.BALANCED,
    val animScale: Float = 1.0f,
    val blurRadiusDp: Float = 22.0f, // 0f..24f
    val oledBlackMode: Boolean = false,
    val dataSaverMode: Boolean = false,
    val dataSavedMb: Double = 0.0,
    val ghostFocusMode: Boolean = false,
    val diwaliFestiveMode: Boolean = false,
    val otaBannerText: String = "⚡ Vibeo Max v${com.example.BuildConfig.VERSION_NAME} • Live Cloud OTA Active",
    val themePreset: ThemePreset = ThemePreset.OBSIDIAN_GREY,
    val accentPreset: AccentColorPreset = AccentColorPreset.INSTAGRAM_BLUE
) {
    val activePreset: ThemePreset
        get() = when {
            oledBlackMode -> ThemePreset.PURE_AMOLED
            diwaliFestiveMode && themePreset == ThemePreset.OBSIDIAN_GREY -> ThemePreset.DIWALI_UTSAV
            else -> themePreset
        }

    val isLiquidGlassEnabled: Boolean
        get() = performanceMode == UiPerformanceMode.MAX && blurRadiusDp > 0.5f

    val effectiveAnimScale: Float
        get() = when (performanceMode) {
            UiPerformanceMode.LITE -> 0f
            UiPerformanceMode.BALANCED -> animScale.coerceIn(0.4f, 0.85f)
            UiPerformanceMode.MAX -> animScale.coerceAtLeast(0.5f)
        }

    val isBoneSkeletonEnabled: Boolean
        get() = performanceMode == UiPerformanceMode.MAX || performanceMode == UiPerformanceMode.BALANCED

    val backgroundColor: Color
        get() = activePreset.bgHex

    val surfaceColor: Color
        get() = activePreset.surfaceHex

    val cardColor: Color
        get() = activePreset.cardHex

    val elevatedSurfaceColor: Color
        get() = activePreset.cardHex

    val borderColor: Color
        get() = if (activePreset.isLight) Color(0xFFD1D5DB)
        else if (diwaliFestiveMode) Color(0xFFFBBF24).copy(alpha = (borderAlpha + 0.08f).coerceAtMost(0.52f))
        else Color.White.copy(alpha = borderAlpha)

    val primaryTextColor: Color
        get() = if (activePreset.isLight) Color(0xFF0F172A) else Color(0xFFF9FAFB)

    val secondaryTextColor: Color
        get() = if (activePreset.isLight) Color(0xFF475569)
        else if (diwaliFestiveMode) Color(0xFFFDE68A).copy(alpha = 0.78f)
        else Color(0xFF94A3B8)

    val accentColor: Color
        get() = if (diwaliFestiveMode && accentPreset == AccentColorPreset.INSTAGRAM_BLUE) {
            AccentColorPreset.DIWALI_GOLD.primaryColor
        } else {
            accentPreset.primaryColor
        }

    val secondaryAccentColor: Color
        get() = if (diwaliFestiveMode && accentPreset == AccentColorPreset.INSTAGRAM_BLUE) {
            AccentColorPreset.DIWALI_GOLD.secondaryColor
        } else {
            accentPreset.secondaryColor
        }

    val onAccentColor: Color
        get() = contrastingContentColor(accentColor)

    val accentBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(accentColor, secondaryAccentColor)
        )

    val cardAlpha: Float
        get() = if (oledBlackMode || performanceMode != UiPerformanceMode.MAX) 0.08f
        else (0.14f + (blurRadiusDp / 24f) * 0.22f).coerceIn(0.12f, 0.38f)

    val borderAlpha: Float
        get() = if (oledBlackMode || performanceMode != UiPerformanceMode.MAX) 0.14f
        else (0.28f + (blurRadiusDp / 24f) * 0.32f).coerceIn(0.24f, 0.64f)

    fun <T> scaledTween(baseDurationMs: Int = 260): FiniteAnimationSpec<T> {
        val scale = effectiveAnimScale
        if (scale <= 0.01f) return SnapSpec()
        val fluidOutQuint = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
        if (performanceMode == UiPerformanceMode.BALANCED) {
            return tween(
                durationMillis = (baseDurationMs * 0.78f).toInt().coerceIn(90, 240),
                easing = fluidOutQuint
            )
        }
        val speed = scale.coerceIn(0.5f, 1.5f)
        return tween(
            durationMillis = (baseDurationMs / speed).toInt().coerceIn(110, 400),
            easing = fluidOutQuint
        )
    }

    fun <T> scaledSpring(): FiniteAnimationSpec<T> {
        val scale = effectiveAnimScale
        if (scale <= 0.01f) return SnapSpec()
        if (performanceMode == UiPerformanceMode.BALANCED) {
            return spring(
                dampingRatio = 0.82f,
                stiffness = 620f
            )
        }
        val speed = scale.coerceIn(0.5f, 1.5f)
        val damping = if (speed >= 1.1f) 0.74f else 0.78f
        val stiffness = (640f * speed).coerceIn(380f, 960f)
        return spring(dampingRatio = damping, stiffness = stiffness)
    }
}

val LocalLiquidGlass = staticCompositionLocalOf { LiquidGlassState() }

val LocalBottomDockClearance = compositionLocalOf { 0.dp }

fun Modifier.liquidGlassPanel(
    cornerRadius: Dp = 18.dp,
    tintColor: Color = Color.White,
    extraAlpha: Float = 0f
): Modifier = composed {
    val glass = LocalLiquidGlass.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val isMaxMode = glass.performanceMode == UiPerformanceMode.MAX
    val isLight = glass.activePreset.isLight
    val surfaceColor = glass.surfaceColor
    val cardColor = glass.cardColor
    val accentColor = glass.accentColor
    val borderColor = glass.borderColor
    val blurRadiusDp = glass.blurRadiusDp

    when {
        // LITE or BALANCED mode: Clean solid Instagram card with subtle crisp hairline border
        !isMaxMode -> {
            val strokeColor = remember(borderColor, isLight) {
                borderColor.copy(alpha = if (isLight) 0.80f else 0.55f)
            }
            this
                .clip(shape)
                .background(color = surfaceColor, shape = shape)
                .border(
                    width = 0.65.dp,
                    color = strokeColor,
                    shape = shape
                )
        }
        isLight -> {
            val fillBrush = remember(surfaceColor, cardColor) {
                Brush.verticalGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.96f),
                        cardColor.copy(alpha = 0.84f),
                        surfaceColor.copy(alpha = 0.94f)
                    )
                )
            }
            val borderBrush = remember(accentColor, borderColor) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White,
                        accentColor.copy(alpha = 0.28f),
                        borderColor
                    )
                )
            }
            this
                .clip(shape)
                .background(brush = fillBrush, shape = shape)
                .border(width = 0.8.dp, brush = borderBrush, shape = shape)
        }
        else -> {
            // Refined Instagram-grade OLED Liquid Glass in MAX mode:
            // Memoized gradients prevent per-recomposition Brush allocations during scrolling
            val frostStrength = (blurRadiusDp / 24f).coerceIn(0.35f, 1.0f)
            val topFrostAlpha = (0.12f * frostStrength + extraAlpha * 0.24f).coerceIn(0.08f, 0.28f)
            val midGlassAlpha = (0.60f + extraAlpha * 0.20f).coerceIn(0.48f, 0.82f)
            val borderBrush = remember(frostStrength, tintColor, accentColor) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.40f * frostStrength).coerceIn(0.24f, 0.52f)),
                        tintColor.copy(alpha = (0.22f * frostStrength).coerceIn(0.14f, 0.32f)),
                        accentColor.copy(alpha = (0.30f * frostStrength).coerceIn(0.18f, 0.38f)),
                        Color.White.copy(alpha = 0.08f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 700f)
                )
            }
            val fillBrush = remember(topFrostAlpha, midGlassAlpha, frostStrength, accentColor, cardColor, surfaceColor) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topFrostAlpha),
                        accentColor.copy(alpha = 0.07f * frostStrength),
                        cardColor.copy(alpha = midGlassAlpha),
                        surfaceColor.copy(alpha = (midGlassAlpha + 0.12f).coerceAtMost(0.84f))
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 800f)
                )
            }
            this
                .clip(shape)
                .background(brush = fillBrush, shape = shape)
                .border(width = 0.75.dp, brush = borderBrush, shape = shape)
        }
    }
}

/**
 * Adaptive Pill:
 * - MAX Mode: Authentic iOS 18 / visionOS Frosted Liquid Glass Capsule with Specular Top Rim Light
 * - BALANCED / LITE Mode: Clean, crisp standard Instagram pill
 */
fun Modifier.iosLiquidGlassPill(
    cornerRadius: Dp = 24.dp,
    isSelected: Boolean = false,
    glowColor: Color? = null
): Modifier = composed {
    val glass = LocalLiquidGlass.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val activeAccent = glowColor ?: glass.accentColor
    val isMaxMode = glass.performanceMode == UiPerformanceMode.MAX
    val isLight = glass.activePreset.isLight
    val surfaceColor = glass.surfaceColor
    val cardColor = glass.cardColor
    val accentColor = glass.accentColor
    val borderColor = glass.borderColor
    val blurRadiusDp = glass.blurRadiusDp

    if (!isMaxMode) {
        val bgColor = remember(isSelected, activeAccent, isLight, surfaceColor) {
            if (isSelected) {
                activeAccent.copy(alpha = if (isLight) 0.14f else 0.18f)
            } else {
                surfaceColor
            }
        }
        val strokeColor = remember(isSelected, activeAccent, borderColor, isLight) {
            if (isSelected) {
                activeAccent.copy(alpha = 0.65f)
            } else {
                borderColor.copy(alpha = if (isLight) 0.78f else 0.55f)
            }
        }
        this
            .clip(shape)
            .background(color = bgColor, shape = shape)
            .border(width = if (isSelected) 0.9.dp else 0.65.dp, color = strokeColor, shape = shape)
    } else if (isLight) {
        val frostStrength = (blurRadiusDp / 24f).coerceIn(0.4f, 1.0f)
        val borderBrush = remember(isSelected, activeAccent, frostStrength, borderColor) {
            Brush.linearGradient(
                colors = if (isSelected) {
                    listOf(
                        activeAccent.copy(alpha = 0.78f),
                        activeAccent.copy(alpha = 0.45f),
                        borderColor
                    )
                } else {
                    listOf(
                        Color.White,
                        activeAccent.copy(alpha = 0.20f * frostStrength),
                        borderColor
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(320f, 320f)
            )
        }
        val fillBrush = remember(isSelected, activeAccent, surfaceColor, cardColor) {
            Brush.linearGradient(
                colors = if (isSelected) {
                    listOf(
                        activeAccent.copy(alpha = 0.18f),
                        surfaceColor.copy(alpha = 0.94f),
                        cardColor.copy(alpha = 0.88f)
                    )
                } else {
                    listOf(
                        surfaceColor.copy(alpha = 0.95f),
                        cardColor.copy(alpha = 0.82f),
                        surfaceColor.copy(alpha = 0.94f)
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(320f, 320f)
            )
        }
        this
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = if (isSelected) 1.dp else 0.7.dp, brush = borderBrush, shape = shape)
    } else {
        val frostStrength = (blurRadiusDp / 24f).coerceIn(0.4f, 1.0f)
        val borderBrush = remember(isSelected, activeAccent, frostStrength) {
            Brush.linearGradient(
                colors = if (isSelected) {
                    listOf(
                        Color.White.copy(alpha = 0.58f),
                        activeAccent.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.16f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.32f * frostStrength),
                        activeAccent.copy(alpha = 0.18f * frostStrength),
                        Color.White.copy(alpha = 0.08f)
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(320f, 320f)
            )
        }
        val fillBrush = remember(isSelected, activeAccent, frostStrength, accentColor, cardColor) {
            Brush.linearGradient(
                colors = if (isSelected) {
                    listOf(
                        Color.White.copy(alpha = 0.20f * frostStrength),
                        activeAccent.copy(alpha = 0.22f),
                        cardColor.copy(alpha = 0.62f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.11f * frostStrength),
                        accentColor.copy(alpha = 0.06f * frostStrength),
                        cardColor.copy(alpha = 0.54f)
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(320f, 320f)
            )
        }
        this
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = if (isSelected) 1.dp else 0.7.dp, brush = borderBrush, shape = shape)
    }
}

/**
 * Adaptive tactile click modifier with instant hardware HapticFeedback and fluid spring physics:
 * - LITE Mode: Instant zero-overhead click with light haptic tick
 * - BALANCED Mode: Ultra-smooth spring scale transition + crisp tactile haptic response
 * - MAX Mode: Full iOS 18 tactile spring press bounce + haptic feedback
 */
fun Modifier.iosSpringClickable(
    pressedScale: Float = 0.94f,
    enableHaptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val glass = LocalLiquidGlass.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val triggerClickWithHaptic = remember(onClick, enableHaptic, haptic) {
        {
            if (enableHaptic) {
                try {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                } catch (_: Exception) {}
            }
            onClick()
        }
    }
    if (glass.performanceMode == UiPerformanceMode.LITE || glass.effectiveAnimScale <= 0.01f) {
        this.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = triggerClickWithHaptic
        )
    } else {
        val isPressed by interactionSource.collectIsPressedAsState()
        val isMax = glass.performanceMode == UiPerformanceMode.MAX
        val targetScale = if (isMax) {
            if (isPressed) pressedScale else 1f
        } else {
            if (isPressed) 0.96f else 1f
        }
        val targetAlpha = if (isPressed) 0.86f else 1f
        val scale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 780f
            ),
            label = "iosSpringScale"
        )
        val pressAlpha by animateFloatAsState(
            targetValue = targetAlpha,
            animationSpec = tween(durationMillis = 90),
            label = "iosSpringAlpha"
        )
        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = pressAlpha
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = triggerClickWithHaptic
            )
    }
}

/**
 * Authentic iOS 18 / visionOS Frosted Liquid Glass Ambient Backdrop — Active in MAX mode.
 * Draws soft diffused luminous radial light orbs behind translucent glass cards so they genuinely refract color,
 * cached via drawWithCache so zero Brush objects are allocated during draw frames.
 * In LITE and BALANCED modes, skips canvas drawing for a clean solid Instagram backdrop.
 */
@Composable
fun IosLiquidAuroraBackground(
    modifier: Modifier = Modifier,
    primaryOrbColor: Color = Color(0xFF38BDF8),
    secondaryOrbColor: Color = Color(0xFFA855F7)
) {
    val glass = LocalLiquidGlass.current
    if (glass.performanceMode != UiPerformanceMode.MAX) return
    val frostFactor = (glass.blurRadiusDp / 24f).coerceIn(0.4f, 1.0f)
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val orb1Center = Offset(w * 0.18f, h * 0.14f)
            val orb1Radius = (w * 0.72f).coerceAtLeast(100f)
            val orb1Brush = Brush.radialGradient(
                colors = listOf(
                    primaryOrbColor.copy(alpha = 0.24f * frostFactor),
                    Color.White.copy(alpha = 0.09f * frostFactor),
                    Color.Transparent
                ),
                center = orb1Center,
                radius = orb1Radius
            )
            val orb2Center = Offset(w * 0.85f, h * 0.46f)
            val orb2Radius = (w * 0.68f).coerceAtLeast(100f)
            val orb2Brush = Brush.radialGradient(
                colors = listOf(
                    secondaryOrbColor.copy(alpha = 0.20f * frostFactor),
                    primaryOrbColor.copy(alpha = 0.08f * frostFactor),
                    Color.Transparent
                ),
                center = orb2Center,
                radius = orb2Radius
            )
            val orb3Center = Offset(w * 0.25f, h * 0.84f)
            val orb3Radius = (w * 0.65f).coerceAtLeast(100f)
            val orb3Brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.16f * frostFactor),
                    Color.White.copy(alpha = 0.05f * frostFactor),
                    Color.Transparent
                ),
                center = orb3Center,
                radius = orb3Radius
            )
            onDrawBehind {
                drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)
            }
        }
    )
}

object ColorGraderEngine {
    val presets = listOf(
        "Original",
        "Obsidian Mono",
        "Metallic Chrome",
        "Noir Dark Moody",
        "Cinematic Editorial",
        "Golden Hour",
        "Cyberpunk Neon",
        "Vintage 90s",
        "Pure B&W"
    )

    fun buildColorFilter(
        preset: String,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f
    ): ColorFilter? {
        if (preset == "Original" && brightness == 0f && contrast == 1f && saturation == 1f) {
            return null
        }
        val matrix = ColorMatrix()
        val presetSat = when (preset) {
            "Pure B&W" -> 0f
            "Obsidian Mono" -> 0.25f
            "Metallic Chrome" -> 0.65f
            "Noir Dark Moody" -> 0.45f
            "Golden Hour" -> 1.25f
            "Cyberpunk Neon" -> 1.45f
            "Vintage 90s" -> 0.78f
            "Cinematic Editorial" -> 0.92f
            else -> 1f
        }
        matrix.setToSaturation((presetSat * saturation).coerceIn(0f, 2.5f))

        val rScale = when (preset) {
            "Golden Hour" -> 1.15f
            "Cyberpunk Neon" -> 1.12f
            "Metallic Chrome" -> 1.06f
            "Vintage 90s" -> 1.08f
            "Noir Dark Moody", "Obsidian Mono" -> 0.92f
            else -> 1f
        } * contrast

        val gScale = when (preset) {
            "Golden Hour" -> 1.04f
            "Metallic Chrome" -> 1.06f
            "Cinematic Editorial" -> 1.05f
            "Noir Dark Moody", "Obsidian Mono" -> 0.92f
            else -> 1f
        } * contrast

        val bScale = when (preset) {
            "Golden Hour" -> 0.86f
            "Cyberpunk Neon" -> 1.24f
            "Metallic Chrome" -> 1.12f
            "Cinematic Editorial" -> 1.12f
            "Vintage 90s" -> 0.85f
            else -> 1f
        } * contrast

        val shift = brightness * 60f
        val tintMatrix = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, shift,
                0f, gScale, 0f, 0f, shift,
                0f, 0f, bScale, 0f, shift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.timesAssign(tintMatrix)
        return ColorFilter.colorMatrix(matrix)
    }

    data class CineMatchResult(
        val matchedPreset: String,
        val brightness: Float,
        val contrast: Float,
        val saturation: Float,
        val toneSummary: String
    )

    /**
     * AI Cine-Grade Auto Color Match ("Match Cine Vibe"):
     * Offloads bitmap decoding and bulk pixel histogram extraction to Dispatchers.Default
     * so the UI thread never freezes during frame color analysis.
     */
    suspend fun analyzeBitmapCineVibe(
        context: android.content.Context,
        uri: android.net.Uri
    ): CineMatchResult = withContext(Dispatchers.Default) {
        try {
            val opts = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = 8
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, opts)
            }
            if (bmp == null) {
                return@withContext CineMatchResult(
                    matchedPreset = "Cinematic Editorial",
                    brightness = 0.03f,
                    contrast = 1.16f,
                    saturation = 1.12f,
                    toneSummary = "Cinematic Editorial • Balanced Teal & Warmth"
                )
            }
            val w = bmp.width.coerceAtLeast(1)
            val h = bmp.height.coerceAtLeast(1)
            val stepX = (w / 16).coerceAtLeast(1)
            val stepY = (h / 16).coerceAtLeast(1)

            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)

            var sumR = 0.0
            var sumG = 0.0
            var sumB = 0.0
            var sumLum = 0.0
            var sumSat = 0.0
            var minLum = 1.0
            var maxLum = 0.0
            var count = 0

            var y = 0
            while (y < h) {
                val rowOffset = y * w
                var x = 0
                while (x < w) {
                    val pixel = pixels[rowOffset + x]
                    val r = ((pixel shr 16) and 0xFF) / 255.0
                    val g = ((pixel shr 8) and 0xFF) / 255.0
                    val b = (pixel and 0xFF) / 255.0
                    val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    val sat = if (maxC > 0.01) (maxC - minC) / maxC else 0.0

                    sumR += r
                    sumG += g
                    sumB += b
                    sumLum += lum
                    sumSat += sat
                    if (lum < minLum) minLum = lum
                    if (lum > maxLum) maxLum = lum
                    count++
                    x += stepX
                }
                y += stepY
            }

            if (count == 0) {
                return@withContext CineMatchResult(
                    "Cinematic Editorial",
                    0.0f,
                    1.15f,
                    1.1f,
                    "Cinematic Editorial"
                )
            }

            val avgR = (sumR / count).toFloat()
            val avgG = (sumG / count).toFloat()
            val avgB = (sumB / count).toFloat()
            val avgLum = (sumLum / count).toFloat()
            val avgSat = (sumSat / count).toFloat()
            val lumSpread = (maxLum - minLum).toFloat()

            val matchedPreset = when {
                avgSat < 0.14f -> "Obsidian Mono"
                avgLum < 0.34f -> "Noir Dark Moody"
                avgB > avgR * 1.12f && avgSat > 0.36f -> "Cyberpunk Neon"
                avgR > avgB * 1.18f && avgLum > 0.42f -> "Golden Hour"
                avgR > avgB * 1.08f && avgSat < 0.34f -> "Vintage 90s"
                else -> "Cinematic Editorial"
            }

            val targetBrightness = ((avgLum - 0.5f) * 0.35f).coerceIn(-0.22f, 0.22f)
            val targetContrast = (0.95f + lumSpread * 0.42f).coerceIn(0.88f, 1.42f)
            val targetSaturation = (0.85f + avgSat * 1.15f).coerceIn(0.65f, 1.65f)
            val rgbHex = String.format(
                java.util.Locale.US,
                "#%02X%02X%02X",
                (avgR * 255).toInt().coerceIn(0, 255),
                (avgG * 255).toInt().coerceIn(0, 255),
                (avgB * 255).toInt().coerceIn(0, 255)
            )

            CineMatchResult(
                matchedPreset = matchedPreset,
                brightness = targetBrightness,
                contrast = targetContrast,
                saturation = targetSaturation,
                toneSummary = "$matchedPreset • Dominant $rgbHex"
            )
        } catch (_: Exception) {
            CineMatchResult(
                matchedPreset = "Cyberpunk Neon",
                brightness = 0.02f,
                contrast = 1.22f,
                saturation = 1.32f,
                toneSummary = "Cyberpunk Neon • High Dynamic Contrast"
            )
        }
    }
}

/**
 * Bone Skeleton Loading System:
 * Active in both MAX (Liquid Glass Pro) and BALANCED (Normal Instagram UI) modes.
 * In LITE mode, renders a static zero-overhead surface placeholder for maximum FPS on low-end devices.
 */
@Composable
fun rememberVibeoBoneBrush(): Brush {
    val glass = LocalLiquidGlass.current
    val isBoneAnimated = glass.performanceMode == UiPerformanceMode.MAX

    val baseBoneColor = if (glass.activePreset.isLight) {
        Color(0xFFE2E8F0)
    } else {
        glass.cardColor.copy(alpha = 0.85f)
    }
    val highlightBoneColor = if (glass.activePreset.isLight) {
        Color(0xFFF8FAFC)
    } else {
        glass.accentColor.copy(alpha = 0.22f).compositeOver(Color(0xFF2A344B))
    }

    if (!isBoneAnimated) {
        return remember(baseBoneColor, highlightBoneColor) {
            Brush.linearGradient(colors = listOf(baseBoneColor, highlightBoneColor, baseBoneColor))
        }
    }

    val transition = rememberInfiniteTransition(label = "vibeo_bone_shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "bone_shimmer_offset"
    )

    return Brush.linearGradient(
        colors = listOf(
            baseBoneColor,
            highlightBoneColor,
            Color.White.copy(alpha = if (glass.activePreset.isLight) 0.85f else 0.18f),
            highlightBoneColor,
            baseBoneColor
        ),
        start = Offset(translateAnim, translateAnim * 0.4f),
        end = Offset(translateAnim + 360f, (translateAnim + 360f) * 0.4f)
    )
}

private fun Color.compositeOver(background: Color): Color {
    val fgA = this.alpha
    val invA = 1f - fgA
    return Color(
        red = (this.red * fgA + background.red * invA).coerceIn(0f, 1f),
        green = (this.green * fgA + background.green * invA).coerceIn(0f, 1f),
        blue = (this.blue * fgA + background.blue * invA).coerceIn(0f, 1f),
        alpha = 1f
    )
}

@Composable
fun VibeoBoneBox(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(10.dp)
) {
    val glass = LocalLiquidGlass.current
    val isBoneAnimated = glass.performanceMode == UiPerformanceMode.MAX

    val baseBoneColor = if (glass.activePreset.isLight) {
        Color(0xFFE2E8F0)
    } else {
        glass.cardColor.copy(alpha = 0.85f)
    }
    val highlightBoneColor = if (glass.activePreset.isLight) {
        Color(0xFFF8FAFC)
    } else {
        glass.accentColor.copy(alpha = 0.22f).compositeOver(Color(0xFF2A344B))
    }
    val shimmerColors = remember(baseBoneColor, highlightBoneColor, glass.activePreset.isLight) {
        listOf(
            baseBoneColor,
            highlightBoneColor,
            Color.White.copy(alpha = if (glass.activePreset.isLight) 0.85f else 0.18f),
            highlightBoneColor,
            baseBoneColor
        )
    }
    val staticBrush = remember(baseBoneColor, highlightBoneColor) {
        Brush.linearGradient(colors = listOf(baseBoneColor, highlightBoneColor, baseBoneColor))
    }
    val borderColor = if (glass.activePreset.isLight) Color(0xFFCBD5E1) else Color.White.copy(alpha = 0.08f)

    if (!isBoneAnimated) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(brush = staticBrush, shape = shape)
                .border(width = 0.6.dp, color = borderColor, shape = shape)
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "vibeo_bone_box_shimmer")
    val translateState = transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "bone_box_shimmer_offset"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val offset = translateState.value
                drawRect(
                    brush = Brush.linearGradient(
                        colors = shimmerColors,
                        start = Offset(offset, offset * 0.4f),
                        end = Offset(offset + 360f, (offset + 360f) * 0.4f)
                    )
                )
            }
            .border(
                width = 0.6.dp,
                color = borderColor,
                shape = shape
            )
    )
}

/**
 * High-performance AsyncImage wrapper optimized for 60/90fps LazyColumn & LazyVerticalGrid scrolling
 * on budget devices (e.g., Infinix Hot 12 Play) without SubcomposeAsyncImage slot-reuse overhead.
 */
@Composable
fun VibeoShimmerAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Crop,
    colorFilter: ColorFilter? = null,
    cornerRadius: Dp = 0.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(cornerRadius)
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    val resolvedModel = remember(model) {
        when (model) {
            is String -> com.example.ui.components.InstagramImageProcessor.getThumbnailModelForMedia(model)
            else -> model
        }
    }
    val imageRequest = remember(resolvedModel, context) {
        coil.request.ImageRequest.Builder(context)
            .data(resolvedModel)
            .crossfade(false)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .allowHardware(true)
            .allowRgb565(true)
            .build()
    }

    coil.compose.AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        contentScale = contentScale,
        colorFilter = colorFilter,
        modifier = modifier
            .clip(shape)
            .background(glass.surfaceColor, shape)
    )
}

/**
 * Full Instagram-Style Post Card Bone Skeleton Structure (Avatar + Username Lines + 1:1 Media Frame + Action Icons + Caption Bones).
 * Shown during slow network sync or feed refresh in Max and Balanced modes.
 */
@Composable
fun PostCardBoneSkeleton(
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val showBoneStructure = glass.performanceMode == UiPerformanceMode.MAX ||
        glass.performanceMode == UiPerformanceMode.BALANCED
    if (!showBoneStructure) return

    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxWidth()
            .background(glass.backgroundColor)
            .padding(bottom = 14.dp)
            .testTag("post_card_bone_skeleton")
    ) {
        // Header Bone Row
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                VibeoBoneBox(
                    modifier = Modifier.size(38.dp),
                    shape = androidx.compose.foundation.shape.CircleShape
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(10.dp))
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    VibeoBoneBox(
                        modifier = Modifier
                            .width(124.dp)
                            .height(12.dp),
                        shape = RoundedCornerShape(6.dp)
                    )
                    VibeoBoneBox(
                        modifier = Modifier
                            .width(84.dp)
                            .height(9.dp),
                        shape = RoundedCornerShape(5.dp)
                    )
                }
            }
            VibeoBoneBox(
                modifier = Modifier
                    .width(58.dp)
                    .height(26.dp),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // 1:1 Media Frame Bone
        VibeoBoneBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = RoundedCornerShape(0.dp)
        )

        // Action Bar Bones
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                VibeoBoneBox(modifier = Modifier.size(24.dp), shape = androidx.compose.foundation.shape.CircleShape)
                VibeoBoneBox(modifier = Modifier.size(24.dp), shape = androidx.compose.foundation.shape.CircleShape)
                VibeoBoneBox(modifier = Modifier.size(24.dp), shape = androidx.compose.foundation.shape.CircleShape)
                VibeoBoneBox(modifier = Modifier.width(76.dp).height(22.dp), shape = RoundedCornerShape(10.dp))
            }
            VibeoBoneBox(modifier = Modifier.size(24.dp), shape = RoundedCornerShape(6.dp))
        }

        // Caption & Likes Bone Lines
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
        ) {
            VibeoBoneBox(modifier = Modifier.width(96.dp).height(11.dp), shape = RoundedCornerShape(5.dp))
            VibeoBoneBox(modifier = Modifier.fillMaxWidth(0.82f).height(11.dp), shape = RoundedCornerShape(5.dp))
            VibeoBoneBox(modifier = Modifier.fillMaxWidth(0.54f).height(10.dp), shape = RoundedCornerShape(5.dp))
        }
    }
}

@Composable
fun VibeoMaxTheme(
    liquidGlassState: LiquidGlassState = LiquidGlassState(),
    content: @Composable () -> Unit
) {
    val active = liquidGlassState.activePreset
    val onAccent = liquidGlassState.onAccentColor
    val onSecondaryAccent = contrastingContentColor(liquidGlassState.secondaryAccentColor)
    val scheme = if (active.isLight) {
        lightColorScheme(
            primary = liquidGlassState.accentColor,
            secondary = liquidGlassState.secondaryAccentColor,
            background = active.bgHex,
            surface = active.surfaceHex,
            onPrimary = onAccent,
            onSecondary = onSecondaryAccent,
            onBackground = liquidGlassState.primaryTextColor,
            onSurface = liquidGlassState.primaryTextColor
        )
    } else {
        darkColorScheme(
            primary = liquidGlassState.accentColor,
            secondary = liquidGlassState.secondaryAccentColor,
            tertiary = BrushedChrome,
            background = active.bgHex,
            surface = active.surfaceHex,
            onPrimary = onAccent,
            onSecondary = onSecondaryAccent,
            onTertiary = Color.White,
            onBackground = liquidGlassState.primaryTextColor,
            onSurface = liquidGlassState.primaryTextColor
        )
    }

    CompositionLocalProvider(
        LocalLiquidGlass provides liquidGlassState
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    VibeoMaxTheme(content = content)
}
