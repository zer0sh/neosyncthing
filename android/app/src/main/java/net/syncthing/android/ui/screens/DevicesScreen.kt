package net.syncthing.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.R
import net.syncthing.android.ui.components.DeviceCardFull
import net.syncthing.android.ui.models.DeviceType
import net.syncthing.android.ui.models.UiDevice

private val SAMPLE_DEVICES_FULL = listOf(
    UiDevice(
        id = "d1",
        name = "Laptop-HP",
        type = DeviceType.LAPTOP,
        isLocal = true,
        isOnline = true,
        ipAddress = "192.168.1.15",
        lastSyncText = "Ultima sincronizacion: Hace un momento"
    ),
    UiDevice(
        id = "d2",
        name = "Servidor-NAS",
        type = DeviceType.SERVER,
        isOnline = true,
        statusText = "Sincronizando (92%)",
        ipAddress = "192.168.1.50",
        lastSyncText = "Ultima sincronizacion: Hace 5 minutos",
        sharedFoldersCount = 3
    ),
    UiDevice(
        id = "d3",
        name = "Movil-Mama",
        type = DeviceType.PHONE,
        isOnline = false,
        ipAddress = "",
        lastSyncText = "Ultimo visto: Ayer a las 18:30",
        sharedFoldersCount = 1
    ),
    UiDevice(
        id = "d4",
        name = "Tablet-Trabajo",
        type = DeviceType.TABLET,
        isOnline = true,
        statusText = "Sincronizado",
        ipAddress = "",
        lastSyncText = "Ultima sincronizacion: Hace 1 hora",
        sharedFoldersCount = 2
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    devices: List<UiDevice> = emptyList(),
    onAddDeviceClick: () -> Unit = {}
) {
    val displayDevices = if (devices.isNotEmpty()) devices else SAMPLE_DEVICES_FULL

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.tab_devices),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    FilledIconButton(
                        onClick = onAddDeviceClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.action_pair_device),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.action_options),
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "top_spacer") {
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(
                items = displayDevices,
                key = { it.id }
            ) { device ->
                DeviceCardFull(device = device)
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
