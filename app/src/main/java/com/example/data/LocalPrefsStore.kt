package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_local_prefs")

class LocalPrefsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DNS_PRESET = stringPreferencesKey("dns_preset")
        val CUSTOM_DNS = stringPreferencesKey("custom_dns")
        val ALERT_50 = booleanPreferencesKey("alert_50")
        val ALERT_80 = booleanPreferencesKey("alert_80")
        val ALERT_90 = booleanPreferencesKey("alert_90")
        val TAMPER_LOCK = booleanPreferencesKey("tamper_lock")
        val MANUAL_LOCKDOWN = booleanPreferencesKey("manual_lockdown")
        val AUTO_SILENT_PRAYER = booleanPreferencesKey("auto_silent_prayer")
        val SILENT_DURATION = intPreferencesKey("silent_duration")
        fun safeFlag(k: String) = booleanPreferencesKey("safe_$k")
        fun reelsFlag(k: String) = booleanPreferencesKey("reels_$k")
        fun notifFlag(k: String) = booleanPreferencesKey("notif_$k")
    }

    val stateFlow: Flow<LocalProtectionState> = context.noorDataStore.data.map { prefs ->
        val safeDefaults = defaultSafeInternetFlags()
        val safeMap = safeDefaults.mapValues { (k, def) -> prefs[Keys.safeFlag(k)] ?: def }

        val reelsDefaults = defaultReelsFlags()
        val reelsMap = reelsDefaults.mapValues { (k, def) -> prefs[Keys.reelsFlag(k)] ?: def }

        val notifDefaults = defaultNotificationFlags()
        val notifMap = notifDefaults.mapValues { (k, def) -> prefs[Keys.notifFlag(k)] ?: def }

        LocalProtectionState(
            themeMode = prefs[Keys.THEME_MODE] ?: "dark",
            language = prefs[Keys.LANGUAGE] ?: "bn",
            dnsPreset = prefs[Keys.DNS_PRESET] ?: "CLEANBROWSING_FAMILY",
            customDns = prefs[Keys.CUSTOM_DNS] ?: "185.228.168.168",
            safeInternetFlags = safeMap,
            reelsFlags = reelsMap,
            notificationFlags = notifMap,
            alert50 = prefs[Keys.ALERT_50] ?: true,
            alert80 = prefs[Keys.ALERT_80] ?: true,
            alert90 = prefs[Keys.ALERT_90] ?: true,
            tamperLockEnabled = prefs[Keys.TAMPER_LOCK] ?: false,
            manualLockdownActive = prefs[Keys.MANUAL_LOCKDOWN] ?: false,
            autoSilentPrayer = prefs[Keys.AUTO_SILENT_PRAYER] ?: false,
            silentDurationMinutes = prefs[Keys.SILENT_DURATION] ?: 20
        )
    }

    suspend fun setThemeMode(mode: String) {
        context.noorDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setLanguage(lang: String) {
        context.noorDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setDnsPreset(preset: String, ip: String) {
        context.noorDataStore.edit {
            it[Keys.DNS_PRESET] = preset
            it[Keys.CUSTOM_DNS] = ip
        }
    }

    suspend fun setSafeFlag(key: String, enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.safeFlag(key)] = enabled }
    }

    suspend fun applyProtectionLevel(level: ProtectionLevel) {
        context.noorDataStore.edit { prefs ->
            when (level) {
                ProtectionLevel.BASIC -> {
                    prefs[Keys.safeFlag("malware")] = true
                    prefs[Keys.safeFlag("phishing")] = true
                    prefs[Keys.safeFlag("scam")] = true
                    prefs[Keys.safeFlag("adult")] = false
                    prefs[Keys.safeFlag("porn")] = false
                    prefs[Keys.safeFlag("gambling")] = false
                    prefs[Keys.safeFlag("dating")] = false
                    prefs[Keys.safeFlag("ads")] = false
                    prefs[Keys.safeFlag("trackers")] = false
                }
                ProtectionLevel.MODERATE -> {
                    defaultSafeInternetFlags().forEach { (k, v) -> prefs[Keys.safeFlag(k)] = v }
                }
                ProtectionLevel.STRONG -> {
                    defaultSafeInternetFlags().keys.forEach { k -> prefs[Keys.safeFlag(k)] = true }
                }
            }
        }
    }

    suspend fun setReelsFlag(key: String, enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.reelsFlag(key)] = enabled }
    }

    suspend fun setNotificationFlag(key: String, enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.notifFlag(key)] = enabled }
    }

    suspend fun setAlertThreshold(percent: Int, enabled: Boolean) {
        context.noorDataStore.edit {
            when (percent) {
                50 -> it[Keys.ALERT_50] = enabled
                80 -> it[Keys.ALERT_80] = enabled
                90 -> it[Keys.ALERT_90] = enabled
            }
        }
    }

    suspend fun setTamperLock(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.TAMPER_LOCK] = enabled }
    }

    suspend fun setManualLockdown(active: Boolean) {
        context.noorDataStore.edit { it[Keys.MANUAL_LOCKDOWN] = active }
    }

    suspend fun setAutoSilentPrayer(enabled: Boolean, durationMinutes: Int) {
        context.noorDataStore.edit {
            it[Keys.AUTO_SILENT_PRAYER] = enabled
            it[Keys.SILENT_DURATION] = durationMinutes.coerceIn(5, 60)
        }
    }
}
