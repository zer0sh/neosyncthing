package net.syncthing.android.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import net.syncthing.android.R
import net.syncthing.android.data.SyncthingRepository
import net.syncthing.android.service.PermissionHelper
import net.syncthing.android.service.ServiceState
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.service.SyncthingRunner
import net.syncthing.android.ui.components.AddFolderDialog
import net.syncthing.android.ui.components.EngineAlertBanner
import net.syncthing.android.ui.components.SyncFlowNavBar
import net.syncthing.android.ui.components.SyncFlowTab
import net.syncthing.android.ui.components.ThemeSettingsDialog
import androidx.activity.compose.BackHandler
import net.syncthing.android.ui.screens.DevicesScreen
import net.syncthing.android.ui.screens.FoldersScreen
import net.syncthing.android.ui.screens.HomeScreen
import net.syncthing.android.ui.screens.PermissionsScreen
import net.syncthing.android.ui.screens.SettingsScreen
import net.syncthing.android.ui.theme.NeoSyncthingTheme
import net.syncthing.android.ui.theme.ThemeManager
import net.syncthing.android.ui.theme.isDark

private val LIGHT_NAV_SCRIM = android.graphics.Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
private val DARK_NAV_SCRIM = android.graphics.Color.argb(0x80, 0x1B, 0x1B, 0x1B)

