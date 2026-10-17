package net.syncthing.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.ui.components.DeviceCardCompact
import net.syncthing.android.ui.components.FolderCardCompact
import net.syncthing.android.ui.components.HeroStatusCard
import net.syncthing.android.ui.components.PermissionCard
import net.syncthing.android.ui.models.DeviceType
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.theme.SyncSurface
import net.syncthing.android.ui.theme.SyncTextPrimary
import net.syncthing.android.ui.theme.SyncTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isSyncing: Boolean = true,
    progress: Int = 84,
    speedText: String = "1.2 MB/s",
    hasStoragePermission: Boolean = true,
    hasNotificationPermission: Boolean = true,
    onRequestStoragePermission: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onToggleSync: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onAddDeviceClick: () -> Unit = {},
    onThemeSettingsClick: () -> Unit = {}
) {
    // Carpetas de muestra alineadas con el mockup
    val sampleFolders = listOf(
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

    // Dispositivos de muestra alineados con el mockup
    val sampleDevices = listOf(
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "NeoSyncthing",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onThemeSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Cambiar tema",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opciones",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                item {
                    PermissionCard(
                        title = "Acceso a Almacenamiento Requerido",
                        description = "Para que NeoSyncthing pueda sincronizar carpetas en tu almacenamiento interno (fotos, documentos, descargas), es necesario conceder el permiso de acceso total a archivos.",
                        buttonText = "Configurar permiso",
                        onGrantClick = onRequestStoragePermission
                    )
                }
            }

            if (!hasNotificationPermission) {
                item {
                    PermissionCard(
                        title = "Permiso de Notificaciones",
                        description = "NeoSyncthing necesita mostrar una notificacion en primer plano para mantener la sincronizacion continua y evitar que el sistema detenga el servicio.",
                        buttonText = "Permitir notificaciones",
                        onGrantClick = onRequestNotificationPermission
                    )
                }
            }

            // Seccion: Estado Global
            item {
                Column {
                    Text(
                        text = "Estado Global",
                        color = SyncTextPrimary,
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
            item {
                Text(
                    text = "Mis Carpetas",
                    color = SyncTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            items(sampleFolders) { folder ->
                FolderCardCompact(folder = folder)
            }

            // Seccion: Dispositivos Conectados
            item {
                Text(
                    text = "Dispositivos Conectados",
                    color = SyncTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            item {
                DeviceCardCompact(device = sampleDevices[0])
            }

            item {
                DeviceCardCompact(
                    device = sampleDevices[1],
                    showAddButton = true,
                    onAddClick = onAddDeviceClick
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NeoSyncthing v${net.syncthing.android.BuildConfig.VERSION_NAME}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }
    }
}
