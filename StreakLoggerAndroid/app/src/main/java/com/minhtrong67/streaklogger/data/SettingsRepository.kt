package com.minhtrong67.streaklogger.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class TextSize(val scale: Float) { SMALL(0.9f), MEDIUM(1f), LARGE(1.15f) }
enum class AppFont { SYSTEM, BE_VIETNAM_PRO }

/** Khóa màu đặc biệt: lấy màu từ hình nền (Material You), chỉ có từ Android 12. */
const val MATERIAL_YOU_KEY = "material_you"
const val DEFAULT_COLOR_KEY = "violet"

/** Cài đặt giao diện, lưu theo từng thiết bị (giống bản web lưu trong localStorage). */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorKey: String = DEFAULT_COLOR_KEY,
    val textSize: TextSize = TextSize.MEDIUM,
    val font: AppFont = AppFont.SYSTEM,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val kTheme = stringPreferencesKey("theme_mode")
    private val kColor = stringPreferencesKey("color_key")
    private val kSize = stringPreferencesKey("text_size")
    private val kFont = stringPreferencesKey("font")

    private inline fun <reified E : Enum<E>> Preferences.enum(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

    val settings: Flow<AppSettings> = context.settingsStore.data.map { p ->
        AppSettings(
            themeMode = p.enum(kTheme, ThemeMode.SYSTEM),
            colorKey = p[kColor] ?: DEFAULT_COLOR_KEY,
            textSize = p.enum(kSize, TextSize.MEDIUM),
            font = p.enum(kFont, AppFont.SYSTEM),
        )
    }

    suspend fun setThemeMode(v: ThemeMode) = context.settingsStore.edit { it[kTheme] = v.name }
    suspend fun setColorKey(v: String) = context.settingsStore.edit { it[kColor] = v }
    suspend fun setTextSize(v: TextSize) = context.settingsStore.edit { it[kSize] = v.name }
    suspend fun setFont(v: AppFont) = context.settingsStore.edit { it[kFont] = v.name }

    /** Đặt lại giao diện về mặc định (không đụng tới ngôn ngữ và dữ liệu). */
    suspend fun resetAppearance() = context.settingsStore.edit {
        it.remove(kTheme); it.remove(kColor); it.remove(kSize); it.remove(kFont)
    }
}
