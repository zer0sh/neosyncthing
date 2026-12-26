package net.syncthing.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.R
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.theme.SyncStateAmber
import net.syncthing.android.ui.theme.SyncStateGreen

@Composable
fun HeroStatusCard(
    isSyncing: Boolean,
    progressPercentage: Int,
    transferSpeed: String,
    onToggleSync: () -> Unit,
    modifier: Modifier = Modifier,
    isTransitioning: Boolean = false,
    folders: List<UiFolder> = emptyList()
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressPercentage / 100f,
        label = "HeroProgress"
    )

    var isExpanded by remember { mutableStateOf(false) }

    // Estado reflejado: si el motor esta pausado se muestra en naranja con 'Pausado', si esta al 100% en verde con 'Sincronizado'
    val isComplete = progressPercentage >= 100
    val statusColor = when {
        !isSyncing -> SyncStateAmber
        isComplete -> SyncStateGreen
        else -> MaterialTheme.colorScheme.primary
    }

    // Calculo de la carpeta mas recientemente sincronizada
    val mostRecentFolder = folders.filter { it.lastSyncEpochMs > 0 }.maxByOrNull { it.lastSyncEpochMs }
    val lastSyncSummary = when {
        mostRecentFolder != null -> stringResource(
            R.string.home_last_sync_folder,
            mostRecentFolder.name,
            mostRecentFolder.lastSyncTime.lowercase()
        )
        folders.isNotEmpty() -> stringResource(R.string.home_last_sync_up_to_date)
        else -> stringResource(R.string.home_no_folders_configured)
    }
    val noDataText = stringResource(R.string.home_no_data)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Fila de estado principal con accion de descolapso al pulsar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Anillo de progreso circular interactivo
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { if (isSyncing) animatedProgress else 0f },
                        modifier = Modifier.size(46.dp),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                        strokeWidth = 4.dp,
                        strokeCap = StrokeCap.Round
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                !isSyncing -> stringResource(R.string.status_paused)
                                isComplete -> stringResource(R.string.status_synced)
                                else -> "${stringResource(R.string.status_syncing)} ($progressPercentage%)"
                            },
                            color = when {
                                !isSyncing -> SyncStateAmber
                                isComplete -> SyncStateGreen
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) {
                                stringResource(R.string.home_collapse_details)
                            } else {
                                stringResource(R.string.home_expand_details)
                            },
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Mensaje descriptivo de ultima sincronizacion
                    Text(
                        text = lastSyncSummary,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Barra horizontal de progreso
                    LinearProgressIndicator(
                        progress = { if (isSyncing) animatedProgress else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // Descolapso expandible con el tiempo relativo de cada carpeta
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_sync_details_title),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (folders.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_details_no_folders),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    } else {
                        folders.forEachIndexed { index, folder ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when (folder.status) {
                                                    FolderSyncStatus.SYNCED -> SyncStateGreen
                                                    FolderSyncStatus.SYNCING -> MaterialTheme.colorScheme.primary
                                                    FolderSyncStatus.PAUSED -> SyncStateAmber
                                                    else -> MaterialTheme.colorScheme.outline
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = folder.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = folder.lastSyncTime.ifBlank { noDataText },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Fila inferior: Velocidad y Boton de accion pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.transfer_speed, transferSpeed),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )

                val isActionEnabled = !isTransitioning
                Button(
                    onClick = onToggleSync,
                    enabled = isActionEnabled,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                    ),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier.height(36.dp)
                ) {
                    val buttonText = when {
                        isTransitioning && isSyncing -> stringResource(R.string.action_stopping)
                        isTransitioning && !isSyncing -> stringResource(R.string.action_starting)
                        isSyncing -> stringResource(R.string.action_pause_all)
                        else -> stringResource(R.string.action_resume_all)
                    }
                    Text(
                        text = buttonText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

