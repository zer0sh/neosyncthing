package net.syncthing.android.ui.screens

import android.content.Context
import android.content.SharedPreferences
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.syncthing.android.R
import net.syncthing.android.data.PerformancePrefs
import net.syncthing.android.data.SyncthingRepository
import net.syncthing.android.data.activity.ActivityAction
import net.syncthing.android.data.activity.ActivityDirection
import net.syncthing.android.data.activity.ActivityEntry
import net.syncthing.android.data.activity.ActivityFilter
import net.syncthing.android.data.activity.ActivityLog
import net.syncthing.android.data.activity.ActivityStatus
import net.syncthing.android.ui.theme.SyncStateAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    entries: List<ActivityEntry>,
    folderLabels: Map<String, String>,
    onClear: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(SyncthingRepository.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var liveHistoryEnabled by remember {
        mutableStateOf(prefs.getBoolean(SyncthingRepository.PREF_LIVE_HISTORY, false))
    }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == SyncthingRepository.PREF_LIVE_HISTORY) {
                liveHistoryEnabled = p.getBoolean(SyncthingRepository.PREF_LIVE_HISTORY, false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var filter by rememberSaveable { mutableStateOf(ActivityFilter.ALL) }
    val visible = remember(entries, filter) { ActivityLog.filter(entries, filter) }

    // Refresca los tiempos relativos sin depender de nuevos eventos
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.activity_title),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onClear, enabled = entries.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.action_clear_history)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!liveHistoryEnabled) {
                item(key = "live_history_disabled") {
                    LiveHistoryDisabledCard(
                        onEnable = {
                            prefs.edit().putBoolean(SyncthingRepository.PREF_LIVE_HISTORY, true).apply()
                            prefs.edit().putString("perf_preset", PerformancePrefs.computePreset(prefs)).apply()
                        }
                    )
                }
            }

            item(key = "filters") {
                ActivityFilterRow(
                    entries = entries,
                    selected = filter,
                    onSelect = { filter = it }
                )
            }

            if (visible.isEmpty()) {
                item(key = "empty") {
                    ActivityEmptyState(liveHistoryEnabled = liveHistoryEnabled)
                }
            } else {
                items(visible, key = { "${it.eventId}_${it.key}" }) { entry ->
                    ActivityRow(
                        entry = entry,
                        folderLabel = folderLabels[entry.folderId] ?: entry.folderId,
                        now = now
                    )
                }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ActivityFilterRow(
    entries: List<ActivityEntry>,
    selected: ActivityFilter,
    onSelect: (ActivityFilter) -> Unit
) {
    val labels = listOf(
        ActivityFilter.ALL to R.string.activity_filter_all,
        ActivityFilter.COMPLETED to R.string.activity_filter_completed,
        ActivityFilter.IN_PROGRESS to R.string.activity_filter_in_progress,
        ActivityFilter.ERRORS to R.string.activity_filter_errors,
        ActivityFilter.CONFLICTS to R.string.activity_filter_conflicts
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEach { (value, labelRes) ->
            val count = ActivityLog.filter(entries, value).size
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(stringResource(R.string.activity_filter_count, stringResource(labelRes), count)) }
            )
        }
    }
}

@Composable
private fun LiveHistoryDisabledCard(onEnable: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SyncStateAmber.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, SyncStateAmber.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.activity_disabled_title),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.activity_disabled_message),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onEnable, shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.activity_enable_live_history))
            }
        }
    }
}

@Composable
private fun ActivityEmptyState(liveHistoryEnabled: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (liveHistoryEnabled) R.string.activity_empty_enabled else R.string.activity_empty_disabled
            ),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ActivityRow(entry: ActivityEntry, folderLabel: String, now: Long) {
    val context = LocalContext.current
    val (icon, tint) = activityVisual(entry)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = tint.copy(alpha = 0.15f), modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    if (entry.status == ActivityStatus.IN_PROGRESS) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tint)
                    } else {
                        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.fileName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val relative = DateUtils.getRelativeTimeSpanString(
                    entry.timestampMs.takeIf { it > 0 } ?: now,
                    now,
                    DateUtils.SECOND_IN_MILLIS
                ).toString()
                Text(
                    text = "$folderLabel · $relative",
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val details = buildList {
                    add(stringResource(directionLabel(entry.direction)))
                    add(stringResource(actionLabel(entry.action)))
                    entry.sizeBytes?.let { add(Formatter.formatShortFileSize(context, it)) }
                }.joinToString(" · ")
                Text(
                    text = details,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                entry.error?.let { error ->
                    Text(
                        text = error,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun activityVisual(entry: ActivityEntry): Pair<ImageVector, Color> = when (entry.status) {
    ActivityStatus.ERROR -> Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
    ActivityStatus.CONFLICT -> Icons.Rounded.WarningAmber to SyncStateAmber
    else -> if (entry.direction == ActivityDirection.INCOMING) {
        Icons.Rounded.ArrowDownward to MaterialTheme.colorScheme.primary
    } else {
        Icons.Rounded.ArrowUpward to MaterialTheme.colorScheme.tertiary
    }
}

private fun directionLabel(direction: ActivityDirection): Int = when (direction) {
    ActivityDirection.INCOMING -> R.string.activity_direction_incoming
    ActivityDirection.OUTGOING -> R.string.activity_direction_outgoing
}

private fun actionLabel(action: ActivityAction): Int = when (action) {
    ActivityAction.UPDATE -> R.string.activity_action_update
    ActivityAction.DELETE -> R.string.activity_action_delete
    ActivityAction.METADATA -> R.string.activity_action_metadata
}
