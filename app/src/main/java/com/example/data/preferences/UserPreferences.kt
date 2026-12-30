package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.SensitiveTextGuard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "copynevis_prefs")

enum class AppLanguage(val code: String, val nativeName: String, val flagEmoji: String) {
    FA("fa", "فارسی", "🇮🇷"),
    EN("en", "English", "🇬🇧"),
    ZH("zh", "中文", "🇨🇳");

    companion object {
        fun fromCode(value: String?): AppLanguage = entries.firstOrNull { it.code == value } ?: FA
    }
}

enum class RetentionPeriod(val key: String, val durationMillis: Long) {
    HOURS_24("24h", TimeUnit.HOURS.toMillis(24)),
    DAYS_7("7d", TimeUnit.DAYS.toMillis(7)),
    DAYS_30("30d", TimeUnit.DAYS.toMillis(30)),
    NEVER("never", 0L);

    companion object {
        fun fromKey(value: String?): RetentionPeriod = entries.firstOrNull { it.key == value } ?: DAYS_7
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(value: String?): ThemeMode = entries.firstOrNull { it.key == value } ?: SYSTEM
    }
}

enum class TextDirectionMode(val key: String) {
    RTL("rtl"),
    LTR("ltr"),
    AUTO("auto");

    companion object {
        fun fromKey(value: String?): TextDirectionMode = entries.firstOrNull { it.key == value } ?: AUTO
    }
}

