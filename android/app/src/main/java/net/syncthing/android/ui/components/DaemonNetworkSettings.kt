package net.syncthing.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.syncthing.android.R
import net.syncthing.android.data.models.DaemonOptions

/**
 * Opciones globales de red del daemon (/rest/config/options). Carga el estado real del motor
 * al mostrarse y solo escribe al pulsar Guardar.
 */
@Composable
fun DaemonNetworkSettings(
    isEngineActive: Boolean,
    onLoad: suspend () -> DaemonOptions?,
    onSave: suspend (DaemonOptions) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf<DaemonOptions?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveResult by remember { mutableStateOf<Boolean?>(null) }
    var reloadToken by remember { mutableIntStateOf(0) }

    var relays by remember { mutableStateOf(true) }
    var localAnnounce by remember { mutableStateOf(true) }
    var globalAnnounce by remember { mutableStateOf(true) }
    var nat by remember { mutableStateOf(true) }
    var maxSend by remember { mutableStateOf("0") }
    var maxRecv by remember { mutableStateOf("0") }

    LaunchedEffect(isEngineActive, reloadToken) {
        if (!isEngineActive) return@LaunchedEffect
        loadFailed = false
        val opts = onLoad()
        if (opts == null) {
            loadFailed = true
            return@LaunchedEffect
        }
        loaded = opts
        relays = opts.relaysEnabled
        localAnnounce = opts.localAnnounceEnabled
        globalAnnounce = opts.globalAnnounceEnabled
        nat = opts.natEnabled
        maxSend = opts.maxSendKbps.toString()
        maxRecv = opts.maxRecvKbps.toString()
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            !isEngineActive -> {
                Text(
                    text = stringResource(R.string.network_engine_required),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }
            loadFailed -> {
                Text(
                    text = stringResource(R.string.network_load_failed),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = { reloadToken++ }) { Text(stringResource(R.string.action_retry)) }
                return@Column
            }
            loaded == null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.network_loading), fontSize = 13.sp)
                }
                return@Column
            }
        }

        NetworkToggle(R.string.network_relays_title, R.string.network_relays_desc, relays) { relays = it }
        NetworkToggle(R.string.network_local_announce_title, R.string.network_local_announce_desc, localAnnounce) { localAnnounce = it }
        NetworkToggle(R.string.network_global_announce_title, R.string.network_global_announce_desc, globalAnnounce) { globalAnnounce = it }
        NetworkToggle(R.string.network_nat_title, R.string.network_nat_desc, nat) { nat = it }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Text(
            text = stringResource(R.string.network_rate_limits_title),
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.network_rate_limits_desc),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RateField(R.string.network_max_send, maxSend, Modifier.weight(1f)) { maxSend = it }
            RateField(R.string.network_max_recv, maxRecv, Modifier.weight(1f)) { maxRecv = it }
        }

        Button(
            onClick = {
                val options = DaemonOptions(
                    relaysEnabled = relays,
                    localAnnounceEnabled = localAnnounce,
                    globalAnnounceEnabled = globalAnnounce,
                    natEnabled = nat,
                    maxSendKbps = maxSend.toIntOrNull() ?: 0,
                    maxRecvKbps = maxRecv.toIntOrNull() ?: 0
                )
                scope.launch {
                    isSaving = true
                    saveResult = onSave(options)
                    if (saveResult == true) loaded = options
                    isSaving = false
                }
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(if (isSaving) R.string.network_saving else R.string.action_save))
        }

        saveResult?.let { ok ->
            Text(
                text = stringResource(if (ok) R.string.network_saved else R.string.network_save_failed),
                fontSize = 12.sp,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun NetworkToggle(titleRes: Int, descRes: Int, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = stringResource(titleRes),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(descRes),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun RateField(labelRes: Int, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onChange(input.filter { it.isDigit() }.take(7)) },
        label = { Text(stringResource(labelRes)) },
        suffix = { Text("KiB/s") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
