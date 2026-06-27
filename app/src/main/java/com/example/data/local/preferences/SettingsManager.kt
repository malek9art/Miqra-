package com.example.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "miqra_settings")

class SettingsManager(private val context: Context) {

    companion object {
        val KEY_STORE_NAME = stringPreferencesKey("store_name")
        val KEY_STORE_LOGO = stringPreferencesKey("store_logo")
        val KEY_CONTACT_PHONE = stringPreferencesKey("contact_phone")
        val KEY_CONTACT_EMAIL = stringPreferencesKey("contact_email")
        val KEY_CONTACT_WEBSITE = stringPreferencesKey("contact_website")
        val KEY_PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // LIGHT, DARK, SYSTEM
        val KEY_IS_INITIALIZED = booleanPreferencesKey("is_initialized")
        
        // Security Preferences
        val KEY_BIOMETRICS_ENABLED = booleanPreferencesKey("biometrics_enabled")
        val KEY_APP_PIN = stringPreferencesKey("app_pin")
        val KEY_LAST_ACTIVE = longPreferencesKey("last_active_timestamp")
        val KEY_INACTIVITY_TIMEOUT_SEC = longPreferencesKey("inactivity_timeout")
    }

    val storeName: Flow<String> = context.dataStore.data.map { it[KEY_STORE_NAME] ?: "" }
    val storeLogo: Flow<String> = context.dataStore.data.map { it[KEY_STORE_LOGO] ?: "" }
    val contactPhone: Flow<String> = context.dataStore.data.map { it[KEY_CONTACT_PHONE] ?: "" }
    val contactEmail: Flow<String> = context.dataStore.data.map { it[KEY_CONTACT_EMAIL] ?: "" }
    val contactWebsite: Flow<String> = context.dataStore.data.map { it[KEY_CONTACT_WEBSITE] ?: "" }
    val primaryColor: Flow<String> = context.dataStore.data.map { it[KEY_PRIMARY_COLOR] ?: "#4C1D95" }
    val themeMode: Flow<String> = context.dataStore.data.map { it[KEY_THEME_MODE] ?: "SYSTEM" }
    val isInitialized: Flow<Boolean> = context.dataStore.data.map { it[KEY_IS_INITIALIZED] ?: false }
    
    // Security flows
    val biometricsEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_BIOMETRICS_ENABLED] ?: false }
    val appPin: Flow<String> = context.dataStore.data.map { it[KEY_APP_PIN] ?: "" }
    val lastActive: Flow<Long> = context.dataStore.data.map { it[KEY_LAST_ACTIVE] ?: 0L }
    val inactivityTimeoutSec: Flow<Long> = context.dataStore.data.map { it[KEY_INACTIVITY_TIMEOUT_SEC] ?: 180L } // 3 mins default

    suspend fun saveSetupSettings(
        name: String,
        logo: String,
        phone: String,
        email: String,
        website: String,
        colorHex: String,
        theme: String
    ) {
        context.dataStore.edit { preferences ->
            preferences[KEY_STORE_NAME] = name
            preferences[KEY_STORE_LOGO] = logo
            preferences[KEY_CONTACT_PHONE] = phone
            preferences[KEY_CONTACT_EMAIL] = email
            preferences[KEY_CONTACT_WEBSITE] = website
            preferences[KEY_PRIMARY_COLOR] = colorHex
            preferences[KEY_THEME_MODE] = theme
            preferences[KEY_IS_INITIALIZED] = true
        }
    }

    suspend fun updateThemeMode(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = theme
        }
    }

    suspend fun updateSecuritySettings(biometricsEnabled: Boolean, pin: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BIOMETRICS_ENABLED] = biometricsEnabled
            preferences[KEY_APP_PIN] = pin
        }
    }

    suspend fun updateLastActive(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_ACTIVE] = timestamp
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
