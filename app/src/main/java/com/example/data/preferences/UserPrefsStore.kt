package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AiEngineMode
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.AlexaThemeId
import com.example.domain.model.VoiceGender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alexaDataStore: DataStore<Preferences> by preferencesDataStore(name = "alexa_prefs")

data class UserPreferences(
    val themeId: AlexaThemeId = AlexaThemeId.JARVIS_BLUE,
    val language: AlexaLanguage = AlexaLanguage.EN,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val aiEngineMode: AiEngineMode = AiEngineMode.FIREBASE_AI,
    val wakeWordEnabled: Boolean = false,
    val continuousConversation: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val preferredTitle: String = "",
    val backendProxyUrl: String = ""
)

class UserPrefsStore(context: Context) {
    private val dataStore = context.applicationContext.alexaDataStore

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val LANGUAGE = stringPreferencesKey("language")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val AI_ENGINE = stringPreferencesKey("ai_engine")
        val WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        val CONTINUOUS = booleanPreferencesKey("continuous_conversation")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val PREFERRED_TITLE = stringPreferencesKey("preferred_title")
        val BACKEND_PROXY_URL = stringPreferencesKey("backend_proxy_url")
    }

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeId = AlexaThemeId.fromName(prefs[Keys.THEME_ID]),
            language = AlexaLanguage.fromCode(prefs[Keys.LANGUAGE]),
            voiceGender = VoiceGender.fromName(prefs[Keys.VOICE_GENDER]),
            aiEngineMode = AiEngineMode.fromName(prefs[Keys.AI_ENGINE]),
            wakeWordEnabled = prefs[Keys.WAKE_WORD] ?: false,
            continuousConversation = prefs[Keys.CONTINUOUS] ?: false,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            preferredTitle = prefs[Keys.PREFERRED_TITLE].orEmpty(),
            backendProxyUrl = prefs[Keys.BACKEND_PROXY_URL].orEmpty()
        )
    }

    suspend fun setTheme(themeId: AlexaThemeId) {
        dataStore.edit { it[Keys.THEME_ID] = themeId.name }
    }

    suspend fun setLanguage(language: AlexaLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setVoiceGender(gender: VoiceGender) {
        dataStore.edit { it[Keys.VOICE_GENDER] = gender.name }
    }

    suspend fun setAiEngineMode(mode: AiEngineMode) {
        dataStore.edit { it[Keys.AI_ENGINE] = mode.name }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.WAKE_WORD] = enabled }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        dataStore.edit { it[Keys.CONTINUOUS] = enabled }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setPreferredTitle(title: String) {
        dataStore.edit { it[Keys.PREFERRED_TITLE] = title.trim().take(40) }
    }

    suspend fun setBackendProxyUrl(url: String) {
        dataStore.edit { it[Keys.BACKEND_PROXY_URL] = url.trim().take(300) }
    }
}
