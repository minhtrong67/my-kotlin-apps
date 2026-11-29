package com.minhtrong67.wifivault.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class TextSize(val scale: Float) { SMALL(0.875f), MEDIUM(1f), LARGE(1.125f) }
enum class StartPage(val route: String) {
    HOME("home"), WIFI("wifi"), CATEGORIES("categories"), STATS("stats"), SETTINGS("settings")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val seedIndex: Int = 0,
    val dynamicColor: Boolean = false,
    val textSize: TextSize = TextSize.MEDIUM,
    val startPage: StartPage = StartPage.HOME,
)

private val Context.dataStore by preferencesDataStore("wifi_vault_settings")

private object Keys {
    val theme = stringPreferencesKey("theme")
    val seed = intPreferencesKey("seed")
    val dynamic = booleanPreferencesKey("dynamic")
    val textSize = stringPreferencesKey("text_size")
    val start = stringPreferencesKey("start")
}

private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

/** Cài đặt giao diện lưu bằng DataStore (tương đương localStorage của bản web) */
class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = enumOr(p[Keys.theme], ThemeMode.SYSTEM),
            seedIndex = p[Keys.seed] ?: 0,
            dynamicColor = p[Keys.dynamic] ?: false,
            textSize = enumOr(p[Keys.textSize], TextSize.MEDIUM),
            startPage = enumOr(p[Keys.start], StartPage.HOME),
        )
    }

    suspend fun setTheme(v: ThemeMode) { context.dataStore.edit { it[Keys.theme] = v.name } }
    suspend fun setSeed(v: Int) { context.dataStore.edit { it[Keys.seed] = v; it[Keys.dynamic] = false } }
    suspend fun setDynamic(v: Boolean) { context.dataStore.edit { it[Keys.dynamic] = v } }
    suspend fun setTextSize(v: TextSize) { context.dataStore.edit { it[Keys.textSize] = v.name } }
    suspend fun setStartPage(v: StartPage) { context.dataStore.edit { it[Keys.start] = v.name } }
    suspend fun reset() { context.dataStore.edit { it.clear() } }
}
