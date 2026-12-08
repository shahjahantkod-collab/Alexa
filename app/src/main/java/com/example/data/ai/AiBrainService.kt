package com.example.data.ai

import android.util.Log
import com.example.domain.model.AiEngineMode
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.ChatMessage
import com.example.domain.model.CustomVoiceResponse
import com.example.domain.model.SmartDevice
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiBrainService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

enum class AlexaIntent {
    CHAT,
    TRANSLATE,
    SUMMARIZE,
    CALCULATE,
    OPEN_APP,
    TOGGLE_FLASHLIGHT,
    SET_ALARM,
    SET_TIMER,
    ADJUST_VOLUME,
    CHECK_BATTERY,
    READ_NOTIFICATIONS,
    MAKE_CALL,
    OPEN_CAMERA,
    MUSIC_CONTROL,
    OPEN_SETTINGS,
    CHECK_NETWORK,
    SMART_HOME_CONTROL,
    RUN_ROUTINE,
    CREATE_TASK,
    CREATE_REMINDER,
    CREATE_NOTE,
    GET_WEATHER,
    GET_TIME_DATE,
    WEB_SEARCH,
    UNSUPPORTED;

    companion object {
        fun fromRaw(raw: String?): AlexaIntent =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHAT
    }
}

data class AiBrainContext(
    val userName: String,
    val preferredLanguage: AlexaLanguage,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkLabel: String,
    val weatherSummary: String,
    val currentTimeDate: String,
    val installedApps: List<String>,
    val smartDevices: List<SmartDevice>,
    val routineNames: List<String>,
    val customResponses: List<CustomVoiceResponse>
)

data class AiBrainResult(
    val replyText: String,
    val intent: AlexaIntent,
    val actionParam1: String,
    val actionParam2: String,
    val responseLanguage: AlexaLanguage
)

