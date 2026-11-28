package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.LiquidGlassState
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.UiPerformanceMode

/**
 * Manages persisted UI, theme, and performance preferences cleanly separated from ViewModels.
 */
class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("vibeo_max_prefs", Context.MODE_PRIVATE)

    fun loadLiquidGlassState(): LiquidGlassState {
        val savedPresetId = prefs.getString("themePreset", ThemePreset.OBSIDIAN_GREY.id) ?: ThemePreset.OBSIDIAN_GREY.id
        val savedAccentId = prefs.getString("accentPreset", AccentColorPreset.INSTAGRAM_BLUE.id) ?: AccentColorPreset.INSTAGRAM_BLUE.id
        val savedPerfId = prefs.getString("performanceMode", UiPerformanceMode.MAX.id) ?: UiPerformanceMode.MAX.id
        val savedOled = prefs.getBoolean("oledBlackMode", false)
        val savedDiwali = prefs.getBoolean("diwaliFestiveMode", false)
        val savedOtaBanner = prefs.getString(
            "otaBannerText",
            "⚡ Balanced Floating Dock & Instagram UI • Live Cloud Sync"
        ) ?: "⚡ Balanced Floating Dock & Instagram UI • Live Cloud Sync"

        return LiquidGlassState(
            animScale = prefs.getFloat("animScale", 1.2f),
            blurRadiusDp = prefs.getFloat("blurRadiusDp", 18f),
            oledBlackMode = savedOled,
            dataSaverMode = prefs.getBoolean("dataSaverMode", false),
            dataSavedMb = prefs.getFloat("dataSavedMb", 0.0f).toDouble(),
            performanceMode = UiPerformanceMode.fromId(savedPerfId),
            themePreset = if (savedOled) ThemePreset.PURE_AMOLED else ThemePreset.fromId(savedPresetId),
            accentPreset = AccentColorPreset.fromId(savedAccentId),
            diwaliFestiveMode = savedDiwali,
            ghostFocusMode = prefs.getBoolean("ghostFocusMode", false),
            otaBannerText = savedOtaBanner
        )
    }

    fun persistLiquidGlassState(state: LiquidGlassState) {
        prefs.edit()
            .putFloat("animScale", state.animScale)
            .putFloat("blurRadiusDp", state.blurRadiusDp)
            .putBoolean("oledBlackMode", state.oledBlackMode)
            .putBoolean("dataSaverMode", state.dataSaverMode)
            .putFloat("dataSavedMb", state.dataSavedMb.toFloat())
            .putString("performanceMode", state.performanceMode.id)
            .putString("themePreset", state.themePreset.id)
            .putString("accentPreset", state.accentPreset.id)
            .putBoolean("diwaliFestiveMode", state.diwaliFestiveMode)
            .putBoolean("ghostFocusMode", state.ghostFocusMode)
            .putString("otaBannerText", state.otaBannerText)
            .apply()
    }
}
