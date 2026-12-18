package com.fabian.mifz150.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.fabian.mifz150.domain.MotoLook
import com.fabian.mifz150.domain.MotoPaint
import com.fabian.mifz150.domain.MotoStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) { SYSTEM("Automático"), LIGHT("Claro"), DARK("Oscuro") }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
)

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            notificationsEnabled = prefs[NOTIFICATIONS] ?: true,
        )
    }.distinctUntilChanged()

    val motoLook: Flow<MotoLook> = dataStore.data.map { prefs ->
        MotoLook(
            style = prefs[MOTO_STYLE]?.let { runCatching { MotoStyle.valueOf(it) }.getOrNull() } ?: MotoStyle.REAL,
            paint = prefs[MOTO_PAINT]?.let { runCatching { MotoPaint.valueOf(it) }.getOrNull() },
        )
    }.distinctUntilChanged()

    suspend fun setMotoLook(look: MotoLook) {
        dataStore.edit { prefs ->
            prefs[MOTO_STYLE] = look.style.name
            if (look.paint == null) prefs.remove(MOTO_PAINT) else prefs[MOTO_PAINT] = look.paint.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS] = enabled }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val MOTO_STYLE = stringPreferencesKey("moto_style")
        val MOTO_PAINT = stringPreferencesKey("moto_paint")
    }
}