class MainActivity : ComponentActivity() {
    private var initialTab by mutableStateOf<SyncFlowTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeManager.init(this)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val appTheme by ThemeManager.currentTheme.collectAsState()
            val darkTheme = appTheme.isDark(isSystemInDarkTheme())
            // Iconos de las barras del sistema segun el tema efectivo (OLED es oscuro aunque el sistema sea claro)
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_NAV_SCRIM, DARK_NAV_SCRIM) { darkTheme }
                )
                onDispose {}
            }
            NeoSyncthingTheme {
                MainAppContainer(
                    initialTab = initialTab,
                    initialPairDeviceId = pendingPairDeviceId,
                    initialPairDeviceName = pendingPairDeviceName,
                    onClearInitialPair = {
                        pendingPairDeviceId = null
                        pendingPairDeviceName = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private var pendingPairDeviceId by mutableStateOf<String?>(null)
    private var pendingPairDeviceName by mutableStateOf<String?>(null)

    private fun handleIntent(intent: Intent?) {
        val extraTab = intent?.getStringExtra("extra_tab")
        if (extraTab == "devices") {
            initialTab = SyncFlowTab.DEVICES
        } else if (extraTab == "folders") {
            initialTab = SyncFlowTab.FOLDERS
        }

        // Manejo de Deep Link al escanear QR con cualquier camara o app de QR
        val dataUri = intent?.data
        if (dataUri != null) {
            val scheme = dataUri.scheme?.lowercase()
            val host = dataUri.host?.lowercase()
            val path = dataUri.path ?: ""

            val isHttpPair = (scheme == "https" || scheme == "http") && (
                ((host == "syncthing.net" || host?.contains("syncthing") == true) && path.startsWith("/pair")) ||
                (host == "zer0sh.github.io" && path.contains("/pair"))
            )
            val isCustomPair = (scheme == "syncthing" || scheme == "neosyncthing") && (host == "pair" || path.startsWith("/pair"))

            if (isHttpPair || isCustomPair) {
                val devId = dataUri.getQueryParameter("id") ?: ""
                val devName = dataUri.getQueryParameter("name") ?: ""
                if (devId.isNotBlank()) {
                    pendingPairDeviceId = devId
                    pendingPairDeviceName = devName
                    initialTab = SyncFlowTab.DEVICES
                }
            }
        }
    }
}

@Composable
fun MainAppContainer(
    initialTab: SyncFlowTab? = null,
    initialPairDeviceId: String? = null,
    initialPairDeviceName: String? = null,
    onClearInitialPair: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTab by remember { mutableStateOf(initialTab ?: SyncFlowTab.HOME) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var showPermissionsScreen by remember { mutableStateOf(false) }
    var showActivityScreen by remember { mutableStateOf(false) }

    val sharedPrefs = remember { context.getSharedPreferences("neosyncthing_prefs", android.content.Context.MODE_PRIVATE) }
    var showOnboarding by remember {
        mutableStateOf(!sharedPrefs.getBoolean("onboarding_completed", false))
    }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            currentTab = initialTab
        }
    }

    var hasStoragePermission by remember {
        mutableStateOf(PermissionHelper.hasStoragePermission(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(PermissionHelper.hasNotificationPermission(context))
    }

    // Actualizar estado de permisos al volver a la aplicacion
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasStoragePermission = PermissionHelper.hasStoragePermission(context)
                hasNotificationPermission = PermissionHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasStoragePermission = PermissionHelper.hasStoragePermission(context)
    }

    val repository = remember { net.syncthing.android.SyncthingApp.instance.repository }
    val coroutineScope = rememberCoroutineScope()

    val folders by repository.folders.collectAsState()
    val devices by repository.devices.collectAsState()
    val localDeviceId by repository.localDeviceId.collectAsState()
    val localDeviceName by repository.localDeviceName.collectAsState()
    val pendingDevices by repository.pendingDevices.collectAsState()
    val pendingFolders by repository.pendingFolders.collectAsState()
    val ignoredFolders by repository.ignoredFolders.collectAsState()
    val downloadSpeed by repository.downloadSpeed.collectAsState()
    val uploadSpeed by repository.uploadSpeed.collectAsState()
    val overallProgress by repository.overallProgress.collectAsState()
    val globalStats by repository.globalStats.collectAsState()
    val activity by repository.activity.collectAsState()
    val folderLabels by repository.folderLabels.collectAsState()

    val serviceState by SyncthingService.serviceState.collectAsState()
    val lastErrorMessage by SyncthingService.lastErrorMessage.collectAsState()
    val activePort by SyncthingService.activePort.collectAsState()
    val isRunning = serviceState == ServiceState.ACTIVE || serviceState == ServiceState.STARTING
    val isTransitioning = serviceState == ServiceState.STARTING || serviceState == ServiceState.STOPPING

    val fallbackPort = remember { SyncthingRunner(context).getPort() }
    val actualPort = activePort ?: fallbackPort

    LaunchedEffect(hasStoragePermission, showOnboarding) {
        if (!showOnboarding && hasStoragePermission && serviceState == ServiceState.STOPPED) {
            SyncthingService.start(context)
        }
    }

    val speedText = when (serviceState) {
        ServiceState.ACTIVE -> "↓ ${SyncthingRepository.formatSpeed(downloadSpeed)} | ↑ ${SyncthingRepository.formatSpeed(uploadSpeed)}"
        ServiceState.STARTING -> stringResource(R.string.action_starting)
        ServiceState.STOPPING -> stringResource(R.string.action_stopping)
        ServiceState.ERROR -> stringResource(R.string.main_connection_error)
        ServiceState.STOPPED -> "0 KB/s"
    }

    val displayProgress = if (serviceState == ServiceState.ACTIVE) overallProgress else 0

    var animationsEnabled by remember {
        mutableStateOf(sharedPrefs.getBoolean("perf_animations", true))
    }

    DisposableEffect(lifecycleOwner) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "perf_animations" || key == "perf_preset") {
                animationsEnabled = prefs.getBoolean("perf_animations", true)
            }
        }
        sharedPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            sharedPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    if (showOnboarding) {
        net.syncthing.android.ui.screens.OnboardingScreen(
            initialDeviceName = localDeviceName,
            onCompleteOnboarding = { name, preset ->
                val finalName = name.trim().ifBlank {
                    android.os.Build.MODEL ?: "Android"
                }
                sharedPrefs.edit()
                    .putBoolean("onboarding_completed", true)
                    .putString("perf_preset", preset)
                    .putString(net.syncthing.android.data.SyncthingRepository.PREF_DEVICE_NAME, finalName)
                    .apply()

                when (preset) {
                    "survival" -> {
                        sharedPrefs.edit()
                            .putBoolean("perf_fs_watcher", false)
                            .putBoolean("perf_local_announce", false)
                            .putBoolean("perf_live_history", false)
                            .putBoolean("perf_global_stats", false)
                            .putBoolean("perf_animations", false)
                            .apply()
                        animationsEnabled = false
                    }
                    "balanced" -> {
                        sharedPrefs.edit()
                            .putBoolean("perf_fs_watcher", true)
                            .putBoolean("perf_local_announce", true)
                            .putBoolean("perf_live_history", false)
                            .putBoolean("perf_global_stats", true)
                            .putBoolean("perf_animations", true)
                            .apply()
                        animationsEnabled = true
                    }
                    "titan" -> {
                        sharedPrefs.edit()
                            .putBoolean("perf_fs_watcher", true)
                            .putBoolean("perf_local_announce", true)
                            .putBoolean("perf_live_history", true)
                            .putBoolean("perf_global_stats", true)
                            .putBoolean("perf_animations", true)
                            .apply()
                        animationsEnabled = true
                    }
                }

                coroutineScope.launch {
                    repository.setDesiredDeviceName(finalName)
                    repository.applyPerformancePrefs()
                }

                showOnboarding = false
                hasStoragePermission = PermissionHelper.hasStoragePermission(context)
                hasNotificationPermission = PermissionHelper.hasNotificationPermission(context)
                if (hasStoragePermission) {
                    SyncthingService.start(context)
                }
            }
        )
    } else if (showActivityScreen) {
        BackHandler {
            showActivityScreen = false
        }
        net.syncthing.android.ui.screens.ActivityScreen(
            entries = activity,
            folderLabels = folderLabels,
            onClear = { repository.clearActivity() },
            onBackClick = { showActivityScreen = false }
        )
    } else if (showPermissionsScreen) {
        BackHandler {
            showPermissionsScreen = false
        }
        PermissionsScreen(
            onBackClick = { showPermissionsScreen = false }
        )
    } else {
        Scaffold(
        bottomBar = {
            SyncFlowNavBar(
                selectedTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    if (animationsEnabled) {
                        val forward = targetState.ordinal > initialState.ordinal
                        (
                            fadeIn(animationSpec = tween(durationMillis = 130)) +
                            slideInHorizontally(animationSpec = tween(durationMillis = 130)) { width ->
                                if (forward) (width * 0.05f).toInt() else (-width * 0.05f).toInt()
                            }
                        ).togetherWith(
                            fadeOut(animationSpec = tween(durationMillis = 80))
                        )
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                label = "NavigationTransition",
                modifier = Modifier.fillMaxSize()
            ) { targetTab ->
                when (targetTab) {
                    SyncFlowTab.HOME -> {
                    HomeScreen(
                        isSyncing = serviceState == ServiceState.ACTIVE || serviceState == ServiceState.STOPPING,
                        isTransitioning = isTransitioning,
                        progress = displayProgress,
                        speedText = speedText,
                        folders = folders,
                        devices = devices,
                        stats = globalStats,
                        hasStoragePermission = hasStoragePermission,
                        hasNotificationPermission = hasNotificationPermission,
                        httpPort = actualPort,
                        onRequestStoragePermission = {
                            storageLauncher.launch(PermissionHelper.createStorageSettingsIntent(context))
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onToggleSync = {
                            if (isTransitioning) return@HomeScreen
                            if (serviceState == ServiceState.ACTIVE) {
                                SyncthingService.stop(context)
                            } else if (serviceState == ServiceState.STOPPED || serviceState == ServiceState.ERROR) {
                                SyncthingService.start(context)
                            }
                        },
                        onTogglePauseFolder = { folder ->
                            coroutineScope.launch {
                                repository.togglePauseFolder(folder.id, folder.status)
                            }
                        },
                        onTogglePauseDevice = { device ->
                            coroutineScope.launch {
                                repository.togglePauseDevice(device.id, device.isPaused)
                            }
                        },
                        onNavigateToDevices = {
                            currentTab = SyncFlowTab.DEVICES
                        },
                        onNavigateToFolders = {
                            currentTab = SyncFlowTab.FOLDERS
                        },
                        onRefresh = {
                            coroutineScope.launch {
                                repository.refreshAll()
                            }
                        },
                        onThemeSettingsClick = {
                            showThemeDialog = true
                        },
                        onOpenActivity = {
                            showActivityScreen = true
                        },
                        onFolderClick = { folder ->
                            net.syncthing.android.ui.util.FileOpener.openFolder(context, folder.path)
                        }
                    )
                }
                SyncFlowTab.FOLDERS -> {
                    FoldersScreen(
                        folders = folders,
                        availableDevices = devices,
                        pendingFolders = pendingFolders,
                        onAddFolderClick = {
                            showAddFolderDialog = true
                        },
                        onScanFolder = { folderId ->
                            coroutineScope.launch {
                                repository.scanFolder(folderId)
                            }
                        },
                        onTogglePauseFolder = { folderId, status ->
                            coroutineScope.launch {
                                repository.togglePauseFolder(folderId, status)
                            }
                        },
                        onDeleteFolder = { folderId ->
                            coroutineScope.launch {
                                repository.deleteFolder(folderId)
                            }
                        },
                        onUpdateFolder = { id, label, path, type, selectedDevices, versioningType ->
                            coroutineScope.launch {
                                repository.updateFolder(id, label, path, type, selectedDevices, versioningType)
                            }
                        },
                        onGetFolderConfig = { folderId ->
                            repository.getFolderConfig(folderId).getOrNull()
                        },
                        onGetFolderConflicts = { folderPath, folderId ->
                            repository.getFolderConflicts(folderPath, folderId)
                        },
                        onDeleteFolderConflict = { folderId, file ->
                            repository.deleteConflictFile(folderId, file)
                        },
                        onAcceptPendingFolder = { folderId, label, offeredBy ->
                            coroutineScope.launch {
                                repository.acceptPendingFolder(folderId, label, offeredBy = offeredBy)
                            }
                        },
                        onDismissPendingFolder = { folderId ->
                            coroutineScope.launch {
                                val offeredBy = pendingFolders[folderId]?.offeredBy ?: ""
                                repository.ignorePendingFolderPermanently(folderId, offeredBy)
                            }
                        },
                        resolvePendingFolderPath = { folderId, label ->
                            repository.resolvePendingFolderPath(folderId, label)
                        },
                        onRefresh = {
                            repository.rescanAllFolders()
                        },
                        onGetFolderIgnores = { folderId ->
                            repository.getFolderIgnores(folderId)
                        },
                        onSaveFolderIgnores = { folderId, ignores ->
                            val success = repository.setFolderIgnores(folderId, ignores)
                            if (success) {
                                Toast.makeText(context, context.getString(R.string.main_ignore_rules_saved), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, context.getString(R.string.main_ignore_rules_save_failed), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onGetFolderTrashItems = { folderPath, folderId ->
                            repository.getFolderTrashItems(folderPath, folderId)
                        },
                        onRestoreFolderTrashItem = { folderPath, folderId, item ->
                            repository.restoreTrashItem(folderPath, folderId, item)
                        },
                        onDeleteFolderTrashItem = { item ->
                            repository.deleteTrashItem(item)
                        },
                        onEmptyFolderTrash = { folderPath, folderId ->
                            repository.emptyFolderTrash(folderPath, folderId)
                        },
                        onGetFolderNeedFiles = { folderId ->
                            repository.getFolderNeedFiles(folderId)
                        }
                    )
                }
                SyncFlowTab.DEVICES -> {
                    DevicesScreen(
                        devices = devices,
                        localDeviceId = localDeviceId,
                        localDeviceName = localDeviceName,
                        availableFolders = folders,
                        pendingDevices = pendingDevices,
                        initialPairDeviceId = initialPairDeviceId,
                        initialPairDeviceName = initialPairDeviceName,
                        onClearInitialPair = onClearInitialPair,
                        onScanNearbyDevices = { repository.getNearbyDevices() },
                        onPairDevice = { id, name, addresses, folderIds ->
                            coroutineScope.launch {
                                repository.addDevice(id, name, folderIds, addresses)
                            }
                        },
                        onTogglePauseDevice = { device ->
                            coroutineScope.launch {
                                repository.togglePauseDevice(device.id, device.isPaused)
                            }
                        },
                        onUpdateDevice = { device, newName, autoAccept ->
                            coroutineScope.launch {
                                repository.updateDevice(device.id, newName, autoAccept)
                            }
                        },
                        onDeleteDevice = { device ->
                            coroutineScope.launch {
                                repository.deleteDevice(device.id)
                            }
                        },
                        onAcceptPendingDevice = { deviceId, name, autoAccept ->
                            coroutineScope.launch {
                                repository.acceptPendingDevice(deviceId, name, autoAcceptFolders = autoAccept)
                            }
                        },
                        onDismissPendingDevice = { deviceId ->
                            coroutineScope.launch {
                                repository.dismissPendingDevice(deviceId)
                            }
                        },
                        onRefresh = {
                            repository.refreshAll()
                        }
                    )
                }
                SyncFlowTab.SETTINGS -> {
                    SettingsScreen(
                        localDeviceName = localDeviceName,
                        ignoredFolders = ignoredFolders,
                        onUpdateDeviceName = { newName ->
                            coroutineScope.launch {
                                val res = repository.updateLocalDeviceName(newName)
                                if (res.isSuccess) {
                                    Toast.makeText(context, context.getString(R.string.main_device_name_updated, newName), Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, context.getString(R.string.main_error_with_message, res.exceptionOrNull()?.message.toString()), Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onUnignoreFolder = { deviceId, folderId ->
                            coroutineScope.launch {
                                val res = repository.unignoreFolder(deviceId, folderId)
                                if (res.isSuccess) {
                                    Toast.makeText(context, context.getString(R.string.main_folder_restored, folderId), Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, context.getString(R.string.main_folder_restore_failed, res.exceptionOrNull()?.message.toString()), Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onLoadDaemonOptions = {
                            repository.getDaemonOptions().getOrNull()
                        },
                        onSaveDaemonOptions = { options ->
                            repository.updateDaemonOptions(options).isSuccess
                        },
                        onPerformancePrefsChanged = {
                            coroutineScope.launch { repository.applyPerformancePrefs() }
                        },
                        onNavigateToPermissions = {
                            showPermissionsScreen = true
                        }
                    )
                }
            }
        }

            if (showThemeDialog) {
                ThemeSettingsDialog(
                    onDismiss = { showThemeDialog = false }
                )
            }

            if (showAddFolderDialog) {
                AddFolderDialog(
                    availableDevices = devices,
                    onDismissRequest = { showAddFolderDialog = false },
                    onConfirm = { id, label, path, type, selectedDevices, versioningType ->
                        showAddFolderDialog = false
                        coroutineScope.launch {
                            repository.addFolder(id, label, path, type, selectedDevices, versioningType)
                        }
                    }
                )
            }
        }
    }
}
}
