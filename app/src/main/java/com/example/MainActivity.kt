package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiBrainService
import com.example.data.firebase.configureAppCheck
import com.example.data.preferences.UserPrefsStore
import com.example.data.repository.AlexaRepository
import com.example.domain.model.PendingSensitiveAction
import com.example.ui.AlexaViewModel
import com.example.ui.components.HolographicBackground
import com.example.ui.components.ThemePickerSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PhoneAndToolsScreen
import com.example.ui.screens.ProductivityScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SmartHomeScreen
import com.example.ui.theme.AlexaTheme
import com.example.ui.theme.LocalAlexaHoloColors
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val prefsStore = remember { UserPrefsStore(applicationContext) }
            val prefs by prefsStore.preferences.collectAsStateWithLifecycle(
                initialValue = com.example.data.preferences.UserPreferences()
            )
            val rootScope = rememberCoroutineScope()

            AlexaTheme(themeId = prefs.themeId) {
                val activeHolo = LocalAlexaHoloColors.current
                val view = androidx.compose.ui.platform.LocalView.current
                androidx.compose.runtime.SideEffect {
                    val window = (view.context as? android.app.Activity)?.window
                    if (window != null) {
                        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = activeHolo.isLight
                        controller.isAppearanceLightNavigationBars = activeHolo.isLight
                    }
                }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        currentTheme = prefs.themeId,
                        onSelectTheme = { themeId ->
                            rootScope.launch { prefsStore.setTheme(themeId) }
                        },
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    val uid = user.uid
                    val displayName = user.displayName ?: user.email?.substringBefore("@").orEmpty()
                    key(uid) {
                        val alexaViewModel: AlexaViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    AlexaViewModel(
                                        appContext = app,
                                        repository = AlexaRepository(db),
                                        prefsStore = prefsStore,
                                        aiBrain = AiBrainService(),
                                        currentUserId = uid,
                                        userDisplayName = displayName
                                    )
                                }
                            }
                        )
                        AlexaMainApp(viewModel = alexaViewModel)
                    }
                }
            }
        }
    }
}

private enum class AlexaTab(val label: String, val icon: ImageVector) {
    CORE("Core", Icons.Default.AutoAwesome),
    CHAT("Chat", Icons.AutoMirrored.Filled.Chat),
    PHONE("Phone", Icons.Default.PhoneAndroid),
    HOME("Home", Icons.Default.Home),
    MEMORY("Memory", Icons.Default.Checklist)
}

@Composable
private fun AlexaMainApp(viewModel: AlexaViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val holo = LocalAlexaHoloColors.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val status by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val routinesState by viewModel.routinesState.collectAsStateWithLifecycle()
    val customResponsesState by viewModel.customResponsesState.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingSensitive by viewModel.pendingSensitiveAction.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        viewModel.onAudioPermissionResult(micGranted)
        if (results[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            viewModel.refreshWeather()
        }
    }

    LaunchedEffect(Unit) {
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val locGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        viewModel.onAudioPermissionResult(micGranted)
        val missing = buildList {
            if (!micGranted) add(Manifest.permission.RECORD_AUDIO)
            if (!locGranted) add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    HolographicBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = holo.bgElevated.copy(alpha = 0.94f),
                            contentColor = holo.primaryGlow
                        ) {
                            AlexaTab.entries.forEachIndexed { idx, tab ->
                                NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = holo.primaryGlow,
                                        selectedTextColor = holo.primaryGlow,
                                        indicatorColor = holo.primaryGlow.copy(alpha = 0.18f),
                                        unselectedIconColor = holo.textMuted,
                                        unselectedTextColor = holo.textMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = holo.bgElevated.copy(alpha = 0.92f),
                            contentColor = holo.primaryGlow
                        ) {
                            AlexaTab.entries.forEachIndexed { idx, tab ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = holo.primaryGlow,
                                        selectedTextColor = holo.primaryGlow,
                                        indicatorColor = holo.primaryGlow.copy(alpha = 0.18f),
                                        unselectedIconColor = holo.textMuted,
                                        unselectedTextColor = holo.textMuted
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (AlexaTab.entries[selectedTab]) {
                            AlexaTab.CORE -> DashboardScreen(
                                viewModel = viewModel,
                                prefs = prefs,
                                status = status,
                                audioLevel = audioLevel,
                                partialTranscript = partialTranscript,
                                telemetry = telemetry,
                                messagesState = messagesState,
                                statusBanner = statusBanner,
                                onOpenThemePicker = { showThemePicker = true },
                                onOpenSettings = { showSettings = true },
                                onOpenChatTab = { selectedTab = AlexaTab.CHAT.ordinal }
                            )
                            AlexaTab.CHAT -> ChatHistoryScreen(
                                viewModel = viewModel,
                                prefs = prefs,
                                status = status,
                                messagesState = messagesState
                            )
                            AlexaTab.PHONE -> PhoneAndToolsScreen(
                                viewModel = viewModel,
                                telemetry = telemetry,
                                installedApps = installedApps,
                                notifications = notifications
                            )
                            AlexaTab.HOME -> SmartHomeScreen(
                                viewModel = viewModel,
                                devicesState = devicesState,
                                routinesState = routinesState
                            )
                            AlexaTab.MEMORY -> ProductivityScreen(
                                viewModel = viewModel,
                                tasksState = tasksState,
                                remindersState = remindersState,
                                notesState = notesState,
                                customResponsesState = customResponsesState
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemePicker) {
        ThemePickerSheet(
            currentTheme = prefs.themeId,
            onSelectTheme = { viewModel.setTheme(it) },
            onDismiss = { showThemePicker = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            viewModel = viewModel,
            prefs = prefs,
            notificationAccessGranted = telemetry.notificationAccessGranted,
            onOpenThemeStudio = {
                showSettings = false
                showThemePicker = true
            },
            onDismiss = { showSettings = false }
        )
    }

    pendingSensitive?.let { action ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSensitiveAction() },
            title = { Text("Confirm Sensitive Action") },
            text = {
                when (action) {
                    is PendingSensitiveAction.ConfirmPhoneCall ->
                        Text("Alexa is ready to open the Phone Dialer for \"${action.displayTarget}\". Proceed?")
                    is PendingSensitiveAction.ConfirmOpenApp ->
                        Text("Launch ${action.appLabel}?")
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmSensitiveAction() },
                    modifier = Modifier.testTag("confirm_sensitive_action_button")
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissSensitiveAction() }) {
                    Text("Cancel")
                }
            }
        )
    }
}
