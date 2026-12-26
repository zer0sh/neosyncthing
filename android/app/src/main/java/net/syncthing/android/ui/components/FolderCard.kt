package net.syncthing.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.R
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.theme.SyncStateAmber
import net.syncthing.android.ui.theme.SyncStateBlue
import net.syncthing.android.ui.theme.SyncStateGreen
import net.syncthing.android.ui.theme.SyncTextSecondary

@Composable
fun FolderCardFull(
    folder: UiFolder,
    onScanClick: () -> Unit = {},
    onTogglePauseClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onEditClick: (() -> Unit)? = null,
    onIgnoresClick: (() -> Unit)? = null,
    onConflictsClick: (() -> Unit)? = null,
    onTrashClick: (() -> Unit)? = null,
    onNeedClick: (() -> Unit)? = null,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Contenedor clickeable para abrir la carpeta
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onCardClick != null) Modifier.clickable(onClick = onCardClick)
                        else Modifier
                    ),
                verticalAlignment = Alignment.Top
            ) {
            // Icono de carpeta en contenedor squircle
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Cabecera: Nombre y menu overflow
                Text(
                    text = folder.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Subtexto tecnico: Ruta de archivo monospaced
                Text(
                    text = folder.path,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Estado de sincronizacion con icono especifico
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (folder.status) {
                        FolderSyncStatus.SYNCED -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SyncStateGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.status_synced),
                                color = SyncStateGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FolderSyncStatus.SYNCING -> {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = SyncStateBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${stringResource(R.string.status_syncing)} (${folder.progress}%)",
                                color = SyncStateBlue,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FolderSyncStatus.PAUSED -> {
                            Icon(
                                imageVector = Icons.Default.PauseCircle,
                                contentDescription = null,
                                tint = SyncStateAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.status_paused),
                                color = SyncStateAmber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FolderSyncStatus.SEND_ONLY -> {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.status_send_only),
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FolderSyncStatus.RECEIVE_ONLY -> {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.status_receive_only),
                                color = MaterialTheme.colorScheme.tertiary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (folder.speedText.isNotEmpty()) {
                    Text(
                        text = folder.speedText,
                        color = SyncTextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Metadatos inferiores
                Text(
                    text = stringResource(R.string.folders_card_shared_with, folder.sharedWith),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                Text(
                    text = stringResource(R.string.folders_card_size, folder.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        // Menu overflow de opciones (totalmente independiente y facil de presionar)
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.action_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.widthIn(min = 210.dp)
            ) {
                if (onCardClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folder_menu_open)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onCardClick()
                        }
                    )
                }
                if (onEditClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folder_menu_edit)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditClick()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.folder_menu_scan)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onScanClick()
                    }
                )
                if (onIgnoresClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folders_ignores_title)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onIgnoresClick()
                        }
                    )
                }
                if (onConflictsClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folders_menu_conflicts)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onConflictsClick()
                        }
                    )
                }
                if (onNeedClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folders_need_title)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onNeedClick()
                        }
                    )
                }
                if (onTrashClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folders_menu_trash)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTrashClick()
                        }
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            if (folder.status == FolderSyncStatus.PAUSED)
                                stringResource(R.string.folder_menu_resume)
                            else
                                stringResource(R.string.folder_menu_pause)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (folder.status == FolderSyncStatus.PAUSED)
                                Icons.Default.PlayArrow
                            else
                                Icons.Default.Pause,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onTogglePauseClick()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.folder_menu_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDeleteClick()
                    }
                )
            }
        }
    }
}
}

@Composable
fun FolderCardCompact(
    folder: UiFolder,
    onPauseResumeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onCardClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onCardClick != null) Modifier.clickable { onCardClick() }
                else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )

                val statusDesc = when (folder.status) {
                    FolderSyncStatus.SYNCED -> "${stringResource(R.string.status_synced)}, ${folder.progress}%"
                    FolderSyncStatus.SYNCING -> "${stringResource(R.string.status_syncing)}, ${folder.progress}%"
                    FolderSyncStatus.PAUSED -> stringResource(R.string.status_paused)
                    FolderSyncStatus.SEND_ONLY -> "${stringResource(R.string.status_send_only)}, ${folder.progress}%"
                    FolderSyncStatus.RECEIVE_ONLY -> "${stringResource(R.string.status_receive_only)}, ${folder.progress}%"
                }

                Text(
                    text = statusDesc,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )

                Text(
                    text = stringResource(R.string.folders_card_devices, folder.sharedWith),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }

            if (onPauseResumeClick != null) {
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = onPauseResumeClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (folder.status == FolderSyncStatus.PAUSED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (folder.status == FolderSyncStatus.PAUSED)
                            Icons.Default.PlayArrow
                        else
                            Icons.Default.Pause,
                        contentDescription = stringResource(
                            if (folder.status == FolderSyncStatus.PAUSED)
                                R.string.folder_menu_resume
                            else
                                R.string.folder_menu_pause
                        ),
                        tint = if (folder.status == FolderSyncStatus.PAUSED)
                            MaterialTheme.colorScheme.onPrimary
                        else
                            MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
