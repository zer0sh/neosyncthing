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
import android.widget.Toast
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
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
import net.syncthing.android.BuildConfig
import net.syncthing.android.R
import net.syncthing.android.service.SyncthingRunner
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.components.DeviceCardCompact
import net.syncthing.android.ui.components.FolderCardCompact
import net.syncthing.android.ui.components.HeroStatusCard
import net.syncthing.android.ui.components.LogViewerDialog
import net.syncthing.android.ui.components.PermissionCard
import net.syncthing.android.ui.components.SettingsDialog
import java.io.File
import net.syncthing.android.ui.models.DeviceType
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder

// Instancias estaticas para evitar reasignacion de memoria en cada recomposicion
private val SAMPLE_FOLDERS = listOf(
    UiFolder(
        id = "f1",
        name = "Documentos de Trabajo",
        path = "/storage/emulated/0/Trabajo",
        status = FolderSyncStatus.SYNCED,
        progress = 84,
        sharedWith = "Laptop-HP, Movil-Mama",
        size = "4.2 GB"
    ),
    UiFolder(
        id = "f2",
        name = "Fotos de Camara",
        path = "/storage/emulated/0/DCIM/Camera",
        status = FolderSyncStatus.SYNCING,
        progress = 25,
        speedText = "Subiendo 1.2 MB/s",
        sharedWith = "Servidor-NAS",
        size = "12.8 GB"
    )
)

private val SAMPLE_DEVICES = listOf(
    UiDevice(
        id = "d1",
        name = "Laptop-HP",
        type = DeviceType.LAPTOP,
        isLocal = true,
        isOnline = true,
        ipAddress = "192.168.1.15",
        lastSyncText = "Hace un momento"
    ),
    UiDevice(
        id = "d2",
        name = "Servidor-NAS",
        type = DeviceType.SERVER,
        isOnline = true,
        statusText = "Sincronizando 92%",
        ipAddress = "192.168.1.50",
        lastSyncText = "Hace 5 minutos"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isSyncing: Boolean = true,
    progress: Int = 84,
    speedText: String = "1.2 MB/s",
    folders: List<UiFolder> = emptyList(),
    devices: List<UiDevice> = emptyList(),
    hasStoragePermission: Boolean = true,
    hasNotificationPermission: Boolean = true,
    onRequestStoragePermission: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onToggleSync: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onAddDeviceClick: () -> Unit = {},
    onThemeSettingsClick: () -> Unit = {},
    onFolderClick: (UiFolder) -> Unit = {}
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    val runner = remember { SyncthingRunner(context) }
    var currentPort by remember { mutableStateOf(runner.getPort()) }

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
                                    text = "Configuración",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                currentPort = runner.getPort()
                                showSettingsDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Registro de eventos",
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
                                    text = "Personalización",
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
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Apagar servicio",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                SyncthingService.stop(context)
                                Toast.makeText(context, "Servicio de Syncthing apagado", Toast.LENGTH_SHORT).show()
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
                        title = "Notification Permission",
                        description = "NeoSyncthing needs a foreground notification to keep sync alive and avoid system sleep.",
                        buttonText = "Grant Permission",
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
                        onToggleSync = onToggleSync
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

            val displayDevices = if (devices.isNotEmpty()) devices else SAMPLE_DEVICES

            items(
                items = displayDevices,
                key = { it.id }
            ) { device ->
                DeviceCardCompact(
                    device = device,
                    showAddButton = !device.isLocal,
                    onAddClick = onAddDeviceClick
                )
            }

            item(key = "version_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NeoSyncthing v${BuildConfig.VERSION_NAME}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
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
                Toast.makeText(context, "Puerto actualizado a $newPort. Reiniciando...", Toast.LENGTH_SHORT).show()
                SyncthingService.restart(context)
            },
            onRestartDaemon = {
                Toast.makeText(context, "Reiniciando Syncthing...", Toast.LENGTH_SHORT).show()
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
}
