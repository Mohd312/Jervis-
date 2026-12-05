package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_prefs")

data class JarvisPreferences(
    val darkTheme: Boolean = true,
    val selectedModelId: String = "gemini-4-hydrogen",
    val autoSpeakReplies: Boolean = true,
    val continuousConversation: Boolean = false,
    val voiceLocaleTag: String = "en-US",
    val speechRate: Float = 1.05f,
    val confirmSensitiveActions: Boolean = true,
    val customProviderEndpoint: String = "",
    val customProviderModel: String = "",
    val customProviderApiKey: String = ""
)

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SELECTED_MODEL = stringPreferencesKey("selected_model")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive")
        val CUSTOM_ENDPOINT = stringPreferencesKey("custom_provider_endpoint")
        val CUSTOM_MODEL = stringPreferencesKey("custom_provider_model")
        val CUSTOM_KEY = stringPreferencesKey("custom_provider_api_key")
    }

    val preferencesFlow: Flow<JarvisPreferences> = context.jarvisDataStore.data.map { prefs ->
        JarvisPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            selectedModelId = prefs[Keys.SELECTED_MODEL] ?: "gemini-4-hydrogen",
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            continuousConversation = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            voiceLocaleTag = prefs[Keys.VOICE_LOCALE] ?: "en-US",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.05f,
            confirmSensitiveActions = prefs[Keys.CONFIRM_SENSITIVE] ?: true,
            customProviderEndpoint = prefs[Keys.CUSTOM_ENDPOINT] ?: "",
            customProviderModel = prefs[Keys.CUSTOM_MODEL] ?: "",
            customProviderApiKey = prefs[Keys.CUSTOM_KEY] ?: ""
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSelectedModel(modelId: String) {
        context.jarvisDataStore.edit { it[Keys.SELECTED_MODEL] = modelId }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setVoiceLocale(localeTag: String) {
        context.jarvisDataStore.edit { it[Keys.VOICE_LOCALE] = localeTag }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate }
    }

    suspend fun setConfirmSensitiveActions(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CONFIRM_SENSITIVE] = enabled }
    }

    suspend fun updateCustomProvider(endpoint: String, model: String, apiKey: String) {
        context.jarvisDataStore.edit {
            it[Keys.CUSTOM_ENDPOINT] = endpoint.trim()
            it[Keys.CUSTOM_MODEL] = model.trim()
            it[Keys.CUSTOM_KEY] = apiKey.trim()
        }
    }
}
