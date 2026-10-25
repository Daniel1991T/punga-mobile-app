package com.danieltifui.punga.data.settings

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.content.edit

enum class ThemeMode { SYSTEM, LIGHT, DARK }

// Preferințe mici, păstrate pe telefon (SharedPreferences): fără bibliotecă nouă
@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("punga_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readTheme())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _gpuEnabled = MutableStateFlow(prefs.getBoolean(KEY_GPU, true))
    val gpuEnabled: StateFlow<Boolean> = _gpuEnabled.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.name) }
        _themeMode.value = mode
    }

    fun setGpuEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_GPU, enabled) }
        _gpuEnabled.value = enabled
    }

    private fun readTheme(): ThemeMode =
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "SYSTEM") }
            .getOrDefault(ThemeMode.SYSTEM)

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_GPU = "gpu_enabled"
    }
}