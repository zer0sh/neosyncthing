package net.syncthing.android.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.R
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.util.QrCodeGenerator

@Composable
fun PairDeviceDialog(
    availableFolders: List<UiFolder>,
    initialDeviceId: String = "",
    initialDeviceName: String = "",
    localDeviceId: String = "",
    onDismissRequest: () -> Unit,
    onPairDevice: (deviceId: String, name: String, addresses: List<String>, selectedFolderIds: List<String>) -> Unit,
    isPairing: Boolean = false
) {
    val context = LocalContext.current

    fun parsePairingInput(input: String): Pair<String, String?> {
        val trimmed = input.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("syncthing://") || trimmed.startsWith("neosyncthing://") || trimmed.contains("id=")) {
            try {
                val uri = android.net.Uri.parse(trimmed)
                val id = uri.getQueryParameter("id") ?: ""
                val name = uri.getQueryParameter("name")
                if (id.isNotEmpty()) {
                    return Pair(id, name)
                }
            } catch (_: Exception) {}
        }
        return Pair(trimmed, null)
    }

    val cleanLocalId = remember(localDeviceId) {
        localDeviceId.replace("-", "").replace(" ", "").trim().uppercase()
    }

    var rawDeviceId by remember(initialDeviceId) {
        val (parsedId, _) = parsePairingInput(initialDeviceId)
        mutableStateOf(parsedId.replace("-", "").replace(" ", "").trim().uppercase())
    }
    var deviceName by remember(initialDeviceId, initialDeviceName) {
        val (_, parsedName) = parsePairingInput(initialDeviceId)
        mutableStateOf(if (initialDeviceName.isNotBlank()) initialDeviceName else (parsedName ?: ""))
    }
    var addressesText by remember { mutableStateOf("dynamic") }
    val selectedFolderIds = remember { mutableStateListOf<String>() }

    val formattedId = remember(rawDeviceId) {
        val clean = rawDeviceId.replace("-", "").replace(" ", "").uppercase()
        clean.chunked(7).joinToString("-")
    }

    val isSelfDevice = remember(rawDeviceId, cleanLocalId) {
        cleanLocalId.isNotEmpty() && rawDeviceId.isNotEmpty() && rawDeviceId == cleanLocalId
    }

    val isValid = remember(rawDeviceId) {
        QrCodeGenerator.isValidDeviceId(rawDeviceId)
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
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dialog_pair_device_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    // Device ID field
                    OutlinedTextField(
                        value = formattedId,
                        onValueChange = { input ->
                            val (parsedId, parsedName) = parsePairingInput(input)
                            rawDeviceId = parsedId.replace("-", "").replace(" ", "").uppercase()
                            if (!parsedName.isNullOrBlank() && deviceName.isBlank()) {
                                deviceName = parsedName
                            }
                        },
                        label = { Text(stringResource(R.string.device_field_id)) },
                        placeholder = { Text(stringResource(R.string.device_field_id_hint)) },
                        singleLine = false,
                        maxLines = 3,
                        isError = (rawDeviceId.isNotEmpty() && !isValid) || isSelfDevice,
                        supportingText = {
                            if (isSelfDevice) {
                                Text(
                                    text = stringResource(R.string.error_cannot_pair_self),
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (rawDeviceId.isNotEmpty() && !isValid) {
                                Text(
                                    text = stringResource(R.string.device_id_invalid),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = clipboard.primaryClip
                                    if (clip != null && clip.itemCount > 0) {
                                        val pasted = clip.getItemAt(0).text?.toString() ?: ""
                                        val (parsedId, parsedName) = parsePairingInput(pasted)
                                        rawDeviceId = parsedId.replace("-", "").replace(" ", "").trim().uppercase()
                                        if (!parsedName.isNullOrBlank() && deviceName.isBlank()) {
                                            deviceName = parsedName
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = stringResource(R.string.action_paste)
                                )
                            }
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    // Device Name / Alias
                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        label = { Text(stringResource(R.string.device_field_name)) },
                        placeholder = { Text(stringResource(R.string.device_field_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    // Addresses
                    OutlinedTextField(
                        value = addressesText,
                        onValueChange = { addressesText = it },
                        label = { Text(stringResource(R.string.device_field_address)) },
                        placeholder = { Text(stringResource(R.string.device_field_address_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    Text(
                        text = stringResource(R.string.device_folders_to_share),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (availableFolders.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.device_no_folders_available),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(availableFolders, key = { it.id }) { folder ->
                        val isChecked = selectedFolderIds.contains(folder.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) {
                                        selectedFolderIds.remove(folder.id)
                                    } else {
                                        selectedFolderIds.add(folder.id)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        selectedFolderIds.add(folder.id)
                                    } else {
                                        selectedFolderIds.remove(folder.id)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = folder.path,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val addresses = addressesText.split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .ifEmpty { listOf("dynamic") }
                    onPairDevice(formattedId, deviceName.trim(), addresses, selectedFolderIds.toList())
                },
                enabled = isValid && !isSelfDevice && !isPairing,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isPairing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = stringResource(R.string.action_pair))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !isPairing
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
