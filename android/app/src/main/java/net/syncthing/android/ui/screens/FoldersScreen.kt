package net.syncthing.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import net.syncthing.android.R
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.data.models.FolderConfig
import net.syncthing.android.ui.components.EditFolderDialog
import net.syncthing.android.ui.components.FolderIgnoresDialog
import net.syncthing.android.ui.components.FolderConflictsDialog
import net.syncthing.android.ui.components.FolderTrashDialog
import net.syncthing.android.ui.components.FolderNeedDialog
import net.syncthing.android.ui.components.EngineAlertBanner
import net.syncthing.android.ui.components.FolderCardFull
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.models.UiConflictFile
import net.syncthing.android.ui.models.UiTrashItem
import net.syncthing.android.ui.models.UiNeededFile
import net.syncthing.android.ui.util.FileOpener

import net.syncthing.android.data.models.PendingFolder
import net.syncthing.android.ui.components.PendingFolderCard
import net.syncthing.android.ui.components.PendingFolderInvitationDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    folders: List<UiFolder> = emptyList(),
    availableDevices: List<UiDevice> = emptyList(),
    pendingFolders: Map<String, PendingFolder> = emptyMap(),
    onAddFolderClick: () -> Unit = {},
    onScanFolder: (String) -> Unit = {},
    onTogglePauseFolder: (String, FolderSyncStatus) -> Unit = { _, _ -> },
    onDeleteFolder: (String) -> Unit = {},
    onUpdateFolder: (id: String, label: String, path: String, type: String, devices: List<String>, versioningType: String) -> Unit = { _, _, _, _, _, _ -> },
    onGetFolderConfig: suspend (String) -> FolderConfig? = { null },
    onAcceptPendingFolder: (folderId: String, label: String, offeredBy: String) -> Unit = { _, _, _ -> },
    onDismissPendingFolder: (folderId: String) -> Unit = {},
    resolvePendingFolderPath: (folderId: String, label: String) -> String = { _, label -> label },
    onRefresh: suspend () -> Unit = {},
    onGetFolderIgnores: suspend (String) -> List<String> = { emptyList() },
    onSaveFolderIgnores: suspend (String, List<String>) -> Unit = { _, _ -> },
    onGetFolderConflicts: suspend (folderPath: String, folderId: String) -> List<UiConflictFile> = { _, _ -> emptyList() },
    onDeleteFolderConflict: suspend (folderId: String, file: java.io.File) -> Boolean = { _, _ -> false },
    onGetFolderTrashItems: suspend (folderPath: String, folderId: String) -> List<UiTrashItem> = { _, _ -> emptyList() },
    onRestoreFolderTrashItem: suspend (folderPath: String, folderId: String, item: UiTrashItem) -> Boolean = { _, _, _ -> false },
    onDeleteFolderTrashItem: suspend (item: UiTrashItem) -> Boolean = { false },
    onEmptyFolderTrash: suspend (folderPath: String, folderId: String) -> Boolean = { _, _ -> false },
    onGetFolderNeedFiles: suspend (folderId: String) -> List<UiNeededFile> = { emptyList() }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val pullRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    var folderToDelete by remember { mutableStateOf<UiFolder?>(null) }
    var folderToEdit by remember { mutableStateOf<UiFolder?>(null) }
    var folderToEditDevices by remember { mutableStateOf<List<String>>(emptyList()) }
    var folderToEditVersioning by remember { mutableStateOf("") }
    var folderForIgnores by remember { mutableStateOf<UiFolder?>(null) }
    var folderForConflicts by remember { mutableStateOf<UiFolder?>(null) }
    var folderForTrash by remember { mutableStateOf<UiFolder?>(null) }
    var folderForNeed by remember { mutableStateOf<UiFolder?>(null) }
    var pendingFolderToReview by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.tab_folders),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddFolderClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.action_new_folder)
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

            if (pendingFolders.isNotEmpty()) {
                item(key = "pending_folders_section") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        pendingFolders.forEach { (fid, pending) ->
                            PendingFolderCard(
                                folderId = fid,
                                pending = pending,
                                onAccept = { pendingFolderToReview = fid },
                                onDismiss = { onDismissPendingFolder(fid) }
                            )
                        }
                    }
                }
            }

            if (folders.isEmpty() && pendingFolders.isEmpty()) {
                item(key = "empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 60.dp, bottom = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.folder_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.folder_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        FilledTonalButton(
                            onClick = onAddFolderClick,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_new_folder))
                        }
                    }
                }
            } else {
                items(
                    items = folders,
                    key = { it.id }
                ) { folder ->
                    FolderCardFull(
                        folder = folder,
                        onScanClick = { onScanFolder(folder.id) },
                        onTogglePauseClick = { onTogglePauseFolder(folder.id, folder.status) },
                        onDeleteClick = { folderToDelete = folder },
                        onEditClick = {
                            coroutineScope.launch {
                                val config = onGetFolderConfig(folder.id)
                                folderToEditDevices = config?.devices?.map { it.deviceID } ?: emptyList()
                                folderToEditVersioning = config?.versioning?.type ?: ""
                                folderToEdit = folder
                            }
                        },
                        onIgnoresClick = {
                            folderForIgnores = folder
                        },
                        onConflictsClick = {
                            folderForConflicts = folder
                        },
                        onTrashClick = {
                            folderForTrash = folder
                        },
                        onNeedClick = {
                            folderForNeed = folder
                        },
                        onCardClick = {
                            FileOpener.openFolder(context, folder.path)
                        }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

    folderToEdit?.let { target ->
        EditFolderDialog(
            folder = target,
            initialDevices = folderToEditDevices,
            availableDevices = availableDevices,
            initialVersioning = folderToEditVersioning,
            onDismissRequest = { folderToEdit = null },
            onConfirm = { id, label, path, type, selectedDevices, versioningType ->
                onUpdateFolder(id, label, path, type, selectedDevices, versioningType)
                folderToEdit = null
            }
        )
    }

    folderToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(R.string.folder_delete_dialog_title),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.folder_delete_dialog_message, target.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(target.id)
                        folderToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    folderForIgnores?.let { target ->
        FolderIgnoresDialog(
            folder = target,
            onDismissRequest = { folderForIgnores = null },
            onGetIgnores = onGetFolderIgnores,
            onSaveIgnores = onSaveFolderIgnores
        )
    }

    folderForConflicts?.let { target ->
        FolderConflictsDialog(
            folder = target,
            onDismissRequest = { folderForConflicts = null },
            onGetConflicts = onGetFolderConflicts,
            onDeleteConflict = onDeleteFolderConflict
        )
    }

    folderForTrash?.let { target ->
        FolderTrashDialog(
            folder = target,
            onDismissRequest = { folderForTrash = null },
            onGetTrashItems = onGetFolderTrashItems,
            onRestoreItem = onRestoreFolderTrashItem,
            onDeleteItem = onDeleteFolderTrashItem,
            onEmptyTrash = onEmptyFolderTrash
        )
    }

    folderForNeed?.let { target ->
        FolderNeedDialog(
            folder = target,
            onDismissRequest = { folderForNeed = null },
            onGetNeededFiles = onGetFolderNeedFiles
        )
    }

    pendingFolderToReview?.let { fid ->
        val pending = pendingFolders[fid]
        if (pending == null) {
            pendingFolderToReview = null
        } else {
            PendingFolderInvitationDialog(
                folderId = fid,
                pending = pending,
                targetPath = resolvePendingFolderPath(fid, pending.label),
                onDismissRequest = { pendingFolderToReview = null },
                onAccept = {
                    pendingFolderToReview = null
                    onAcceptPendingFolder(fid, pending.label, pending.offeredBy)
                },
                onReject = {
                    pendingFolderToReview = null
                    onDismissPendingFolder(fid)
                }
            )
        }
    }
}
