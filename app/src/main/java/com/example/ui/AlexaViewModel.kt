package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiBrainContext
import com.example.data.ai.AiBrainService
import com.example.data.ai.AlexaIntent
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPrefsStore
import com.example.data.repository.AlexaRepository
import com.example.domain.model.AiEngineMode
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.AlexaNote
import com.example.domain.model.AlexaReminder
import com.example.domain.model.AlexaTask
import com.example.domain.model.AlexaThemeId
import com.example.domain.model.AssistantStatus
import com.example.domain.model.AutomationRoutine
import com.example.domain.model.CapturedNotification
import com.example.domain.model.ChatMessage
import com.example.domain.model.CustomVoiceResponse
import com.example.domain.model.InstalledAppEntry
import com.example.domain.model.NetworkStatus
import com.example.domain.model.PendingSensitiveAction
import com.example.domain.model.SmartDevice
import com.example.domain.model.UiState
import com.example.domain.model.VoiceGender
import com.example.domain.model.WeatherSnapshot
import com.example.system.AlexaNotificationListenerService
import com.example.system.PhoneControlManager
import com.example.system.VoiceEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private const val TAG = "AlexaViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val networkStatus: NetworkStatus = NetworkStatus(true, "Checking..."),
    val mediaVolumePercent: Int = 60,
    val flashlightOn: Boolean = false,
    val currentTimeDate: String = "",
    val weather: WeatherSnapshot? = null,
    val weatherError: String? = null,
    val notificationAccessGranted: Boolean = false
)

