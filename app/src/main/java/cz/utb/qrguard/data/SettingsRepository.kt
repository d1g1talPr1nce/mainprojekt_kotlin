package cz.utb.qrguard.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Uživatelská nastavení aplikace ukládaná lokálně přes SharedPreferences.
data class AppSettings(
    val onlineChecksEnabled: Boolean = true,
    val safeBrowsingConsentGranted: Boolean = false
)

interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    fun setOnlineChecksEnabled(enabled: Boolean)

    fun setSafeBrowsingConsentGranted(granted: Boolean)
}

class SharedPreferencesSettingsRepository(
    private val preferences: SharedPreferences
) : SettingsRepository {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val _settings = MutableStateFlow(readSettings())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun setOnlineChecksEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ONLINE_CHECKS_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(onlineChecksEnabled = enabled)
    }

    override fun setSafeBrowsingConsentGranted(granted: Boolean) {
        preferences.edit().putBoolean(KEY_SAFE_BROWSING_CONSENT_GRANTED, granted).apply()
        _settings.value = _settings.value.copy(safeBrowsingConsentGranted = granted)
    }

    private fun readSettings(): AppSettings = AppSettings(
        onlineChecksEnabled = preferences.getBoolean(KEY_ONLINE_CHECKS_ENABLED, true),
        safeBrowsingConsentGranted = preferences.getBoolean(KEY_SAFE_BROWSING_CONSENT_GRANTED, false)
    )

    private companion object {
        const val PREFS_NAME = "qrguard_settings"
        const val KEY_ONLINE_CHECKS_ENABLED = "online_checks_enabled"
        const val KEY_SAFE_BROWSING_CONSENT_GRANTED = "safe_browsing_consent_granted"
    }
}
