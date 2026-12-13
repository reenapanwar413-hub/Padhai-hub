package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.padhaiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "padhai_hub_prefs"
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppThemePalette(
    val label: String,
    val tagline: String,
    val previewPrimaryHex: Long,
    val previewAccentHex: Long
) {
    EMERALD("Botanical", "Forest & Amber", 0xFF1B4332, 0xFFD97706),
    MIDNIGHT_INDIGO("Midnight", "Indigo & Sky", 0xFF312E81, 0xFF0284C7),
    SAKURA_DUSK("Sakura Dusk", "Plum & Sunset", 0xFF831843, 0xFFE11D48),
    AMBER_PARCHMENT("Espresso", "Mocha & Gold", 0xFF78350F, 0xFFD97706),
    OCEAN_SLATE("Oceanic", "Deep Teal & Cyan", 0xFF0F766E, 0xFF0891B2)
}

data class LocalAppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.EMERALD,
    val breakRemindersEnabled: Boolean = true,
    val distractionFreeDefault: Boolean = false,
    val autoDndEnabled: Boolean = false,
    val mindfulPauseSeconds: Int = 5,
    val shortsDetoxEnabled: Boolean = true
)

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val themePaletteKey = stringPreferencesKey("theme_palette")
    private val breakReminderKey = booleanPreferencesKey("break_reminders")
    private val distractionFreeKey = booleanPreferencesKey("distraction_free_default")
    private val autoDndKey = booleanPreferencesKey("auto_dnd_enabled")
    private val mindfulPauseSecKey = intPreferencesKey("mindful_pause_seconds")
    private val shortsDetoxKey = booleanPreferencesKey("shorts_detox_enabled")

    val settingsFlow: Flow<LocalAppSettings> = context.padhaiPrefsDataStore.data.map { prefs ->
        val modeRaw = prefs[themeModeKey] ?: ThemeMode.SYSTEM.name
        val mode = ThemeMode.entries.firstOrNull { it.name == modeRaw } ?: ThemeMode.SYSTEM
        val paletteRaw = prefs[themePaletteKey] ?: AppThemePalette.EMERALD.name
        val palette = AppThemePalette.entries.firstOrNull { it.name == paletteRaw } ?: AppThemePalette.EMERALD
        LocalAppSettings(
            themeMode = mode,
            themePalette = palette,
            breakRemindersEnabled = prefs[breakReminderKey] ?: true,
            distractionFreeDefault = prefs[distractionFreeKey] ?: false,
            autoDndEnabled = prefs[autoDndKey] ?: false,
            mindfulPauseSeconds = (prefs[mindfulPauseSecKey] ?: 5).coerceIn(3, 20),
            shortsDetoxEnabled = prefs[shortsDetoxKey] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.padhaiPrefsDataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.padhaiPrefsDataStore.edit { it[themePaletteKey] = palette.name }
    }

    suspend fun setBreakReminders(enabled: Boolean) {
        context.padhaiPrefsDataStore.edit { it[breakReminderKey] = enabled }
    }

    suspend fun setDistractionFreeDefault(enabled: Boolean) {
        context.padhaiPrefsDataStore.edit { it[distractionFreeKey] = enabled }
    }

    suspend fun setAutoDndEnabled(enabled: Boolean) {
        context.padhaiPrefsDataStore.edit { it[autoDndKey] = enabled }
    }

    suspend fun setMindfulPauseSeconds(seconds: Int) {
        context.padhaiPrefsDataStore.edit { it[mindfulPauseSecKey] = seconds.coerceIn(3, 20) }
    }

    suspend fun setShortsDetoxEnabled(enabled: Boolean) {
        context.padhaiPrefsDataStore.edit { it[shortsDetoxKey] = enabled }
    }
}
