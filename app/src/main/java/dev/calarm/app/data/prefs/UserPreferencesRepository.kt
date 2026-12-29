package dev.calarm.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.domain.model.BlurQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calarm_prefs")

data class UserPreferences(
    val blurQuality: BlurQuality = BlurQuality.LIQUID_GLASS,
    val use24HourClock: Boolean = false,
    val defaultSnoozeMinutes: Int = 10,
    val defaultQuickDelayMinutes: Int = 10,
    val dynamicTemplateAmbient: Boolean = true,
    val hasSeededDefaults: Boolean = false
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val BLUR_QUALITY = stringPreferencesKey("blur_quality")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_min")
        val DEFAULT_DELAY = intPreferencesKey("default_delay_min")
        val DYNAMIC_AMBIENT = booleanPreferencesKey("dynamic_ambient")
        val SEEDED_DEFAULTS = booleanPreferencesKey("seeded_defaults")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            blurQuality = prefs[Keys.BLUR_QUALITY]
                ?.let { runCatching { BlurQuality.valueOf(it) }.getOrNull() }
                ?: BlurQuality.LIQUID_GLASS,
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 10,
            defaultQuickDelayMinutes = prefs[Keys.DEFAULT_DELAY] ?: 10,
            dynamicTemplateAmbient = prefs[Keys.DYNAMIC_AMBIENT] ?: true,
            hasSeededDefaults = prefs[Keys.SEEDED_DEFAULTS] ?: false
        )
    }

    suspend fun setBlurQuality(quality: BlurQuality) {
        context.dataStore.edit { it[Keys.BLUR_QUALITY] = quality.name }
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

    suspend fun setDynamicTemplateAmbient(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_AMBIENT] = enabled }
    }

    suspend fun markDefaultsSeeded() {
        context.dataStore.edit { it[Keys.SEEDED_DEFAULTS] = true }
    }
}
