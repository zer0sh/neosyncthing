package net.syncthing.android.ui.components

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.StringRes
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.R
import net.syncthing.android.ui.models.UiDevice

private data class QuickPath(@StringRes val labelRes: Int, val path: String, val id: String)

private val QUICK_SUGGESTIONS = listOf(
    QuickPath(R.string.folders_suggestion_syncthing, "/storage/emulated/0/Syncthing", "default"),
    QuickPath(R.string.folders_suggestion_documents, "/storage/emulated/0/Documents", "documents"),
    QuickPath(R.string.folders_suggestion_books, "/storage/emulated/0/Documents/Books", "books"),
    QuickPath(R.string.folders_suggestion_download, "/storage/emulated/0/Download", "download"),
    QuickPath(R.string.folders_suggestion_camera, "/storage/emulated/0/DCIM/Camera", "camera"),
    QuickPath(R.string.folders_suggestion_music, "/storage/emulated/0/Music", "music"),
    QuickPath(R.string.folders_suggestion_pictures, "/storage/emulated/0/Pictures", "pictures")
)

@Composable
fun AddFolderDialog(
    availableDevices: List<UiDevice>,
    onDismissRequest: () -> Unit,
    onConfirm: (id: String, label: String, path: String, type: String, selectedDevices: List<String>, versioningType: String) -> Unit
) {
    var label by remember { mutableStateOf("Syncthing") }
    var folderId by remember { mutableStateOf("default") }
    var folderPath by remember { mutableStateOf("/storage/emulated/0/Syncthing") }
    var syncType by remember { mutableStateOf("sendreceive") }
    var versioningType by remember { mutableStateOf("trashcan") }
    var userModifiedId by remember { mutableStateOf(false) }
    var userModifiedLabel by remember { mutableStateOf(false) }

    val remoteDevices = remember(availableDevices) {
        availableDevices.filter { !it.isLocal }
    }
    val selectedDeviceIds = remember { mutableStateListOf<String>() }

    val treePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            val resolvedPath = parseTreeUriToPath(it)
            if (resolvedPath != null) {
                folderPath = resolvedPath
                if (!userModifiedLabel) {
                    val folderName = resolvedPath.trimEnd('/').substringAfterLast('/')
                    if (folderName.isNotEmpty()) {
                        label = folderName
                        if (!userModifiedId) {
                            folderId = sanitizeFolderId(folderName)
                        }
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Default.CreateNewFolder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dialog_add_folder_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Quick suggestions
                Column {
                    Text(
                        text = stringResource(R.string.quick_suggestions),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_SUGGESTIONS.forEach { item ->
                            val itemLabel = stringResource(item.labelRes)
                            FilterChip(
                                selected = (folderPath == item.path),
                                onClick = {
                                    folderPath = item.path
                                    if (!userModifiedLabel) label = itemLabel
                                    if (!userModifiedId) folderId = item.id
                                },
                                label = { Text(itemLabel, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors()
                            )
                        }
                    }
                }

                // Separator / Manual choice indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    Text(
                        text = stringResource(R.string.folder_or_manual_path),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                }

                // Folder Path Field
                OutlinedTextField(
                    value = folderPath,
                    onValueChange = { folderPath = it },
                    label = { Text(stringResource(R.string.folder_field_path)) },
                    placeholder = { Text(stringResource(R.string.folder_field_path_hint)) },
                    supportingText = {
                        Text(
                            text = stringResource(R.string.folder_path_helper_info),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    trailingIcon = {
                        IconButton(onClick = { treePickerLauncher.launch(null) }) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = stringResource(R.string.action_browse),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Folder Label Field
                OutlinedTextField(
                    value = label,
                    onValueChange = { newLabel ->
                        label = newLabel
                        userModifiedLabel = true
                        if (!userModifiedId) {
                            folderId = sanitizeFolderId(newLabel)
                        }
                    },
                    label = { Text(stringResource(R.string.folder_field_label)) },
                    placeholder = { Text(stringResource(R.string.folder_field_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Folder ID Field
                OutlinedTextField(
                    value = folderId,
                    onValueChange = {
                        folderId = it
                        userModifiedId = it.isNotEmpty()
                    },
                    label = { Text(stringResource(R.string.folder_field_id)) },
                    placeholder = { Text(stringResource(R.string.folder_field_id_hint)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                // Sync Mode Selector
                Column {
                    Text(
                        text = stringResource(R.string.folder_field_type),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = (syncType == "sendreceive"),
                            onClick = { syncType = "sendreceive" },
                            label = { Text(stringResource(R.string.folder_type_send_receive), fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = (syncType == "sendonly"),
                            onClick = { syncType = "sendonly" },
                            label = { Text(stringResource(R.string.folder_type_send_only), fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = (syncType == "receiveonly"),
                            onClick = { syncType = "receiveonly" },
                            label = { Text(stringResource(R.string.folder_type_receive_only), fontSize = 12.sp) }
                        )
                    }
                }

                // File versioning
                Column {
                    Text(
                        text = stringResource(R.string.folders_versioning_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = (versioningType == "trashcan"),
                            onClick = { versioningType = "trashcan" },
                            label = { Text(stringResource(R.string.folders_versioning_trashcan), fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = (versioningType == ""),
                            onClick = { versioningType = "" },
                            label = { Text(stringResource(R.string.folders_versioning_off), fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = (versioningType == "simple"),
                            onClick = { versioningType = "simple" },
                            label = { Text(stringResource(R.string.folders_versioning_simple), fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = (versioningType == "staggered"),
                            onClick = { versioningType = "staggered" },
                            label = { Text(stringResource(R.string.folders_versioning_staggered), fontSize = 12.sp) }
                        )
                    }
                }

                // Share with remote devices
                Column {
                    Text(
                        text = stringResource(R.string.folder_shared_devices),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    if (remoteDevices.isEmpty()) {
                        Text(
                            text = stringResource(R.string.folder_no_devices),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        remoteDevices.forEach { device ->
                            val isChecked = selectedDeviceIds.contains(device.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            selectedDeviceIds.add(device.id)
                                        } else {
                                            selectedDeviceIds.remove(device.id)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = device.id.take(14) + "...",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalId = folderId.trim().ifEmpty { sanitizeFolderId(label.ifEmpty { "folder" }) }
                    val finalLabel = label.trim().ifEmpty { finalId }
                    onConfirm(
                        finalId,
                        finalLabel,
                        folderPath.trim(),
                        syncType,
                        selectedDeviceIds.toList(),
                        versioningType
                    )
                },
                enabled = folderPath.isNotBlank() && (folderId.isNotBlank() || label.isNotBlank()),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun sanitizeFolderId(raw: String): String {
    val clean = raw.lowercase()
        .replace(Regex("[^a-z0-9_-]"), "-")
        .trim('-')
    return clean.ifEmpty { "folder-${System.currentTimeMillis() % 10000}" }
}

internal fun parseTreeUriToPath(uri: Uri): String? {
    return try {
        val docId = DocumentsContract.getTreeDocumentId(uri)
        val parts = docId.split(":", limit = 2)
        val volume = parts[0]
        val relative = if (parts.size > 1) parts[1] else ""
        if (volume.equals("primary", ignoreCase = true)) {
            if (relative.isNotEmpty()) "/storage/emulated/0/$relative" else "/storage/emulated/0"
        } else {
            if (relative.isNotEmpty()) "/storage/$volume/$relative" else "/storage/$volume"
        }
    } catch (_: Exception) {
        null
    }
}
