package dev.calarm.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.ThemePolarity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calarm_prefs")

data class UserPreferences(
    val blurQuality: BlurQuality = BlurQuality.LIQUID_GLASS,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.MATERIAL_DYNAMIC,
    val gradientPreset: GradientPreset = GradientPreset.SLATE_MIST,
    val themePolarity: ThemePolarity = ThemePolarity.SYSTEM,
    val customWallpaperPath: String? = null,
    val wallpaperDimAlpha: Float = 0.35f,
    val wallpaperUseLightText: Boolean = true,
    val use24HourClock: Boolean = false,
    val defaultSnoozeMinutes: Int = 10,
    val defaultQuickDelayMinutes: Int = 10,
    val liveIslandEnabled: Boolean = true,
    val liveIslandWindow: LiveIslandWindow = LiveIslandWindow.WITHIN_2_HOURS,
    val dynamicTemplateAmbient: Boolean = true,
    val hasSeededDefaults: Boolean = false
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val BLUR_QUALITY = stringPreferencesKey("blur_quality")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val GRADIENT_PRESET = stringPreferencesKey("gradient_preset")
        val THEME_POLARITY = stringPreferencesKey("theme_polarity")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val WALLPAPER_LIGHT_TEXT = booleanPreferencesKey("wallpaper_light_text")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_min")
        val DEFAULT_DELAY = intPreferencesKey("default_delay_min")
        val LIVE_ISLAND_ENABLED = booleanPreferencesKey("live_island_enabled")
        val LIVE_ISLAND_WINDOW = stringPreferencesKey("live_island_window")
        val DYNAMIC_AMBIENT = booleanPreferencesKey("dynamic_ambient")
        val SEEDED_DEFAULTS = booleanPreferencesKey("seeded_defaults")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            blurQuality = prefs[Keys.BLUR_QUALITY]
                ?.let { runCatching { BlurQuality.valueOf(it) }.getOrNull() }
                ?: BlurQuality.LIQUID_GLASS,
            backgroundStyle = prefs[Keys.BACKGROUND_STYLE]
                ?.let { runCatching { BackgroundStyle.valueOf(it) }.getOrNull() }
                ?: BackgroundStyle.MATERIAL_DYNAMIC,
            gradientPreset = prefs[Keys.GRADIENT_PRESET]
                ?.let { runCatching { GradientPreset.valueOf(it) }.getOrNull() }
                ?: GradientPreset.SLATE_MIST,
            themePolarity = prefs[Keys.THEME_POLARITY]
                ?.let { runCatching { ThemePolarity.valueOf(it) }.getOrNull() }
                ?: ThemePolarity.SYSTEM,
            customWallpaperPath = prefs[Keys.WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperDimAlpha = prefs[Keys.WALLPAPER_DIM] ?: 0.35f,
            wallpaperUseLightText = prefs[Keys.WALLPAPER_LIGHT_TEXT] ?: true,
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 10,
            defaultQuickDelayMinutes = prefs[Keys.DEFAULT_DELAY] ?: 10,
            liveIslandEnabled = prefs[Keys.LIVE_ISLAND_ENABLED] ?: true,
            liveIslandWindow = prefs[Keys.LIVE_ISLAND_WINDOW]
                ?.let { runCatching { LiveIslandWindow.valueOf(it) }.getOrNull() }
                ?: LiveIslandWindow.WITHIN_2_HOURS,
            dynamicTemplateAmbient = prefs[Keys.DYNAMIC_AMBIENT] ?: true,
            hasSeededDefaults = prefs[Keys.SEEDED_DEFAULTS] ?: false
        )
    }

    suspend fun setBlurQuality(quality: BlurQuality) {
        context.dataStore.edit { it[Keys.BLUR_QUALITY] = quality.name }
    }

    suspend fun setBackgroundStyle(style: BackgroundStyle) {
        context.dataStore.edit { it[Keys.BACKGROUND_STYLE] = style.name }
    }

    suspend fun setGradientPreset(preset: GradientPreset) {
        context.dataStore.edit { it[Keys.GRADIENT_PRESET] = preset.name }
    }

    suspend fun setThemePolarity(polarity: ThemePolarity) {
        context.dataStore.edit { it[Keys.THEME_POLARITY] = polarity.name }
    }

    suspend fun setCustomWallpaper(path: String?, useLightText: Boolean) {
        context.dataStore.edit { prefs ->
            if (path == null) {
                prefs.remove(Keys.WALLPAPER_PATH)
            } else {
                prefs[Keys.WALLPAPER_PATH] = path
                prefs[Keys.WALLPAPER_LIGHT_TEXT] = useLightText
                prefs[Keys.BACKGROUND_STYLE] = BackgroundStyle.CUSTOM_WALLPAPER.name
            }
        }
    }

    suspend fun setWallpaperDimAlpha(alpha: Float) {
        context.dataStore.edit { it[Keys.WALLPAPER_DIM] = alpha.coerceIn(0f, 0.85f) }
    }

    suspend fun setWallpaperUseLightText(useLightText: Boolean) {
        context.dataStore.edit { it[Keys.WALLPAPER_LIGHT_TEXT] = useLightText }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_SNOOZE] = minutes.coerceIn(1, 60) }
    }

    suspend fun setDefaultQuickDelayMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_DELAY] = minutes.coerceIn(1, 120) }
    }

    suspend fun setLiveIslandEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_ISLAND_ENABLED] = enabled }
    }

    suspend fun setLiveIslandWindow(window: LiveIslandWindow) {
        context.dataStore.edit {
            it[Keys.LIVE_ISLAND_WINDOW] = window.name
            it[Keys.LIVE_ISLAND_ENABLED] = window != LiveIslandWindow.OFF
        }
    }

    suspend fun setDynamicTemplateAmbient(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_AMBIENT] = enabled }
    }

    suspend fun markDefaultsSeeded() {
        context.dataStore.edit { it[Keys.SEEDED_DEFAULTS] = true }
    }
}
