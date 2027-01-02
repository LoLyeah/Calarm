package dev.calarm.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PrioritySettingsCodec
import dev.calarm.app.domain.model.ThemePolarity
import dev.calarm.app.domain.model.TierDefaultProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calarm_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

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
    val hasSeededDefaults: Boolean = false,
    val hasSyncedPriorityProfilesV3: Boolean = false,
    val hasRequestedNotificationPermission: Boolean = false,
    val prioritySettings: PrioritySettings = PrioritySettings(),
    val savedAlarmStreamVolume: Int = -1,
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckEpochMs: Long = 0L,
    val dismissedUpdateTag: String? = null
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
        val SYNCED_PRIORITY_PROFILES_V3 = booleanPreferencesKey("synced_priority_profiles_v3")
        val REQUESTED_NOTIF_PERMISSION = booleanPreferencesKey("requested_notif_permission")
        val PRIORITY_SETTINGS_JSON = stringPreferencesKey("priority_settings_json")
        val SAVED_ALARM_STREAM_VOLUME = intPreferencesKey("saved_alarm_stream_vol")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val DISMISSED_UPDATE_TAG = stringPreferencesKey("dismissed_update_tag")
    }

    private val safeData: Flow<Preferences> = context.dataStore.data.catch { error ->
        if (error is IOException) {
            emit(emptyPreferences())
        } else {
            throw error
        }
    }

    val preferences: Flow<UserPreferences> = safeData.map { prefs ->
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
            hasSeededDefaults = prefs[Keys.SEEDED_DEFAULTS] ?: false,
            hasSyncedPriorityProfilesV3 = prefs[Keys.SYNCED_PRIORITY_PROFILES_V3] ?: false,
            hasRequestedNotificationPermission = prefs[Keys.REQUESTED_NOTIF_PERMISSION] ?: false,
            prioritySettings = decodePrioritySettings(prefs[Keys.PRIORITY_SETTINGS_JSON]),
            savedAlarmStreamVolume = prefs[Keys.SAVED_ALARM_STREAM_VOLUME] ?: -1,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckEpochMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            dismissedUpdateTag = prefs[Keys.DISMISSED_UPDATE_TAG]?.takeIf { it.isNotBlank() }
        )
    }

    val prioritySettings: Flow<PrioritySettings> = safeData.map { prefs ->
        decodePrioritySettings(prefs[Keys.PRIORITY_SETTINGS_JSON])
    }

    private fun decodePrioritySettings(raw: String?): PrioritySettings =
        PrioritySettingsCodec.decode(raw).settings

    suspend fun getPrioritySettings(): PrioritySettings = prioritySettings.first()

    suspend fun setPrioritySettings(settings: PrioritySettings) {
        val encoded = PrioritySettingsCodec.encode(settings)
        context.dataStore.edit { it[Keys.PRIORITY_SETTINGS_JSON] = encoded }
    }

    suspend fun updateTierDefault(profile: TierDefaultProfile) {
        context.dataStore.edit { prefs ->
            val current = decodePrioritySettings(prefs[Keys.PRIORITY_SETTINGS_JSON])
            val updated = current.withProfile(profile)
            prefs[Keys.PRIORITY_SETTINGS_JSON] = PrioritySettingsCodec.encode(updated)
        }
    }

    suspend fun getSavedAlarmStreamVolume(): Int =
        safeData.first()[Keys.SAVED_ALARM_STREAM_VOLUME] ?: -1

    suspend fun setSavedAlarmStreamVolume(volume: Int) {
        context.dataStore.edit { it[Keys.SAVED_ALARM_STREAM_VOLUME] = volume }
    }

    suspend fun clearSavedAlarmStreamVolume() {
        context.dataStore.edit { it.remove(Keys.SAVED_ALARM_STREAM_VOLUME) }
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

    suspend fun markPriorityProfilesV3Synced() {
        context.dataStore.edit { it[Keys.SYNCED_PRIORITY_PROFILES_V3] = true }
    }

    suspend fun markNotificationPermissionRequested() {
        context.dataStore.edit { it[Keys.REQUESTED_NOTIF_PERMISSION] = true }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = epochMs }
    }

    suspend fun setDismissedUpdateTag(tag: String?) {
        context.dataStore.edit { prefs ->
            if (tag.isNullOrBlank()) {
                prefs.remove(Keys.DISMISSED_UPDATE_TAG)
            } else {
                prefs[Keys.DISMISSED_UPDATE_TAG] = tag
            }
        }
    }
}
