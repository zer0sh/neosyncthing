package net.syncthing.android.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import net.syncthing.android.data.SyncthingRepository
import net.syncthing.android.service.PermissionHelper
import net.syncthing.android.service.ServiceState
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.components.AddFolderDialog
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeManager.init(this)
        enableEdgeToEdge()

        setContent {
            NeoSyncthingTheme {
                MainAppContainer()
            }
        }
    }
}

@Composable
fun MainAppContainer() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTab by remember { mutableStateOf(SyncFlowTab.HOME) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var showPermissionsScreen by remember { mutableStateOf(false) }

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

    val repository = remember { SyncthingRepository() }
    val coroutineScope = rememberCoroutineScope()

    val folders by repository.folders.collectAsState()
    val devices by repository.devices.collectAsState()
    val localDeviceId by repository.localDeviceId.collectAsState()
    val pendingDevices by repository.pendingDevices.collectAsState()
    val downloadSpeed by repository.downloadSpeed.collectAsState()
    val uploadSpeed by repository.uploadSpeed.collectAsState()
    val overallProgress by repository.overallProgress.collectAsState()

    val serviceState by SyncthingService.serviceState.collectAsState()
    val isRunning = serviceState == ServiceState.ACTIVE || serviceState == ServiceState.STARTING

    LaunchedEffect(hasStoragePermission, serviceState) {
        if (hasStoragePermission && serviceState == ServiceState.STOPPED) {
            SyncthingService.start(context)
        }
    }

    val speedText = when (serviceState) {
        ServiceState.ACTIVE -> "↓ ${SyncthingRepository.formatSpeed(downloadSpeed)} | ↑ ${SyncthingRepository.formatSpeed(uploadSpeed)}"
        ServiceState.STARTING -> "Iniciando..."
        ServiceState.ERROR -> "Error de conexion"
        ServiceState.STOPPED -> "0 KB/s"
    }

    val displayProgress = if (serviceState == ServiceState.ACTIVE) overallProgress else 0

    if (showPermissionsScreen) {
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
            when (currentTab) {
                SyncFlowTab.HOME -> {
                    HomeScreen(
                        isSyncing = isRunning,
                        progress = displayProgress,
                        speedText = speedText,
                        folders = folders,
                        devices = devices,
                        hasStoragePermission = hasStoragePermission,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestStoragePermission = {
                            storageLauncher.launch(PermissionHelper.createStorageSettingsIntent(context))
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onToggleSync = {
                            if (isRunning) {
                                SyncthingService.stop(context)
                            } else {
                                SyncthingService.start(context)
                            }
                        },
                        onRefresh = {
                            coroutineScope.launch {
                                repository.refreshAll()
                            }
                        },
                        onAddDeviceClick = {
                            currentTab = SyncFlowTab.DEVICES
                        },
                        onThemeSettingsClick = {
                            showThemeDialog = true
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
                        onUpdateFolder = { id, label, path, type, selectedDevices ->
                            coroutineScope.launch {
                                repository.updateFolder(id, label, path, type, selectedDevices)
                            }
                        },
                        onGetFolderDevices = { folderId ->
                            repository.getFolderConfig(folderId).getOrNull()?.devices?.map { it.deviceID } ?: emptyList()
                        }
                    )
                }
                SyncFlowTab.DEVICES -> {
                    DevicesScreen(
                        devices = devices,
                        localDeviceId = localDeviceId,
                        availableFolders = folders,
                        pendingDevices = pendingDevices,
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
                        onDeleteDevice = { device ->
                            coroutineScope.launch {
                                repository.deleteDevice(device.id)
                            }
                        },
                        onAcceptPendingDevice = { deviceId, name ->
                            coroutineScope.launch {
                                repository.acceptPendingDevice(deviceId, name)
                            }
                        },
                        onDismissPendingDevice = { deviceId ->
                            coroutineScope.launch {
                                repository.dismissPendingDevice(deviceId)
                            }
                        }
                    )
                }
                SyncFlowTab.SETTINGS -> {
                    SettingsScreen(
                        onNavigateToPermissions = {
                            showPermissionsScreen = true
                        }
                    )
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
                    onConfirm = { id, label, path, type, selectedDevices ->
                        showAddFolderDialog = false
                        coroutineScope.launch {
                            repository.addFolder(id, label, path, type, selectedDevices)
                        }
                    }
                )
            }
        }
    }
}
}
