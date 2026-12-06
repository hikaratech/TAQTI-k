package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "taqti_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

enum class PalettePreset(
    val displayName: String,
    val description: String,
    val accentHex: Long,
    val accentLightHex: Long
) {
    OBSIDIAN_GOLD("Obsidian Gold", "Hitam gradien abu & garis emas klasik", 0xFFD4AF37, 0xFFF3D578),
    EMERALD_KUFI("Zamrud Kufi", "Hitam batu & aksen zamrud emas", 0xFF2EA87E, 0xFF6FE0B7),
    ROYAL_SAPPHIRE("Safir Malam", "Abu arang gelap & aksen safir", 0xFF4F8FF7, 0xFF91B9FF),
    CRIMSON_DAMASCUS("Delima Damaskus", "Obsidian pekat & aksen tembaga delima", 0xFFD96459, 0xFFF59D94),
    SANDSTONE_BRONZE("Kufi Perunggu", "Abu hangat & aksen perunggu pasir", 0xFFC68B59, 0xFFE8B88A),
    DYNAMIC_SYSTEM("Material You", "Warna dinamis sistem Android 12+", 0xFFD4AF37, 0xFFF3D578),
    CUSTOM("Kustom Pilihan", "Warna aksen pilihan Anda sendiri", 0xFFD4AF37, 0xFFF3D578)
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val palettePreset: PalettePreset = PalettePreset.OBSIDIAN_GOLD,
    val customAccentArgb: Long = 0xFFD4AF37,
    val offlineMode: Boolean = false,
    val relaxedZihaf: Boolean = true,
    val silahHa: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PALETTE_PRESET = stringPreferencesKey("palette_preset")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val RELAXED_ZIHAF = booleanPreferencesKey("relaxed_zihaf")
        val SILAH_HA = booleanPreferencesKey("silah_ha")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeMode = enumValues<ThemeMode>().firstOrNull { it.name == prefs[Keys.THEME_MODE] }
            ?: ThemeMode.DARK
        val palettePreset = enumValues<PalettePreset>().firstOrNull { it.name == prefs[Keys.PALETTE_PRESET] }
            ?: PalettePreset.OBSIDIAN_GOLD
        UserPreferences(
            themeMode = themeMode,
            palettePreset = palettePreset,
            customAccentArgb = prefs[Keys.CUSTOM_ACCENT] ?: 0xFFD4AF37L,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            relaxedZihaf = prefs[Keys.RELAXED_ZIHAF] ?: true,
            silahHa = prefs[Keys.SILAH_HA] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPalettePreset(preset: PalettePreset) {
        context.dataStore.edit { it[Keys.PALETTE_PRESET] = preset.name }
    }

    suspend fun setCustomAccent(argb: Long) {
        context.dataStore.edit {
            it[Keys.CUSTOM_ACCENT] = argb
            it[Keys.PALETTE_PRESET] = PalettePreset.CUSTOM.name
        }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setRelaxedZihaf(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RELAXED_ZIHAF] = enabled }
    }

    suspend fun setSilahHa(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SILAH_HA] = enabled }
    }
}
