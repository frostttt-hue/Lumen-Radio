package com.lumen.radio.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val hideBroken: Boolean = true,
    val httpsOnly: Boolean = false,
    val dataSaver: Boolean = false,
    val resumeLast: Boolean = false,
    val dynamicColor: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("lumen_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString("theme", next.theme.name)
            .putBoolean("hideBroken", next.hideBroken)
            .putBoolean("httpsOnly", next.httpsOnly)
            .putBoolean("dataSaver", next.dataSaver)
            .putBoolean("resumeLast", next.resumeLast)
            .putBoolean("dynamicColor", next.dynamicColor)
            .apply()
        _settings.value = next
    }

    private fun read(): AppSettings = AppSettings(
        theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM),
        hideBroken = prefs.getBoolean("hideBroken", true),
        httpsOnly = prefs.getBoolean("httpsOnly", false),
        dataSaver = prefs.getBoolean("dataSaver", false),
        resumeLast = prefs.getBoolean("resumeLast", false),
        dynamicColor = prefs.getBoolean("dynamicColor", true),
    )
}
