package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * DZ PREMIUM UI FACTORY V1 — Dedicated UI Factory Preferences State (Phase 2B -> Phase 6).
 *
 * Strictly decoupled from Room and non-destructive toward existing DataStore keys.
 * - For brand-new installations (no persisted theme preset or dark-mode preference),
 *   defaults to the Phase 6 showcase identity: [DzThemePreset.BEAUTY_LUXURY] Light (`effectiveDarkTheme = false`).
 * - For existing users with saved preferences (`is_dark_theme` or `dz_ui_theme_preset`),
 *   their persisted choices are 100% preserved and never overwritten.
 */
data class DzUiPreferencesState(
    val themePreset: DzThemePreset = DzThemePreset.BEAUTY_LUXURY,
    val renderTier: DzRenderTier = DzRenderTier.BALANCED,
    val isAutoDetectedTier: Boolean = true,
    val manualRenderTierOverride: DzRenderTier? = null,
    val persistedDarkThemeOverride: Boolean? = null
) {
    val effectiveDarkTheme: Boolean
        get() = persistedDarkThemeOverride ?: false
}

/**
 * Safe, deterministic hardware tier detector.
 *
 * Security & performance invariant:
 * - Low-RAM devices, devices with <= 3072 MB RAM (<= 3 GB), or API < 28 receive [DzRenderTier.LITE].
 * - Other devices receive [DzRenderTier.BALANCED].
 * - [DzRenderTier.REALISTIC] is NEVER returned automatically; it requires explicit user selection.
 */
object DzDeviceTierDetector {
    const val LOW_RAM_THRESHOLD_MB: Long = 3072L
    const val MIN_BALANCED_SDK_INT: Int = 28

    fun detectSafeDefaultTier(
        totalRamMb: Long,
        isLowRamDevice: Boolean,
        sdkInt: Int
    ): DzRenderTier {
        return if (isLowRamDevice || totalRamMb <= LOW_RAM_THRESHOLD_MB || sdkInt < MIN_BALANCED_SDK_INT) {
            DzRenderTier.LITE
        } else {
            DzRenderTier.BALANCED
        }
    }

    fun detectForContext(context: Context): DzRenderTier {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return DzRenderTier.LITE
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        return detectSafeDefaultTier(
            totalRamMb = totalRamMb,
            isLowRamDevice = activityManager.isLowRamDevice,
            sdkInt = Build.VERSION.SDK_INT
        )
    }
}

/**
 * Dedicated DataStore repository for DZ PREMIUM UI FACTORY V1 preferences.
 *
 * Reuses exclusively the existing singleton `context.beautizyDataStore` declared in
 * `BeautizyDatabase.kt` (zero new `preferencesDataStore` delegate).
 * Uses strictly two isolated write keys (`dz_ui_theme_preset`, `dz_ui_render_tier`) and
 * reads `is_dark_theme` read-only to respect existing users while defaulting fresh installs
 * to BEAUTY_LUXURY Light without altering `BeautizyDatabase.kt`.
 */
class DzUiPreferencesRepository(
    private val context: Context,
    private val autoTierProvider: () -> DzRenderTier = {
        DzDeviceTierDetector.detectForContext(context)
    }
) {
    companion object {
        const val KEY_NAME_THEME_PRESET = "dz_ui_theme_preset"
        const val KEY_NAME_RENDER_TIER = "dz_ui_render_tier"

        private val KEY_THEME_PRESET = stringPreferencesKey(KEY_NAME_THEME_PRESET)
        private val KEY_RENDER_TIER = stringPreferencesKey(KEY_NAME_RENDER_TIER)
        private val KEY_EXISTING_DARK_THEME = booleanPreferencesKey("is_dark_theme")

        fun parseThemePresetOrNull(rawValue: String?): DzThemePreset? {
            val normalized = rawValue?.trim() ?: return null
            if (normalized.isEmpty()) return null
            return DzThemePreset.entries.find { it.key.equals(normalized, ignoreCase = true) }
        }

        fun parseRenderTierOrNull(rawValue: String?): DzRenderTier? {
            val normalized = rawValue?.trim() ?: return null
            if (normalized.isEmpty()) return null
            return DzRenderTier.entries.find { it.key.equals(normalized, ignoreCase = true) }
        }
    }

    val uiPreferencesFlow: Flow<DzUiPreferencesState> = context.beautizyDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val resolvedPreset = parseThemePresetOrNull(prefs[KEY_THEME_PRESET])
                ?: DzThemePreset.BEAUTY_LUXURY
            val manualTier = parseRenderTierOrNull(prefs[KEY_RENDER_TIER])
            val effectiveTier = manualTier ?: sanitizeAutoTier(autoTierProvider())
            val existingDarkPref = prefs[KEY_EXISTING_DARK_THEME]

            DzUiPreferencesState(
                themePreset = resolvedPreset,
                renderTier = effectiveTier,
                isAutoDetectedTier = manualTier == null,
                manualRenderTierOverride = manualTier,
                persistedDarkThemeOverride = existingDarkPref
            )
        }

    fun detectSafeAutoTier(): DzRenderTier = sanitizeAutoTier(autoTierProvider())

    suspend fun setThemePreset(preset: DzThemePreset) {
        context.beautizyDataStore.edit { prefs ->
            prefs[KEY_THEME_PRESET] = preset.key
        }
    }

    suspend fun setRenderTier(tier: DzRenderTier) {
        context.beautizyDataStore.edit { prefs ->
            prefs[KEY_RENDER_TIER] = tier.key
        }
    }

    suspend fun resetRenderTierToAuto() {
        context.beautizyDataStore.edit { prefs ->
            prefs.remove(KEY_RENDER_TIER)
        }
    }

    private fun sanitizeAutoTier(candidate: DzRenderTier): DzRenderTier {
        return if (candidate == DzRenderTier.REALISTIC) DzRenderTier.BALANCED else candidate
    }
}
