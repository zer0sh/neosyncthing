package net.syncthing.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import net.syncthing.android.service.ServiceState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import net.syncthing.android.BuildConfig
import net.syncthing.android.R
import net.syncthing.android.service.SyncthingRunner
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.components.DeviceCardCompact
import net.syncthing.android.ui.components.EngineAlertBanner
import net.syncthing.android.ui.components.FolderCardCompact
import net.syncthing.android.ui.components.HeroStatusCard
import net.syncthing.android.ui.components.LogViewerDialog
import net.syncthing.android.ui.components.PermissionCard
import net.syncthing.android.ui.components.SettingsDialog
import net.syncthing.android.ui.components.StatsSummaryCard
import java.io.File
import net.syncthing.android.ui.models.DeviceType
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.models.UiGlobalStats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isSyncing: Boolean = true,
    isTransitioning: Boolean = false,
    progress: Int = 0,
    speedText: String = "0 B/s",
    folders: List<UiFolder> = emptyList(),
    devices: List<UiDevice> = emptyList(),
    stats: UiGlobalStats = UiGlobalStats(),
    hasStoragePermission: Boolean = true,
    hasNotificationPermission: Boolean = true,
    httpPort: Int = 8384,
    onRequestStoragePermission: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onToggleSync: () -> Unit = {},
    onTogglePauseFolder: (UiFolder) -> Unit = {},
    onTogglePauseDevice: (UiDevice) -> Unit = {},
    onNavigateToDevices: () -> Unit = {},
    onNavigateToFolders: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onThemeSettingsClick: () -> Unit = {},
    onOpenActivity: () -> Unit = {},
    onFolderClick: (UiFolder) -> Unit = {}
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var webUiCredentials by remember { mutableStateOf<net.syncthing.android.data.GuiCredentials.Credentials?>(null) }
    val runner = remember { SyncthingRunner(context) }
    var currentPort by remember { mutableStateOf(httpPort) }
    LaunchedEffect(httpPort) { currentPort = httpPort }

    val sharedPrefs = remember { context.getSharedPreferences("neosyncthing_prefs", android.content.Context.MODE_PRIVATE) }
    var showGlobalStats by remember { mutableStateOf(sharedPrefs.getBoolean("perf_global_stats", true)) }

    LaunchedEffect(Unit) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "perf_global_stats") {
                showGlobalStats = prefs.getBoolean("perf_global_stats", true)
            }
        }
        sharedPrefs.registerOnSharedPreferenceChangeListener(listener)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.action_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.widthIn(min = 220.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.action_open_web_ui),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                val credentials = net.syncthing.android.data.GuiCredentials.load(context)
                                if (credentials != null) {
                                    webUiCredentials = credentials
                                } else {
                                    openWebUi(context, currentPort)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.activity_title),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenActivity()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.home_menu_event_log),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                showLogDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.action_theme),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onThemeSettingsClick()
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        val currentServiceState by SyncthingService.serviceState.collectAsState()
                        val isServiceActive = currentServiceState == ServiceState.ACTIVE || currentServiceState == ServiceState.STARTING
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isServiceActive) {
                                        stringResource(R.string.home_menu_stop_service)
                                    } else {
                                        stringResource(R.string.home_menu_start_service)
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isServiceActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isServiceActive) Icons.Default.PowerSettingsNew else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isServiceActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                if (isServiceActive) {
                                    SyncthingService.stop(context)
                                    Toast.makeText(context, context.getString(R.string.home_toast_service_stopped), Toast.LENGTH_SHORT).show()
                                } else {
                                    SyncthingService.start(context)
                                    Toast.makeText(context, context.getString(R.string.home_toast_service_starting), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "engine_alert_banner") {
                val serviceState by SyncthingService.serviceState.collectAsState()
                val lastErrorMessage by SyncthingService.lastErrorMessage.collectAsState()
                EngineAlertBanner(
                    serviceState = serviceState,
                    errorMessage = lastErrorMessage,
                    onStartService = { SyncthingService.start(context) },
                    onDiagnosticsClick = { showLogDialog = true }
                )
            }

            if (!hasStoragePermission) {
                item(key = "perm_storage") {
                    PermissionCard(
                        title = stringResource(R.string.perm_storage_title),
                        description = stringResource(R.string.perm_storage_desc),
                        buttonText = stringResource(R.string.perm_storage_button),
                        onGrantClick = onRequestStoragePermission
                    )
                }
            }

            if (!hasNotificationPermission) {
                item(key = "perm_notifications") {
                    PermissionCard(
                        title = stringResource(R.string.home_perm_notifications_title),
                        description = stringResource(R.string.home_perm_notifications_desc),
                        buttonText = stringResource(R.string.perm_storage_button),
                        onGrantClick = onRequestNotificationPermission
                    )
                }
            }

            // Seccion: Estado Global
            item(key = "section_global_status") {
                Column {
                    Text(
                        text = stringResource(R.string.global_status_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    HeroStatusCard(
                        isSyncing = isSyncing,
                        progressPercentage = progress,
                        transferSpeed = speedText,
                        onToggleSync = onToggleSync,
                        isTransitioning = isTransitioning,
                        folders = folders
                    )
                }
            }

            // Seccion: Resumen de Estadisticas (configurable en Perfiles de Rendimiento)
            if (showGlobalStats) {
                item(key = "section_global_stats") {
                    StatsSummaryCard(
                        stats = stats,
                        onDevicesClick = onNavigateToDevices,
                        onFoldersClick = onNavigateToFolders
                    )
                }
            }

            // Seccion: Mis Carpetas
            item(key = "section_folders_header") {
                Text(
                    text = stringResource(R.string.section_my_folders),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            if (folders.isEmpty()) {
                item(key = "empty_folders_home") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.folder_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.folder_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = folders,
                    key = { it.id }
                ) { folder ->
                    FolderCardCompact(
                        folder = folder,
                        onPauseResumeClick = { onTogglePauseFolder(folder) },
                        onCardClick = { onFolderClick(folder) }
                    )
                }
            }

            // Seccion: Dispositivos Conectados
            item(key = "section_devices_header") {
                Text(
                    text = stringResource(R.string.section_connected_devices),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            // El dispositivo local se excluye del listado del inicio
            val displayDevices = devices.filter { !it.isLocal }

            if (displayDevices.isEmpty()) {
                item(key = "devices_empty_state") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.device_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.home_devices_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = displayDevices,
                    key = { it.id }
                ) { device ->
                    DeviceCardCompact(
                        device = device,
                        onPauseResumeClick = { onTogglePauseDevice(device) }
                    )
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentPort = currentPort,
            onSavePort = { newPort ->
                runner.setPort(newPort)
                currentPort = newPort
                Toast.makeText(context, context.getString(R.string.home_toast_port_updated, newPort), Toast.LENGTH_SHORT).show()
                SyncthingService.restart(context)
            },
            onRestartDaemon = {
                Toast.makeText(context, context.getString(R.string.home_toast_restarting), Toast.LENGTH_SHORT).show()
                SyncthingService.restart(context)
            },
            onDismissRequest = { showSettingsDialog = false }
        )
    }

    if (showLogDialog) {
        LogViewerDialog(
            onDismissRequest = { showLogDialog = false }
        )
    }

    webUiCredentials?.let { credentials ->
        net.syncthing.android.ui.components.WebUiCredentialsDialog(
            credentials = credentials,
            onOpen = {
                webUiCredentials = null
                openWebUi(context, currentPort)
            },
            onDismissRequest = { webUiCredentials = null }
        )
    }
}

private fun openWebUi(context: android.content.Context, port: Int) {
    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("http://127.0.0.1:$port")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(browserIntent)
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.web_ui_not_available), Toast.LENGTH_SHORT).show()
    }
}