class AiBrainService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .build()
    }

    private val intentSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(
                description = "Natural, helpful, JARVIS-style yet warm spoken reply in the user's language (English, Bangla, or Hindi)."
            ),
            "intent" to Schema.enumeration(
                values = AlexaIntent.entries.map { it.name },
                description = "Recognized primary intent for the user command."
            ),
            "actionParam1" to Schema.string(
                description = "Primary parameter: app name, device name, phone number/contact, setting name (wifi/bluetooth/sound/display/general), math/search query, task/reminder/note title, or routine name."
            ),
            "actionParam2" to Schema.string(
                description = "Secondary parameter: ON/OFF, volume level 0-100, alarm HH:MM, timer seconds, music PLAY/PAUSE/NEXT/PREV, temperature number, or note content."
            ),
            "responseLanguage" to Schema.enumeration(
                values = listOf("EN", "BN", "HI"),
                description = "Language code of replyText: EN for English, BN for Bangla, HI for Hindi."
            )
        ),
        optionalProperties = listOf("actionParam1", "actionParam2")
    )

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are ALEXA, a next-generation, futuristic AI voice assistant inspired by JARVIS from Iron Man, with a sleek, polite, intelligent personality.
            You fluently understand and respond in Bangla (বাংলা), English, and Hindi (हिन्दी).
            Match the language the user speaks/writes in, or honor the user's selected preferred language when unclear.
            Keep voice replies crisp, natural, and conversational (1-4 sentences unless the user asks for a detailed explanation, summary, or learning breakdown).
            Analyze the user's intent accurately and output structured JSON matching the schema:
            - CHAT: general knowledge, conversation, learning, coding, advice.
            - TRANSLATE: user asks to translate text between languages; provide the clear translation in replyText.
            - SUMMARIZE: user asks to summarize provided text or conversation.
            - CALCULATE: math/unit/physics calculations; give the step and exact answer.
            - OPEN_APP: user asks to open an installed app; put best matching app name in actionParam1.
            - TOGGLE_FLASHLIGHT: turn flashlight/torch on or off; actionParam1 = "ON" or "OFF" or "TOGGLE".
            - SET_ALARM: set an alarm; actionParam1 = title, actionParam2 = "HH:MM" 24-hour format (e.g. "07:30").
            - SET_TIMER: set a countdown timer; actionParam1 = label, actionParam2 = duration in seconds (integer string e.g. "300").
            - ADJUST_VOLUME: change media volume; actionParam1 = "UP" / "DOWN" / "MUTE" / "SET", actionParam2 = level 0-100 if SET.
            - CHECK_BATTERY: report battery percentage and charging status from context.
            - READ_NOTIFICATIONS: read recent captured notifications aloud.
            - MAKE_CALL: user wants to call a number or contact; put contact/number in actionParam1. Always note in replyText that confirmation is required before dialing.
            - OPEN_CAMERA: open device camera.
            - MUSIC_CONTROL: actionParam1 = "PLAY_PAUSE", "NEXT", "PREVIOUS", or "STOP".
            - OPEN_SETTINGS: actionParam1 = "WIFI", "BLUETOOTH", "DISPLAY", "SOUND", "BATTERY", or "GENERAL".
            - CHECK_NETWORK: report internet connectivity status from context.
            - SMART_HOME_CONTROL: control a smart light, plug, fan, AC, or TV from the provided smartDevices list. Put device name (or type like LIGHT/FAN/AC/TV/PLUG) in actionParam1, and "ON", "OFF", or numeric level/temp in actionParam2.
            - RUN_ROUTINE: run a smart home automation routine matching routineNames; put routine name in actionParam1.
            - CREATE_TASK: add a task; actionParam1 = task title, actionParam2 = "LOW"/"MEDIUM"/"HIGH".
            - CREATE_REMINDER: add a daily reminder; actionParam1 = reminder title, actionParam2 = time label (e.g. "08:00 AM").
            - CREATE_NOTE: save a voice note; actionParam1 = short note title, actionParam2 = note body.
            - GET_WEATHER: report weather from context.
            - GET_TIME_DATE: report current time and date from context.
            - WEB_SEARCH: open web search for actionParam1 query.
            - UNSUPPORTED: if the user requests a hardware or system action Android restricts (such as directly toggling mobile data, airplane mode, rebooting device, or silent uninstall), politely explain why Android restricts it and offer the closest supported alternative.
            """.trimIndent()
        )
    }

    private fun brainConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = intentSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = brainConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = brainConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun processCommand(
        userInput: String,
        history: List<ChatMessage>,
        context: AiBrainContext,
        engineMode: AiEngineMode,
        backendProxyUrl: String
    ): AiBrainResult {
        val normalized = userInput.trim().lowercase()
        val matchedCustom = context.customResponses.firstOrNull { custom ->
            val trigger = custom.triggerPhrase.trim().lowercase()
            trigger.isNotEmpty() && (normalized == trigger || normalized.contains(trigger))
        }
        if (matchedCustom != null) {
            return AiBrainResult(
                replyText = matchedCustom.responseText,
                intent = AlexaIntent.CHAT,
                actionParam1 = "",
                actionParam2 = "",
                responseLanguage = AlexaLanguage.fromCode(matchedCustom.language)
            )
        }

        val contextBlock = buildContextSummary(context)

        return if (engineMode == AiEngineMode.OPENAI_CHATGPT) {
            processWithSecureProxy(
                userInput = userInput,
                history = history,
                contextBlock = contextBlock,
                defaultLanguage = context.preferredLanguage,
                proxyUrl = backendProxyUrl
            )
        } else {
            processWithFirebaseAi(userInput, history, contextBlock, context.preferredLanguage)
        }
    }

    private fun buildContextSummary(ctx: AiBrainContext): String {
        val devicesText = if (ctx.smartDevices.isEmpty()) {
            "None configured yet"
        } else {
            ctx.smartDevices.joinToString("; ") {
                "${it.name} (${it.deviceType}/${it.protocol}, room=${it.room}, power=${if (it.powerOn) "ON" else "OFF"}, level=${it.level}%, temp=${it.temperature}C)"
            }
        }
        val appsSample = ctx.installedApps.take(25).joinToString(", ").ifBlank { "Unavailable" }
        val routinesText = ctx.routineNames.joinToString(", ").ifBlank { "None" }
        return """
            [LIVE DEVICE & ENVIRONMENT CONTEXT]
            User Name: ${ctx.userName.ifBlank { "Commander" }}
            Preferred Language: ${ctx.preferredLanguage.label} (${ctx.preferredLanguage.code})
            Current Time & Date: ${ctx.currentTimeDate}
            Battery: ${ctx.batteryPercent}% (${if (ctx.isCharging) "Charging" else "Discharging"})
            Internet: ${ctx.networkLabel}
            Weather: ${ctx.weatherSummary}
            Installed Apps Sample: $appsSample
            Smart Home Devices: $devicesText
            Saved Automation Routines: $routinesText
        """.trimIndent()
    }

    private suspend fun processWithFirebaseAi(
        userInput: String,
        history: List<ChatMessage>,
        contextBlock: String,
        defaultLanguage: AlexaLanguage
    ): AiBrainResult {
        val recentHistory = history.takeLast(10).map { msg ->
            val role = if (msg.role == "USER") "user" else "model"
            content(role) { text(msg.text) }
        }

        val prompt = "$contextBlock\n\nUser Command: $userInput"
        val jsonString = runWithFallback { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI core returned an empty response.")
        }
        return parseAiJson(jsonString, defaultLanguage)
    }

    private suspend fun processWithSecureProxy(
        userInput: String,
        history: List<ChatMessage>,
        contextBlock: String,
        defaultLanguage: AlexaLanguage,
        proxyUrl: String
    ): AiBrainResult {
        val cleanUrl = proxyUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            throw IllegalStateException(
                "ChatGPT Secure Proxy URL is not set. Deploy the Firebase Function in functions/ and paste its https:// URL in Settings, or switch to Alexa Neural Core."
            )
        }

        val idToken = Firebase.auth.currentUser
            ?.getIdToken(false)
            ?.await()
            ?.token
            ?: throw IllegalStateException("Google Sign-In session required for backend proxy.")

        return withContext(Dispatchers.IO) {
            val historyArray = JSONArray().apply {
                history.takeLast(10).forEach { msg ->
                    put(JSONObject().apply {
                        put("role", if (msg.role == "USER") "user" else "assistant")
                        put("content", msg.text)
                    })
                }
            }

            val payload = JSONObject().apply {
                put("userInput", userInput)
                put("contextBlock", contextBlock)
                put("preferredLanguage", defaultLanguage.code)
                put("history", historyArray)
            }.toString()

            val request = Request.Builder()
                .url(cleanUrl)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Proxy error (${response.code}): ${bodyStr.take(240)}")
                }
                parseAiJson(bodyStr, defaultLanguage)
            }
        }
    }

    private fun parseAiJson(rawJson: String, defaultLanguage: AlexaLanguage): AiBrainResult {
        val json = JSONObject(rawJson)
        val reply = json.optString("replyText").ifBlank {
            "I processed your request, Commander."
        }
        val intent = AlexaIntent.fromRaw(json.optString("intent"))
        val p1 = json.optString("actionParam1", "")
        val p2 = json.optString("actionParam2", "")
        val lang = AlexaLanguage.fromCode(json.optString("responseLanguage", defaultLanguage.code))
        return AiBrainResult(
            replyText = reply,
            intent = intent,
            actionParam1 = p1,
            actionParam2 = p2,
            responseLanguage = lang
        )
    }
}
