package id.xms.xtrakernelmanager.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class XkmSettingsStore(
    private val prefs: SharedPreferences,
) {
    var themeMode: ThemeMode by mutableStateOf(
        prefs.loadEnum(KEY_THEME, ThemeMode.SYSTEM),
    )
        private set

    /** True only after the user has finished the setup/splash flow. */
    var setupCompleted: Boolean
        get() = prefs.getBoolean(KEY_SETUP_COMPLETED, false)
        private set(value) {
            prefs.edit().putBoolean(KEY_SETUP_COMPLETED, value).apply()
        }

    fun markSetupCompleted() {
        setupCompleted = true
    }

    fun updateThemeMode(value: ThemeMode) {
        themeMode = value
        prefs.edit().putString(KEY_THEME, value.name).apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_SETUP_COMPLETED = "setup_completed"

        fun fromContext(context: Context): XkmSettingsStore =
            XkmSettingsStore(context.getSharedPreferences("xkm_settings", Context.MODE_PRIVATE))
    }
}

private inline fun <reified T : Enum<T>> SharedPreferences.loadEnum(key: String, fallback: T): T =
    getString(key, null)?.let { stored ->
        runCatching { enumValueOf<T>(stored) }.getOrNull()
    } ?: fallback
