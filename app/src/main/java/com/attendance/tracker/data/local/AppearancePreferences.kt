package com.attendance.tracker.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.attendance.tracker.data.model.AppearanceSettings
import com.attendance.tracker.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore by preferencesDataStore(name = "ams_appearance_v1")

class AppearancePreferences(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val CORNER_RADIUS = intPreferencesKey("corner_radius")
        val BLUR_AMOUNT = intPreferencesKey("blur_amount")
        val SCALE = intPreferencesKey("scale")
        val UPDATED_AT = longPreferencesKey("updated_at")
    }

    val settings: Flow<AppearanceSettings> = context.appearanceDataStore.data.map { prefs ->
        val theme = when (prefs[Keys.THEME]) {
            "dark" -> ThemeMode.DARK
            "light" -> ThemeMode.LIGHT
            else -> ThemeMode.SYSTEM
        }
        AppearanceSettings(
            theme = theme,
            cornerRadius = (prefs[Keys.CORNER_RADIUS] ?: 16).coerceIn(0, 28),
            blurAmount = (prefs[Keys.BLUR_AMOUNT] ?: 24).coerceIn(0, 40),
            scale = (prefs[Keys.SCALE] ?: 100).coerceIn(80, 120),
            updatedAt = prefs[Keys.UPDATED_AT] ?: 0L
        )
    }

    suspend fun save(settings: AppearanceSettings) {
        context.appearanceDataStore.edit { prefs ->
            prefs[Keys.THEME] = when (settings.theme) {
                ThemeMode.SYSTEM -> "system"
                ThemeMode.DARK -> "dark"
                ThemeMode.LIGHT -> "light"
            }
            prefs[Keys.CORNER_RADIUS] = settings.cornerRadius.coerceIn(0, 28)
            prefs[Keys.BLUR_AMOUNT] = settings.blurAmount.coerceIn(0, 40)
            prefs[Keys.SCALE] = settings.scale.coerceIn(80, 120)
            prefs[Keys.UPDATED_AT] = settings.updatedAt
        }
    }
}