data class UserSettings(
    val appLanguage: AppLanguage = AppLanguage.FA,
    val hasSelectedLanguage: Boolean = false,
    val globalServiceEnabled: Boolean = true,
    val wasServicePreviouslyEnabled: Boolean = false,
    val liveCopyEnabled: Boolean = true,
    val autoSaveEnabled: Boolean = true,
    val retentionPeriod: RetentionPeriod = RetentionPeriod.DAYS_7,
    val protectClipboardOnClear: Boolean = true,
    val markClipSensitive: Boolean = false,
    val ignorePasswordFields: Boolean = true,
    val excludedPackages: Set<String> = SensitiveTextGuard.DEFAULT_EXCLUDED_PACKAGES,
    val statusNotificationEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val editorFontSizeSp: Float = 17f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textDirectionMode: TextDirectionMode = TextDirectionMode.AUTO,
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val HAS_SELECTED_LANGUAGE = booleanPreferencesKey("has_selected_language")
        val GLOBAL_SERVICE_ENABLED = booleanPreferencesKey("global_service_enabled")
        val WAS_SERVICE_PREVIOUSLY_ENABLED = booleanPreferencesKey("was_service_previously_enabled")
        val LIVE_COPY_ENABLED = booleanPreferencesKey("live_copy_enabled")
        val AUTO_SAVE_ENABLED = booleanPreferencesKey("auto_save_enabled")
        val RETENTION_PERIOD = stringPreferencesKey("retention_period")
        val PROTECT_CLIPBOARD_ON_CLEAR = booleanPreferencesKey("protect_clipboard_on_clear")
        val MARK_CLIP_SENSITIVE = booleanPreferencesKey("mark_clip_sensitive")
        val IGNORE_PASSWORD_FIELDS = booleanPreferencesKey("ignore_password_fields")
        val EXCLUDED_PACKAGES = stringSetPreferencesKey("excluded_packages")
        val EXCLUDED_DEFAULTS_SEEDED = booleanPreferencesKey("excluded_defaults_seeded")
        val STATUS_NOTIFICATION_ENABLED = booleanPreferencesKey("status_notification_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_DIRECTION_MODE = stringPreferencesKey("text_direction_mode")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val seeded = prefs[Keys.EXCLUDED_DEFAULTS_SEEDED] ?: false
            val savedExcluded = prefs[Keys.EXCLUDED_PACKAGES]
            val excluded = if (seeded && savedExcluded != null) {
                savedExcluded
            } else {
                (savedExcluded ?: emptySet()) + SensitiveTextGuard.DEFAULT_EXCLUDED_PACKAGES
            }

            UserSettings(
                appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
                hasSelectedLanguage = prefs[Keys.HAS_SELECTED_LANGUAGE] ?: false,
                globalServiceEnabled = prefs[Keys.GLOBAL_SERVICE_ENABLED] ?: true,
                wasServicePreviouslyEnabled = prefs[Keys.WAS_SERVICE_PREVIOUSLY_ENABLED] ?: false,
                liveCopyEnabled = prefs[Keys.LIVE_COPY_ENABLED] ?: true,
                autoSaveEnabled = prefs[Keys.AUTO_SAVE_ENABLED] ?: true,
                retentionPeriod = RetentionPeriod.fromKey(prefs[Keys.RETENTION_PERIOD]),
                protectClipboardOnClear = prefs[Keys.PROTECT_CLIPBOARD_ON_CLEAR] ?: true,
                markClipSensitive = prefs[Keys.MARK_CLIP_SENSITIVE] ?: false,
                ignorePasswordFields = prefs[Keys.IGNORE_PASSWORD_FIELDS] ?: true,
                excludedPackages = excluded,
                statusNotificationEnabled = prefs[Keys.STATUS_NOTIFICATION_ENABLED] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE] ?: 17f).coerceIn(14f, 24f),
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                textDirectionMode = TextDirectionMode.fromKey(prefs[Keys.TEXT_DIRECTION_MODE]),
            )
        }

    suspend fun setLanguage(language: AppLanguage, markSelected: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
            if (markSelected) {
                prefs[Keys.HAS_SELECTED_LANGUAGE] = true
            }
            if (!prefs.contains(Keys.TEXT_DIRECTION_MODE)) {
                prefs[Keys.TEXT_DIRECTION_MODE] = if (language == AppLanguage.FA) {
                    TextDirectionMode.RTL.key
                } else {
                    TextDirectionMode.AUTO.key
                }
            }
        }
    }

    suspend fun setGlobalServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLOBAL_SERVICE_ENABLED] = enabled }
    }

    suspend fun setWasServicePreviouslyEnabled(wasEnabled: Boolean) {
        context.dataStore.edit { it[Keys.WAS_SERVICE_PREVIOUSLY_ENABLED] = wasEnabled }
    }

    suspend fun setLiveCopyEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_COPY_ENABLED] = enabled }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SAVE_ENABLED] = enabled }
    }

    suspend fun setRetentionPeriod(period: RetentionPeriod) {
        context.dataStore.edit { it[Keys.RETENTION_PERIOD] = period.key }
    }

    suspend fun setProtectClipboardOnClear(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PROTECT_CLIPBOARD_ON_CLEAR] = enabled }
    }

    suspend fun setMarkClipSensitive(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MARK_CLIP_SENSITIVE] = enabled }
    }

    suspend fun setIgnorePasswordFields(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IGNORE_PASSWORD_FIELDS] = enabled }
    }

    suspend fun addExcludedPackage(pkg: String) {
        val clean = pkg.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = if (prefs[Keys.EXCLUDED_DEFAULTS_SEEDED] == true) {
                prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()
            } else {
                (prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()) + SensitiveTextGuard.DEFAULT_EXCLUDED_PACKAGES
            }
            prefs[Keys.EXCLUDED_DEFAULTS_SEEDED] = true
            prefs[Keys.EXCLUDED_PACKAGES] = current + clean
        }
    }

    suspend fun removeExcludedPackage(pkg: String) {
        context.dataStore.edit { prefs ->
            val current = if (prefs[Keys.EXCLUDED_DEFAULTS_SEEDED] == true) {
                prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()
            } else {
                (prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()) + SensitiveTextGuard.DEFAULT_EXCLUDED_PACKAGES
            }
            prefs[Keys.EXCLUDED_DEFAULTS_SEEDED] = true
            prefs[Keys.EXCLUDED_PACKAGES] = current - pkg
        }
    }

    suspend fun setStatusNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STATUS_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setEditorFontSizeSp(size: Float) {
        context.dataStore.edit { it[Keys.EDITOR_FONT_SIZE] = size.coerceIn(14f, 24f) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setTextDirectionMode(mode: TextDirectionMode) {
        context.dataStore.edit { it[Keys.TEXT_DIRECTION_MODE] = mode.key }
    }
}
