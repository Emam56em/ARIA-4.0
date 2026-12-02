package com.example

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AriaDatabase
import com.example.data.local.AriaPreferencesStore
import com.example.data.local.LocalAriaPrefs
import com.example.data.repository.AriaRepository
import com.example.firebase.configureAppCheck
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CameraVisionScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.AriaTheme
import com.example.ui.viewmodel.AriaViewModel
import com.example.voice.AriaVoiceManager
import com.example.voice.AriaWakeWordService

private const val ROUTE_HOME = "home"
private const val ROUTE_VISION = "vision"
private const val ROUTE_WEATHER = "weather"
private const val ROUTE_TOOLS = "tools"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_MEMORY = "memory"
private const val ROUTE_SETTINGS = "settings"

private data class AriaNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase AI operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefsStore = remember { AriaPreferencesStore(context.applicationContext) }
            val localPrefs by prefsStore.prefsFlow.collectAsStateWithLifecycle(
                initialValue = LocalAriaPrefs()
            )
            val useDarkTheme = localPrefs.darkThemeOverride ?: true

            AriaTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AriaAppShell(prefsStore = prefsStore)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            configureAppCheck(this, intent)
        }
    }
}

@Composable
private fun AriaAppShell(prefsStore: AriaPreferencesStore) {
    val context = LocalContext.current
    val wakeTriggered = remember {
        (context as? MainActivity)?.intent?.getBooleanExtra(
            AriaWakeWordService.EXTRA_WAKE_WORD_DETECTED,
            false
        ) == true
    }
    val viewModel: AriaViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val roomDb = AriaDatabase.getInstance(app)
                val repository = AriaRepository(
                    localDb = roomDb,
                    prefsStore = prefsStore,
                    appContext = app.applicationContext
                )
                val voiceManager = AriaVoiceManager(app)
                AriaViewModel(
                    repository = repository,
                    prefsStore = prefsStore,
                    voiceManager = voiceManager
                )
            }
        }
    )

    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val chatUiState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val voiceUiState by viewModel.voiceUiState.collectAsStateWithLifecycle()
    val memoryActionMessage by viewModel.memoryActionMessage.collectAsStateWithLifecycle()
    val visionResult by viewModel.visionResult.collectAsStateWithLifecycle()
    val isAnalyzingVision by viewModel.isAnalyzingVision.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val weatherLoading by viewModel.weatherLoading.collectAsStateWithLifecycle()
    val weatherError by viewModel.weatherError.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    LaunchedEffect(wakeTriggered) {
        if (wakeTriggered) {
            viewModel.startVoiceListening()
            (context as? MainActivity)?.intent?.removeExtra(AriaWakeWordService.EXTRA_WAKE_WORD_DETECTED)
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        capturedBitmap = bitmap
        viewModel.clearVisionResult()
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceListening()
    }
    fun startVoiceAssistant() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) viewModel.startVoiceListening()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun launchWakeWordService() {
        val serviceIntent = Intent(context, AriaWakeWordService::class.java)
            .setAction(AriaWakeWordService.ACTION_START)
        ContextCompat.startForegroundService(context, serviceIntent)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchWakeWordService()
        else Toast.makeText(context, "Allow notifications so you can see and stop Hello Aria.", Toast.LENGTH_LONG).show()
    }
    fun requestWakeWordNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchWakeWordService()
        }
    }
    val wakeWordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) requestWakeWordNotificationPermission()
    }
    fun startWakeWordMonitor() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) requestWakeWordNotificationPermission()
        else wakeWordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val navItems = remember {
        listOf(
            AriaNavItem(
                route = ROUTE_HOME,
                labelRes = R.string.nav_home,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home_tab"
            ),
            AriaNavItem(
                route = ROUTE_CHAT,
                labelRes = R.string.nav_chat,
                selectedIcon = Icons.Rounded.ChatBubble,
                unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                testTag = "nav_chat_tab"
            ),
            AriaNavItem(
                route = ROUTE_MEMORY,
                labelRes = R.string.nav_memory,
                selectedIcon = Icons.Rounded.Psychology,
                unselectedIcon = Icons.Outlined.Psychology,
                testTag = "nav_memory_tab"
            ),
            AriaNavItem(
                route = ROUTE_SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings_tab"
            )
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = if (wakeTriggered) ROUTE_CHAT else ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        DashboardScreen(
                            onOpenChat = { navigateTo(ROUTE_CHAT) },
                            onOpenMemory = { navigateTo(ROUTE_MEMORY) },
                            onOpenSettings = { navigateTo(ROUTE_SETTINGS) },
                            onStartVoice = ::startVoiceAssistant,
                            onOpenCamera = { navigateTo(ROUTE_VISION) },
                            onOpenPhoneSettings = {
                                context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS))
                            },
                            onOpenWeather = { navigateTo(ROUTE_WEATHER) },
                            onOpenTools = { navigateTo(ROUTE_TOOLS) },
                            onStartWakeWord = ::startWakeWordMonitor
                        )
                    }

                    composable(ROUTE_VISION) {
                        CameraVisionScreen(
                            isAnalyzing = isAnalyzingVision,
                            result = visionResult,
                            capturedBitmap = capturedBitmap,
                            onCapture = { cameraLauncher.launch(null) },
                            onAnalyze = viewModel::analyzeImage,
                            onClear = {
                                viewModel.clearVisionResult()
                                capturedBitmap = null
                            }
                        )
                    }

                    composable(ROUTE_TOOLS) {
                        ToolsScreen(
                            onCalculator = {
                                val calculator = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)
                                if (calculator.resolveActivity(context.packageManager) != null) context.startActivity(calculator)
                                else Toast.makeText(context, "No calculator app is installed.", Toast.LENGTH_SHORT).show()
                            },
                            onMaps = {
                                val maps = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=nearby places"))
                                if (maps.resolveActivity(context.packageManager) != null) context.startActivity(maps)
                                else Toast.makeText(context, "No maps app is available.", Toast.LENGTH_SHORT).show()
                            },
                            onCameraVision = { navigateTo(ROUTE_VISION) },
                            onPhoneSettings = { context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS)) },
                            onChat = { navigateTo(ROUTE_CHAT) },
                            onMemory = { navigateTo(ROUTE_MEMORY) }
                        )
                    }

                    composable(ROUTE_WEATHER) {
                        WeatherScreen(
                            weather = weather,
                            isLoading = weatherLoading,
                            error = weatherError,
                            onSearch = viewModel::loadWeather
                        )
                    }

                    composable(ROUTE_CHAT) {
                        ChatScreen(
                            profile = profile,
                            messagesState = messagesState,
                            chatUiState = chatUiState,
                            voiceUiState = voiceUiState,
                            onInputChanged = viewModel::onInputTextChanged,
                            onSendClicked = { viewModel.sendMessage() },
                            onQuickPromptClicked = { prompt ->
                                viewModel.sendMessage(overrideText = prompt)
                            },
                            onRetryClicked = viewModel::retryLastFailedMessage,
                            onDismissError = viewModel::dismissError,
                            onStartListening = viewModel::startVoiceListening,
                            onStopListening = viewModel::stopVoiceListening,
                            onCancelListening = viewModel::cancelVoiceListening,
                            onToggleVoiceLocale = viewModel::toggleVoiceLocale,
                            onDismissVoiceError = viewModel::dismissVoiceError,
                            onSpeakMessage = viewModel::speakMessage,
                            onCycleLanguageMode = viewModel::setLanguageMode
                        )
                    }

                    composable(ROUTE_MEMORY) {
                        MemoryScreen(
                            memoriesState = memoriesState,
                            actionMessage = memoryActionMessage,
                            onDismissActionMessage = viewModel::dismissMemoryActionMessage,
                            onAddMemory = viewModel::addMemory,
                            onUpdateMemory = viewModel::updateMemory,
                            onTogglePin = viewModel::toggleMemoryPin,
                            onDeleteMemory = viewModel::deleteMemory
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            profile = profile,
                            localPrefs = localPrefs,
                            statusBanner = chatUiState.statusBanner,
                            onDismissStatusBanner = viewModel::clearStatusBanner,
                            onSaveProfile = viewModel::updateSettings,
                            onVoiceAutoSendChanged = viewModel::setVoiceAutoSend,
                            onThemeOverrideChanged = viewModel::setThemeOverride,
                            onClearChatHistory = viewModel::clearChatHistory
                        )
                    }
                }
            }
        }
    }
}