class AlexaViewModel(
    appContext: Context,
    private val repository: AlexaRepository,
    private val prefsStore: UserPrefsStore,
    private val aiBrain: AiBrainService,
    private val currentUserId: String,
    private val userDisplayName: String
) : ViewModel() {

    private val context = appContext.applicationContext
    val phoneControl = PhoneControlManager(context)

    private val _isThinking = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppEntry>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppEntry>> = _installedApps.asStateFlow()

    private val _pendingSensitiveAction = MutableStateFlow<PendingSensitiveAction?>(null)
    val pendingSensitiveAction: StateFlow<PendingSensitiveAction?> = _pendingSensitiveAction.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(false)

    val preferences: StateFlow<UserPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val notifications: StateFlow<List<CapturedNotification>> =
        AlexaNotificationListenerService.notifications

    private fun <T> Flow<List<T>>.asUiState(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to sync $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeMessages(currentUserId).asUiState("messages")

    val tasksState: StateFlow<UiState<List<AlexaTask>>> =
        repository.observeTasks(currentUserId).asUiState("tasks")

    val remindersState: StateFlow<UiState<List<AlexaReminder>>> =
        repository.observeReminders(currentUserId).asUiState("reminders")

    val notesState: StateFlow<UiState<List<AlexaNote>>> =
        repository.observeNotes(currentUserId).asUiState("notes")

    val devicesState: StateFlow<UiState<List<SmartDevice>>> =
        repository.observeDevices(currentUserId).asUiState("smart devices")

    val routinesState: StateFlow<UiState<List<AutomationRoutine>>> =
        repository.observeRoutines(currentUserId).asUiState("routines")

    val customResponsesState: StateFlow<UiState<List<CustomVoiceResponse>>> =
        repository.observeCustomResponses(currentUserId).asUiState("custom responses")

    val voiceEngine = VoiceEngine(
        context = context,
        onRecognizedText = { text, fromWakeWord ->
            handleVoiceTranscript(text, fromWakeWord)
        },
        onSpeechError = { msg ->
            _statusBanner.value = msg
        }
    )

    val assistantStatus: StateFlow<AssistantStatus> = combine(
        voiceEngine.isListening,
        _isThinking,
        voiceEngine.isSpeaking
    ) { listening, thinking, speaking ->
        when {
            thinking -> AssistantStatus.THINKING
            speaking -> AssistantStatus.SPEAKING
            listening -> AssistantStatus.LISTENING
            else -> AssistantStatus.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AssistantStatus.IDLE)

    val audioLevel: StateFlow<Float> = voiceEngine.audioLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript

    init {
        refreshTelemetry()
        refreshWeather()
        refreshInstalledApps()

        viewModelScope.launch {
            preferences.collect { prefs ->
                voiceEngine.updateVoiceProfile(prefs.language, prefs.voiceGender)
                if (_hasAudioPermission.value) {
                    voiceEngine.setWakeWordEnabled(prefs.wakeWordEnabled)
                }
            }
        }
    }

    fun onForegroundChanged(isForeground: Boolean) {
        voiceEngine.setForeground(isForeground)
        if (isForeground) {
            refreshTelemetry()
            if (_hasAudioPermission.value && preferences.value.wakeWordEnabled) {
                voiceEngine.setWakeWordEnabled(true)
            }
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        _hasAudioPermission.value = granted
        if (granted && preferences.value.wakeWordEnabled) {
            voiceEngine.setWakeWordEnabled(true)
        }
    }

    fun refreshTelemetry() {
        val (batPct, charging) = phoneControl.getBatteryInfo()
        val net = phoneControl.getNetworkStatus()
        val vol = phoneControl.getMediaVolumePercent()
        val time = phoneControl.getCurrentTimeAndDate()
        val notifGranted = AlexaNotificationListenerService.isEnabled(context)
        _telemetry.value = _telemetry.value.copy(
            batteryPercent = batPct,
            isCharging = charging,
            networkStatus = net,
            mediaVolumePercent = vol,
            flashlightOn = phoneControl.flashlightOn,
            currentTimeDate = time,
            notificationAccessGranted = notifGranted
        )
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val res = phoneControl.fetchLiveWeather()
            res.onSuccess { snap ->
                _telemetry.value = _telemetry.value.copy(weather = snap, weatherError = null)
            }.onFailure { err ->
                _telemetry.value = _telemetry.value.copy(
                    weatherError = err.localizedMessage ?: "Weather unavailable"
                )
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = phoneControl.getInstalledApps()
        }
    }

    fun personalizedGreeting(): String {
        val prefs = preferences.value
        val name = prefs.preferredTitle.ifBlank { userDisplayName.ifBlank { "Commander" } }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (prefs.language) {
            AlexaLanguage.BN -> {
                val greet = when {
                    hour < 12 -> "সুপ্রভাত"
                    hour < 17 -> "শুভ অপরাহ্ন"
                    else -> "শুভ সন্ধ্যা"
                }
                "$greet, $name। আমি অ্যালেক্সা, আপনার সহায়তার জন্য প্রস্তুত।"
            }
            AlexaLanguage.HI -> {
                val greet = when {
                    hour < 12 -> "सुप्रभात"
                    hour < 17 -> "नमस्कार"
                    else -> "शुभ संध्या"
                }
                "$greet, $name। मैं अलेक्सा हूँ, आपकी सहायता के लिए तैयार।"
            }
            AlexaLanguage.EN -> {
                val greet = when {
                    hour < 12 -> "Good morning"
                    hour < 17 -> "Good afternoon"
                    else -> "Good evening"
                }
                "$greet, $name. Alexa systems online and ready."
            }
        }
    }

    fun startVoiceInput() {
        if (!_hasAudioPermission.value) {
            _statusBanner.value = "Microphone permission is required for voice commands."
            return
        }
        voiceEngine.startListening(fromWakeWord = false)
    }

    fun stopVoiceInput() {
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
    }

    private fun handleVoiceTranscript(transcript: String, fromWakeWord: Boolean) {
        if (fromWakeWord) {
            val lower = transcript.lowercase(Locale.getDefault())
            val wakePrefixes = listOf("hey alexa", "ok alexa", "alexa", "হেই অ্যালেক্সা", "অ্যালেক্সা", "हे अलेक्सा", "अलेक्सा")
            val matchedPrefix = wakePrefixes.firstOrNull { lower.contains(it) }
            if (matchedPrefix == null) {
                if (preferences.value.wakeWordEnabled) {
                    voiceEngine.startListening(fromWakeWord = true)
                }
                return
            }
            val remainder = transcript
                .substringAfter(matchedPrefix, "")
                .trim(' ', ',', '.', '?', '!')
            if (remainder.isBlank()) {
                val ack = when (preferences.value.language) {
                    AlexaLanguage.BN -> "হ্যাঁ, বলুন। আমি শুনছি।"
                    AlexaLanguage.HI -> "जी, बोलिए। मैं सुन रही हूँ।"
                    AlexaLanguage.EN -> "Yes, I am listening."
                }
                voiceEngine.speak(ack, preferences.value.language) {
                    voiceEngine.startListening(fromWakeWord = false)
                }
                return
            }
            sendCommand(remainder, fromVoice = true)
        } else {
            sendCommand(transcript, fromVoice = true)
        }
    }

    fun sendCommand(rawInput: String, fromVoice: Boolean = false) {
        val text = rawInput.trim()
        if (text.isEmpty() || _isThinking.value) return

        viewModelScope.launch {
            _isThinking.value = true
            _statusBanner.value = null
            refreshTelemetry()

            val prefs = preferences.value
            val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
            val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
            val routines = (routinesState.value as? UiState.Success)?.data.orEmpty()
            val customResponses = (customResponsesState.value as? UiState.Success)?.data.orEmpty()

            repository.addMessage(
                role = "USER",
                text = text,
                intentTag = "INPUT",
                language = prefs.language.code
            )

            try {
                val t = _telemetry.value
                val weatherSummary = t.weather?.let {
                    "${it.temperatureC}°C, ${it.conditionLabel}, Humidity ${it.humidityPercent}%, Wind ${it.windKmh} km/h (${it.locationLabel})"
                } ?: "Weather unavailable"

                val brainContext = AiBrainContext(
                    userName = prefs.preferredTitle.ifBlank { userDisplayName },
                    preferredLanguage = prefs.language,
                    batteryPercent = t.batteryPercent,
                    isCharging = t.isCharging,
                    networkLabel = t.networkStatus.transportLabel,
                    weatherSummary = weatherSummary,
                    currentTimeDate = t.currentTimeDate,
                    installedApps = _installedApps.value.map { it.label },
                    smartDevices = devices,
                    routineNames = routines.map { it.name },
                    customResponses = customResponses
                )

                val aiResult = aiBrain.processCommand(
                    userInput = text,
                    history = currentMessages,
                    context = brainContext,
                    engineMode = prefs.aiEngineMode,
                    backendProxyUrl = prefs.backendProxyUrl
                )

                val finalReply = executeIntent(aiResult, devices, routines)

                repository.addMessage(
                    role = "ALEXA",
                    text = finalReply,
                    intentTag = aiResult.intent.name,
                    language = aiResult.responseLanguage.code
                )

                if (prefs.autoSpeakReplies || fromVoice) {
                    voiceEngine.speak(finalReply, aiResult.responseLanguage) {
                        if (prefs.continuousConversation && _hasAudioPermission.value) {
                            voiceEngine.startListening(fromWakeWord = false)
                        } else if (prefs.wakeWordEnabled && _hasAudioPermission.value) {
                            voiceEngine.startListening(fromWakeWord = true)
                        }
                    }
                } else if (prefs.wakeWordEnabled && _hasAudioPermission.value) {
                    voiceEngine.startListening(fromWakeWord = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Brain processing error", e)
                val errorMsg = e.localizedMessage ?: "Unable to reach AI core right now."
                _statusBanner.value = errorMsg
                repository.addMessage(
                    role = "ALEXA",
                    text = "System alert: $errorMsg",
                    intentTag = "ERROR",
                    language = prefs.language.code
                )
            } finally {
                _isThinking.value = false
            }
        }
    }

    private suspend fun executeIntent(
        result: com.example.data.ai.AiBrainResult,
        devices: List<SmartDevice>,
        routines: List<AutomationRoutine>
    ): String {
        val p1 = result.actionParam1.trim()
        val p2 = result.actionParam2.trim()
        return when (result.intent) {
            AlexaIntent.OPEN_APP -> {
                val match = phoneControl.findBestMatchingApp(p1)
                if (match != null) {
                    phoneControl.launchApp(match.packageName).fold(
                        onSuccess = { result.replyText },
                        onFailure = { "Could not open ${match.label}: ${it.localizedMessage}" }
                    )
                } else {
                    "I couldn't find an installed app matching \"$p1\". You can browse all available apps in the Phone Hub."
                }
            }

            AlexaIntent.TOGGLE_FLASHLIGHT -> {
                val target: Boolean? = when (p1.uppercase(Locale.US)) {
                    "ON" -> true
                    "OFF" -> false
                    else -> null
                }
                phoneControl.toggleFlashlight(target).fold(
                    onSuccess = { isOn ->
                        refreshTelemetry()
                        if (isOn) "${result.replyText} (Flashlight ON)" else "${result.replyText} (Flashlight OFF)"
                    },
                    onFailure = { it.localizedMessage ?: "Flashlight unavailable on this hardware." }
                )
            }

            AlexaIntent.SET_ALARM -> {
                phoneControl.setAlarm(p1.ifBlank { "Alexa Alarm" }, p2.ifBlank { "07:00" }).fold(
                    onSuccess = { result.replyText },
                    onFailure = { "Could not open Clock alarm setup: ${it.localizedMessage}" }
                )
            }

            AlexaIntent.SET_TIMER -> {
                phoneControl.setTimer(p1.ifBlank { "Alexa Timer" }, p2.ifBlank { "60" }).fold(
                    onSuccess = { result.replyText },
                    onFailure = { "Could not open timer setup: ${it.localizedMessage}" }
                )
            }

            AlexaIntent.ADJUST_VOLUME -> {
                val pct = phoneControl.adjustVolume(p1, p2)
                refreshTelemetry()
                "${result.replyText} (Media volume: $pct%)"
            }

            AlexaIntent.CHECK_BATTERY -> {
                refreshTelemetry()
                result.replyText
            }

            AlexaIntent.READ_NOTIFICATIONS -> {
                if (!AlexaNotificationListenerService.isEnabled(context)) {
                    "Notification Access is not enabled yet. Please grant Notification Access in the Phone Hub or Settings so I can read your notifications."
                } else {
                    val list = notifications.value.take(5)
                    if (list.isEmpty()) {
                        "You have no new notifications right now."
                    } else {
                        val summary = list.joinToString(" | ") { "${it.appName}: ${it.title} - ${it.text}" }
                        "Here are your latest ${list.size} notifications: $summary"
                    }
                }
            }

            AlexaIntent.MAKE_CALL -> {
                val target = p1.ifBlank { "Phone Dialer" }
                _pendingSensitiveAction.value = PendingSensitiveAction.ConfirmPhoneCall(
                    displayTarget = target,
                    phoneNumber = target
                )
                result.replyText
            }

            AlexaIntent.OPEN_CAMERA -> {
                phoneControl.openCamera().fold(
                    onSuccess = { result.replyText },
                    onFailure = { "Unable to launch camera: ${it.localizedMessage}" }
                )
            }

            AlexaIntent.MUSIC_CONTROL -> {
                val feedback = phoneControl.controlMusicPlayback(p1)
                "${result.replyText} ($feedback)"
            }

            AlexaIntent.OPEN_SETTINGS -> {
                phoneControl.openSettingsPage(p1).fold(
                    onSuccess = { result.replyText },
                    onFailure = { "Unable to open settings: ${it.localizedMessage}" }
                )
            }

            AlexaIntent.CHECK_NETWORK -> {
                refreshTelemetry()
                result.replyText
            }

            AlexaIntent.SMART_HOME_CONTROL -> {
                val match = devices.firstOrNull {
                    it.name.equals(p1, ignoreCase = true) ||
                        it.name.contains(p1, ignoreCase = true) ||
                        it.deviceType.equals(p1, ignoreCase = true)
                }
                if (match == null) {
                    "No smart device matching \"$p1\" is paired yet. Add a Wi-Fi or Matter device in the Smart Home tab first."
                } else {
                    val power = when {
                        p2.equals("OFF", ignoreCase = true) -> false
                        p2.equals("ON", ignoreCase = true) -> true
                        else -> true
                    }
                    val numVal = p2.filter(Char::isDigit).toLongOrNull()
                    val newLevel = if (match.deviceType != "AC" && numVal != null) numVal.coerceIn(0L, 100L) else match.level
                    val newTemp = if (match.deviceType == "AC" && numVal != null) numVal.coerceIn(16L, 32L) else match.temperature
                    repository.updateDeviceState(match.id, power, newLevel, newTemp, match.mode)
                    result.replyText
                }
            }

            AlexaIntent.RUN_ROUTINE -> {
                val routine = routines.firstOrNull {
                    it.name.contains(p1, ignoreCase = true) ||
                        it.triggerPhrase.contains(p1, ignoreCase = true)
                }
                if (routine == null) {
                    "I couldn't find a saved routine matching \"$p1\"."
                } else {
                    executeRoutine(routine, devices)
                    "${result.replyText} (Executed routine: ${routine.name})"
                }
            }

            AlexaIntent.CREATE_TASK -> {
                val title = p1.ifBlank { "New Alexa Task" }
                repository.addTask(title, p2.ifBlank { "MEDIUM" })
                result.replyText
            }

            AlexaIntent.CREATE_REMINDER -> {
                val title = p1.ifBlank { "Daily Reminder" }
                repository.addReminder(title, p2.ifBlank { "09:00 AM" })
                result.replyText
            }

            AlexaIntent.CREATE_NOTE -> {
                val title = p1.ifBlank { "Voice Note" }
                val body = p2.ifBlank { title }
                repository.addNote(title, body)
                result.replyText
            }

            AlexaIntent.GET_WEATHER -> {
                refreshWeather()
                result.replyText
            }

            AlexaIntent.WEB_SEARCH -> {
                phoneControl.openWebSearch(p1.ifBlank { result.replyText })
                result.replyText
            }

            else -> result.replyText
        }
    }

    fun confirmSensitiveAction() {
        val action = _pendingSensitiveAction.value ?: return
        _pendingSensitiveAction.value = null
        when (action) {
            is PendingSensitiveAction.ConfirmPhoneCall -> {
                phoneControl.launchDialer(action.phoneNumber).onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Unable to open phone dialer"
                }
            }
            is PendingSensitiveAction.ConfirmOpenApp -> {
                phoneControl.launchApp(action.packageName).onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Unable to launch app"
                }
            }
        }
    }

    fun dismissSensitiveAction() {
        _pendingSensitiveAction.value = null
    }

    // Direct UI actions
    fun toggleFlashlightDirect() {
        phoneControl.toggleFlashlight().onSuccess {
            refreshTelemetry()
        }.onFailure {
            _statusBanner.value = it.localizedMessage ?: "Flashlight unavailable"
        }
    }

    fun setVolumeDirect(percent: Int) {
        phoneControl.setMediaVolumePercent(percent)
        refreshTelemetry()
    }

    fun controlMusicDirect(cmd: String) {
        val msg = phoneControl.controlMusicPlayback(cmd)
        _statusBanner.value = msg
    }

    fun speakMessageAloud(text: String, languageCode: String) {
        voiceEngine.speak(text, AlexaLanguage.fromCode(languageCode))
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    // Preferences updates
    fun setTheme(themeId: AlexaThemeId) = viewModelScope.launch { prefsStore.setTheme(themeId) }
    fun setLanguage(lang: AlexaLanguage) = viewModelScope.launch { prefsStore.setLanguage(lang) }
    fun setVoiceGender(gender: VoiceGender) = viewModelScope.launch { prefsStore.setVoiceGender(gender) }
    fun setAiEngineMode(mode: AiEngineMode) = viewModelScope.launch { prefsStore.setAiEngineMode(mode) }
    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setWakeWordEnabled(enabled) }
    fun setContinuousConversation(enabled: Boolean) = viewModelScope.launch { prefsStore.setContinuousConversation(enabled) }
    fun setAutoSpeakReplies(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoSpeakReplies(enabled) }
    fun setPreferredTitle(title: String) = viewModelScope.launch { prefsStore.setPreferredTitle(title) }
    fun setBackendProxyUrl(url: String) = viewModelScope.launch { prefsStore.setBackendProxyUrl(url) }

    // Firestore CRUD wrappers
    fun addTask(title: String, priority: String) = viewModelScope.launch {
        repository.addTask(title, priority).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun toggleTask(task: AlexaTask) = viewModelScope.launch {
        repository.toggleTask(task.id, !task.completed).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun deleteTask(id: String) = viewModelScope.launch {
        repository.deleteTask(id).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun addReminder(title: String, timeLabel: String) = viewModelScope.launch {
        repository.addReminder(title, timeLabel).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun toggleReminder(rem: AlexaReminder) = viewModelScope.launch {
        repository.toggleReminder(rem.id, !rem.active).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun deleteReminder(id: String) = viewModelScope.launch {
        repository.deleteReminder(id).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun addNote(title: String, content: String) = viewModelScope.launch {
        repository.addNote(title, content).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun deleteNote(id: String) = viewModelScope.launch {
        repository.deleteNote(id).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun addSmartDevice(name: String, type: String, protocol: String, room: String) = viewModelScope.launch {
        repository.addDevice(name, type, protocol, room).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun updateSmartDevice(
        device: SmartDevice,
        powerOn: Boolean = device.powerOn,
        level: Long = device.level,
        temperature: Long = device.temperature,
        mode: String = device.mode
    ) = viewModelScope.launch {
        repository.updateDeviceState(device.id, powerOn, level, temperature, mode)
            .onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun deleteSmartDevice(id: String) = viewModelScope.launch {
        repository.deleteDevice(id).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun addRoutine(name: String, triggerPhrase: String, actionSummary: String, targetType: String) =
        viewModelScope.launch {
            repository.addRoutine(name, triggerPhrase, actionSummary, targetType)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }

    fun runRoutineNow(routine: AutomationRoutine) = viewModelScope.launch {
        val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
        executeRoutine(routine, devices)
        _statusBanner.value = "Executed routine: ${routine.name}"
        if (preferences.value.autoSpeakReplies) {
            voiceEngine.speak("Routine ${routine.name} executed.", preferences.value.language)
        }
    }

    private suspend fun executeRoutine(routine: AutomationRoutine, devices: List<SmartDevice>) {
        val targets = if (routine.targetDeviceType == "ALL") {
            devices
        } else {
            devices.filter { it.deviceType == routine.targetDeviceType }
        }
        val turnOff = routine.actionSummary.contains("off", ignoreCase = true) ||
            routine.name.contains("night", ignoreCase = true) ||
            routine.name.contains("sleep", ignoreCase = true)
        targets.forEach { dev ->
            repository.updateDeviceState(
                deviceId = dev.id,
                powerOn = !turnOff,
                level = dev.level,
                temperature = dev.temperature,
                mode = dev.mode
            )
        }
    }

    fun toggleRoutine(routine: AutomationRoutine) = viewModelScope.launch {
        repository.toggleRoutine(routine.id, !routine.active)
            .onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun deleteRoutine(id: String) = viewModelScope.launch {
        repository.deleteRoutine(id).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun addCustomResponse(trigger: String, response: String, lang: String) = viewModelScope.launch {
        repository.addCustomResponse(trigger, response, lang)
            .onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun deleteCustomResponse(id: String) = viewModelScope.launch {
        repository.deleteCustomResponse(id).onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun clearChatHistory() = viewModelScope.launch {
        val msgs = (messagesState.value as? UiState.Success)?.data.orEmpty()
        repository.clearMessages(msgs.map { it.id })
            .onFailure { _statusBanner.value = it.localizedMessage }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
