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

    // Regulile sugerate pe care le-ai refuzat („cuvânt|categorie”): nu le mai propunem
    private val _dismissedSuggestions =
        MutableStateFlow(prefs.getStringSet(KEY_DISMISSED_SUGGESTIONS, emptySet()).orEmpty().toSet())
    val dismissedSuggestions: StateFlow<Set<String>> = _dismissedSuggestions.asStateFlow()

    fun dismissSuggestion(id: String) {
        val next = _dismissedSuggestions.value + id
        prefs.edit { putStringSet(KEY_DISMISSED_SUGGESTIONS, next) }
        _dismissedSuggestions.value = next
    }

    // Plățile recurente marcate „Nu e abonament” (cheia comerciantului): nu le mai arătăm
    private val _hiddenSubscriptions =
        MutableStateFlow(prefs.getStringSet(KEY_HIDDEN_SUBSCRIPTIONS, emptySet()).orEmpty().toSet())
    val hiddenSubscriptions: StateFlow<Set<String>> = _hiddenSubscriptions.asStateFlow()

    fun hideSubscription(key: String) = setHiddenSubscriptions(_hiddenSubscriptions.value + key)

    fun showSubscription(key: String) = setHiddenSubscriptions(_hiddenSubscriptions.value - key)

    // Folosită și la restaurarea din backup
    fun setHiddenSubscriptions(keys: Set<String>) {
        prefs.edit { putStringSet(KEY_HIDDEN_SUBSCRIPTIONS, keys) }
        _hiddenSubscriptions.value = keys
    }

    // La restaurarea din backup: lista refuzată vine din fișier
    fun setDismissedSuggestions(ids: Set<String>) {
        prefs.edit { putStringSet(KEY_DISMISSED_SUGGESTIONS, ids) }
        _dismissedSuggestions.value = ids
    }

    // Blocarea cu amprentă / PIN la deschiderea aplicației
    private val _lockEnabled = MutableStateFlow(prefs.getBoolean(KEY_LOCK, false))
    val lockEnabled: StateFlow<Boolean> = _lockEnabled.asStateFlow()

    fun setLockEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_LOCK, enabled) }
        _lockEnabled.value = enabled
    }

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
        const val KEY_DISMISSED_SUGGESTIONS = "dismissed_rule_suggestions"
        const val KEY_HIDDEN_SUBSCRIPTIONS = "hidden_subscriptions"
        const val KEY_LOCK = "lock_enabled"
    }
}