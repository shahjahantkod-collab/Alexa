package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AlexaLanguage(
    val code: String,
    val label: String,
    val nativeLabel: String,
    val localeTag: String
) {
    EN("EN", "English", "English", "en-US"),
    BN("BN", "Bangla", "বাংলা", "bn-BD"),
    HI("HI", "Hindi", "हिन्दी", "hi-IN");

    companion object {
        fun fromCode(raw: String?): AlexaLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class VoiceGender(val label: String) {
    FEMALE("Natural Female"),
    MALE("Natural Male");

    companion object {
        fun fromName(raw: String?): VoiceGender =
            entries.firstOrNull { it.name == raw } ?: FEMALE
    }
}

enum class AiEngineMode(val label: String, val subtitle: String) {
    FIREBASE_AI("Alexa Neural Core", "Secure Firebase AI Logic (Zero-Key)"),
    OPENAI_CHATGPT("ChatGPT Secure Proxy", "Firebase Function Backend (Zero APK Key)");

    companion object {
        fun fromName(raw: String?): AiEngineMode =
            entries.firstOrNull { it.name == raw } ?: FIREBASE_AI
    }
}

enum class AlexaThemeId(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    JARVIS_BLUE("JARVIS Blue Holographic", "Black & Electric Blue • 3D HUD", "DARK • HUD"),
    CYBERPUNK_NEON("Cyberpunk Neon", "Black, Purple, Pink & Neon Blue", "DARK • NEON"),
    LUXURY_GOLD("Luxury Black & Gold", "Matte Black, Gold & Champagne", "DARK • LUXURY"),
    FUTURE_SILVER("Future Silver", "White, Silver & Ice Blue", "LIGHT • CLEAN"),
    GALAXY_AI("Galaxy AI", "Deep Space, Stars & Cosmic Violet", "DARK • COSMIC");

    companion object {
        fun fromName(raw: String?): AlexaThemeId = when (raw) {
            "CYBER_CYAN" -> JARVIS_BLUE
            "AURORA_ROSE" -> CYBERPUNK_NEON
            "STARLIGHT_GOLD" -> LUXURY_GOLD
            "SAKURA_MINT" -> FUTURE_SILVER
            "NEBULA_VIOLET" -> GALAXY_AI
            else -> entries.firstOrNull { it.name == raw } ?: JARVIS_BLUE
        }
    }
}

enum class AssistantStatus(val label: String) {
    IDLE("STANDBY"),
    LISTENING("LISTENING"),
    THINKING("PROCESSING"),
    SPEAKING("SPEAKING")
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class SmartDeviceType(val label: String) {
    LIGHT("Smart Light"),
    PLUG("Smart Plug"),
    FAN("Smart Fan"),
    AC("Air Conditioner"),
    TV("Smart TV");

    companion object {
        fun fromRaw(raw: String?): SmartDeviceType =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class DeviceProtocol(val label: String) {
    WIFI("Wi-Fi"),
    MATTER("Matter");

    companion object {
        fun fromRaw(raw: String?): DeviceProtocol =
            entries.firstOrNull { it.name == raw } ?: WIFI
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "ALEXA",
    val text: String = "",
    val intentTag: String = "CHAT",
    val language: String = "EN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlexaTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val priority: String = "MEDIUM",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlexaReminder(
    @DocumentId val id: String = "",
    val title: String = "",
    val timeLabel: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlexaNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartDevice(
    @DocumentId val id: String = "",
    val name: String = "",
    val deviceType: String = "LIGHT",
    val protocol: String = "WIFI",
    val room: String = "Living Room",
    val powerOn: Boolean = false,
    val level: Long = 75L,
    val temperature: Long = 22L,
    val mode: String = "Auto",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutomationRoutine(
    @DocumentId val id: String = "",
    val name: String = "",
    val triggerPhrase: String = "",
    val actionSummary: String = "",
    val targetDeviceType: String = "ALL",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomVoiceResponse(
    @DocumentId val id: String = "",
    val triggerPhrase: String = "",
    val responseText: String = "",
    val language: String = "EN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WeatherSnapshot(
    val temperatureC: Double,
    val conditionLabel: String,
    val windKmh: Double,
    val humidityPercent: Int,
    val locationLabel: String
)

data class NetworkStatus(
    val connected: Boolean,
    val transportLabel: String
)

data class InstalledAppEntry(
    val label: String,
    val packageName: String
)

data class CapturedNotification(
    val id: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMs: Long
)

sealed interface PendingSensitiveAction {
    data class ConfirmPhoneCall(
        val displayTarget: String,
        val phoneNumber: String
    ) : PendingSensitiveAction

    data class ConfirmOpenApp(
        val appLabel: String,
        val packageName: String
    ) : PendingSensitiveAction
}
