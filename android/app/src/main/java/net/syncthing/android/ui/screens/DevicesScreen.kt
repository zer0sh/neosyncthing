package net.syncthing.android.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import net.syncthing.android.R
import net.syncthing.android.data.models.PendingDevice
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.components.DeviceCardFull
import net.syncthing.android.ui.components.EditDeviceDialog
import net.syncthing.android.ui.components.EngineAlertBanner
import net.syncthing.android.ui.components.LogViewerDialog
import net.syncthing.android.ui.components.PairDeviceDialog
import net.syncthing.android.ui.components.PendingDeviceCard
import net.syncthing.android.ui.components.PendingDeviceInvitationDialog
import net.syncthing.android.ui.components.ShowDeviceQrDialog
import net.syncthing.android.ui.components.ThisDeviceCard
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import net.syncthing.android.data.models.NearbyDevice
import net.syncthing.android.ui.components.NearbyDevicesDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    devices: List<UiDevice> = emptyList(),
    localDeviceId: String = "",
    localDeviceName: String = "",
    availableFolders: List<UiFolder> = emptyList(),
    pendingDevices: Map<String, PendingDevice> = emptyMap(),
    initialPairDeviceId: String? = null,
    initialPairDeviceName: String? = null,
    onClearInitialPair: () -> Unit = {},
    onScanNearbyDevices: suspend () -> List<NearbyDevice> = { emptyList() },
    onPairDevice: (id: String, name: String, addresses: List<String>, folderIds: List<String>) -> Unit = { _, _, _, _ -> },
    onTogglePauseDevice: (device: UiDevice) -> Unit = {},
    onUpdateDevice: (device: UiDevice, newName: String, autoAcceptFolders: Boolean) -> Unit = { _, _, _ -> },
    onDeleteDevice: (device: UiDevice) -> Unit = {},
    onAcceptPendingDevice: (deviceId: String, name: String, autoAcceptFolders: Boolean) -> Unit = { _, _, _ -> },
    onDismissPendingDevice: (deviceId: String) -> Unit = {},
    onRefresh: suspend () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val pullRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    var showPairDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showNearbyDialog by remember { mutableStateOf(false) }
    var isScanningNearby by remember { mutableStateOf(false) }
    var nearbyDevicesList by remember { mutableStateOf<List<NearbyDevice>>(emptyList()) }
    var selectedNearbyDeviceId by remember { mutableStateOf<String?>(null) }
    var deviceToDelete by remember { mutableStateOf<UiDevice?>(null) }
    var deviceToEdit by remember { mutableStateOf<UiDevice?>(null) }
    var pendingDeviceToReview by remember { mutableStateOf<String?>(null) }

    // Separate local device and remote devices
    val thisDevice = devices.firstOrNull { it.isLocal || (localDeviceId.isNotEmpty() && it.id == localDeviceId) }
    val remoteDevices = devices.filter { !it.isLocal && it.id != localDeviceId }

    val effectiveLocalId = localDeviceId.ifEmpty { thisDevice?.id ?: "" }
    val effectiveLocalName = thisDevice?.name?.takeIf { it.isNotBlank() && !it.equals("localhost", ignoreCase = true) }
        ?: localDeviceName.takeIf { it.isNotBlank() && !it.equals("localhost", ignoreCase = true) }
        ?: (android.os.Build.MODEL ?: "Android")

    val cleanLocalId = remember(effectiveLocalId) {
        effectiveLocalId.replace("-", "").replace(" ", "").trim().uppercase()
    }

    LaunchedEffect(initialPairDeviceId) {
        if (!initialPairDeviceId.isNullOrBlank()) {
            val cleanIncoming = initialPairDeviceId.replace("-", "").replace(" ", "").trim().uppercase()
            if (cleanLocalId.isNotEmpty() && cleanIncoming == cleanLocalId) {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.error_self_qr_scanned),
                    android.widget.Toast.LENGTH_LONG
                ).show()
                onClearInitialPair()
            } else {
                showPairDialog = true
            }
        }
    }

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
                    IconButton(
                        onClick = {
                            showNearbyDialog = true
                            coroutineScope.launch {
                                isScanningNearby = true
                                nearbyDevicesList = onScanNearbyDevices()
                                isScanningNearby = false
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiFind,
                            contentDescription = stringResource(R.string.devices_nearby_title),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPairDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.action_pair)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            state = pullRefreshState,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    try {
                        val minDelay = launch { delay(750) }
                        onRefresh()
                        minDelay.join()
                    } finally {
                        isRefreshing = false
                    }
                }
            },
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .zIndex(2f),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            item(key = "top_spacer") {
                Spacer(modifier = Modifier.height(4.dp))
            }

            item(key = "engine_alert_banner") {
                val serviceState by SyncthingService.serviceState.collectAsState()
                val lastErrorMessage by SyncthingService.lastErrorMessage.collectAsState()
                EngineAlertBanner(
                    serviceState = serviceState,
                    errorMessage = lastErrorMessage,
                    onStartService = { SyncthingService.start(context) },
                    onDiagnosticsClick = {}
                )
            }

            if (pendingDevices.isNotEmpty()) {
                item(key = "pending_devices_section") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        pendingDevices.forEach { (devId, pending) ->
                            PendingDeviceCard(
                                deviceId = devId,
                                pending = pending,
                                onAccept = { pendingDeviceToReview = devId },
                                onDismiss = { onDismissPendingDevice(devId) }
                            )
                        }
                    }
                }
            }

            // Hero Card: This Device
            item(key = "this_device_card") {
                ThisDeviceCard(
                    deviceName = effectiveLocalName,
                    deviceId = effectiveLocalId,
                    onShowQrClick = { showQrDialog = true },
                    onCopyIdClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Syncthing Device ID", effectiveLocalId)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, context.getString(R.string.id_copied_toast), Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Section Header: Remote Devices
            item(key = "remote_devices_header") {
                Text(
                    text = stringResource(R.string.section_remote_devices),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Remote Devices List or Empty State
            if (remoteDevices.isEmpty()) {
                item(key = "empty_remote_devices") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DevicesOther,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.device_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.device_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showPairDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_pair))
                            }
                        }
                    }
                }
            } else {
                items(
                    items = remoteDevices,
                    key = { it.id }
                ) { device ->
                    DeviceCardFull(
                        device = device,
                        onEditClick = { deviceToEdit = device },
                        onPauseResumeClick = { onTogglePauseDevice(device) },
                        onDeleteClick = { deviceToDelete = device }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

    // Dialogs
    deviceToEdit?.let { targetDevice ->
        EditDeviceDialog(
            device = targetDevice,
            onDismissRequest = { deviceToEdit = null },
            onSaveDevice = { devId, newName, autoAccept ->
                onUpdateDevice(targetDevice, newName, autoAccept)
                deviceToEdit = null
            }
        )
    }
    if (showQrDialog && effectiveLocalId.isNotEmpty()) {
        ShowDeviceQrDialog(
            deviceId = effectiveLocalId,
            deviceName = effectiveLocalName,
            onDismissRequest = { showQrDialog = false }
        )
    }

    if (showNearbyDialog) {
        NearbyDevicesDialog(
            nearbyDevices = nearbyDevicesList,
            isLoading = isScanningNearby,
            onRefresh = {
                coroutineScope.launch {
                    isScanningNearby = true
                    nearbyDevicesList = onScanNearbyDevices()
                    isScanningNearby = false
                }
            },
            onSelectDevice = { devId, addresses ->
                showNearbyDialog = false
                selectedNearbyDeviceId = devId
                showPairDialog = true
            },
            onDismissRequest = { showNearbyDialog = false }
        )
    }

    if (showPairDialog) {
        val effectivePrefillId = selectedNearbyDeviceId ?: initialPairDeviceId ?: ""
        PairDeviceDialog(
            availableFolders = availableFolders,
            initialDeviceId = effectivePrefillId,
            initialDeviceName = initialPairDeviceName ?: "",
            localDeviceId = effectiveLocalId,
            onDismissRequest = {
                showPairDialog = false
                selectedNearbyDeviceId = null
                onClearInitialPair()
            },
            onPairDevice = { id, name, addresses, folderIds ->
                onPairDevice(id, name, addresses, folderIds)
                showPairDialog = false
                selectedNearbyDeviceId = null
                onClearInitialPair()
            }
        )
    }

    deviceToDelete?.let { targetDevice ->
        AlertDialog(
            onDismissRequest = { deviceToDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.device_delete_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.device_delete_dialog_message, targetDevice.name)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDevice(targetDevice)
                        deviceToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deviceToDelete = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }

    pendingDeviceToReview?.let { devId ->
        val pending = pendingDevices[devId]
        if (pending == null) {
            pendingDeviceToReview = null
        } else {
            PendingDeviceInvitationDialog(
                deviceId = devId,
                pending = pending,
                onDismissRequest = { pendingDeviceToReview = null },
                onAccept = { autoAccept ->
                    pendingDeviceToReview = null
                    onAcceptPendingDevice(devId, pending.name, autoAccept)
                },
                onReject = {
                    pendingDeviceToReview = null
                    onDismissPendingDevice(devId)
                }
            )
        }
    }
}
