package net.syncthing.android.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import net.syncthing.android.service.ServiceState
import net.syncthing.android.ui.theme.SyncStateRed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.BuildConfig
import net.syncthing.android.R
import net.syncthing.android.service.PermissionHelper
import net.syncthing.android.service.SyncthingRunner
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.components.EngineAlertBanner
import net.syncthing.android.ui.components.LogViewerDialog
import net.syncthing.android.ui.components.SettingsDialog
import net.syncthing.android.ui.theme.AppTheme
import net.syncthing.android.ui.theme.previewColors
import net.syncthing.android.ui.theme.SyncStateAmber
import net.syncthing.android.ui.theme.SyncStateGreen
import net.syncthing.android.ui.theme.SyncStateGray
import net.syncthing.android.ui.theme.ThemeManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    localDeviceName: String = "",
    ignoredFolders: List<net.syncthing.android.ui.models.UiIgnoredFolder> = emptyList(),
    onUpdateDeviceName: (String) -> Unit = {},
    onUnignoreFolder: (deviceId: String, folderId: String) -> Unit = { _, _ -> },
    onLoadDaemonOptions: suspend () -> net.syncthing.android.data.models.DaemonOptions? = { null },
    onSaveDaemonOptions: suspend (net.syncthing.android.data.models.DaemonOptions) -> Boolean = { false },
    onPerformancePrefsChanged: () -> Unit = {},
    onNavigateToPermissions: () -> Unit
) {
    val context = LocalContext.current
    val runner = remember { SyncthingRunner(context) }
    val currentTheme by ThemeManager.currentTheme.collectAsState()
    val serviceState by SyncthingService.serviceState.collectAsState()
    val systemStatus by SyncthingService.systemStatus.collectAsState()
    val lastErrorMessage by SyncthingService.lastErrorMessage.collectAsState()
    val activePort by SyncthingService.activePort.collectAsState()
    val fallbackPort = remember { runner.getPort() }
    val webPort = activePort ?: fallbackPort
    val coroutineScope = rememberCoroutineScope()

    var editedDeviceName by remember(localDeviceName) { mutableStateOf(localDeviceName) }
    var isSavingName by remember { mutableStateOf(false) }

    var isCheckingHealth by remember { mutableStateOf(false) }
    var healthCheckResult by remember { mutableStateOf<String?>(null) }
    var healthCheckOk by remember { mutableStateOf<Boolean?>(null) }

    var showPortDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }

    val sharedPrefs = remember {
        context.getSharedPreferences("neosyncthing_prefs", Context.MODE_PRIVATE)
    }

    var syncWifiOnly by remember {
        mutableStateOf(sharedPrefs.getBoolean("sync_wifi_only", false))
    }
    var syncChargingOnly by remember {
        mutableStateOf(sharedPrefs.getBoolean("sync_charging_only", false))
    }

    // Perfiles y conmutadores de rendimiento
    var perfFsWatcher by remember {
        mutableStateOf(sharedPrefs.getBoolean("perf_fs_watcher", true))
    }
    var perfLocalAnnounce by remember {
        mutableStateOf(sharedPrefs.getBoolean("perf_local_announce", true))
    }
    var perfLiveHistory by remember {
        mutableStateOf(sharedPrefs.getBoolean("perf_live_history", false))
    }
    var perfGlobalStats by remember {
        mutableStateOf(sharedPrefs.getBoolean("perf_global_stats", true))
    }
    var perfAnimations by remember {
        mutableStateOf(sharedPrefs.getBoolean("perf_animations", true))
    }

    fun computePreset(fs: Boolean, local: Boolean, hist: Boolean, stats: Boolean, anim: Boolean): String =
        net.syncthing.android.data.PerformancePrefs.computePreset(fs, local, hist, stats, anim)

    var activePreset by remember {
        mutableStateOf(
            sharedPrefs.getString("perf_preset", null) ?: computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
        )
    }

    fun applyPreset(presetKey: String) {
        activePreset = presetKey
        when (presetKey) {
            "survival" -> {
                perfFsWatcher = false
                perfLocalAnnounce = false
                perfLiveHistory = false
                perfGlobalStats = false
                perfAnimations = false
            }
            "balanced" -> {
                perfFsWatcher = true
                perfLocalAnnounce = true
                perfLiveHistory = false
                perfGlobalStats = true
                perfAnimations = true
            }
            "titan" -> {
                perfFsWatcher = true
                perfLocalAnnounce = true
                perfLiveHistory = true
                perfGlobalStats = true
                perfAnimations = true
            }
        }
        sharedPrefs.edit()
            .putString("perf_preset", presetKey)
            .putBoolean("perf_fs_watcher", perfFsWatcher)
            .putBoolean("perf_local_announce", perfLocalAnnounce)
            .putBoolean("perf_live_history", perfLiveHistory)
            .putBoolean("perf_global_stats", perfGlobalStats)
            .putBoolean("perf_animations", perfAnimations)
            .apply()
        onPerformancePrefsChanged()
    }

    val hasStorage = PermissionHelper.hasStoragePermission(context)
    val hasNotifications = PermissionHelper.hasNotificationPermission(context)
    val isBatteryExempt = PermissionHelper.isIgnoringBatteryOptimizations(context)

    var expandedSections by remember {
        mutableStateOf(setOf<String>())
    }
    val toggleSection: (String) -> Unit = { sectionKey ->
        expandedSections = if (expandedSections.contains(sectionKey)) {
            expandedSections - sectionKey
        } else {
            expandedSections + sectionKey
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.tab_settings),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "engine_alert_banner") {
                EngineAlertBanner(
                    serviceState = serviceState,
                    errorMessage = lastErrorMessage,
                    onStartService = { SyncthingService.start(context) },
                    onDiagnosticsClick = { showLogDialog = true }
                )
            }

            // =========================================================================
            // CATEGORIA 1: TRANSPARENCIA Y PRIVACIDAD
            // =========================================================================
            item(key = "section_privacy_hero") {
                val isExpanded = expandedSections.contains("privacy")
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_privacy_title),
                    subtitle = stringResource(
                        R.string.settings_privacy_subtitle,
                        if (hasStorage && hasNotifications && isBatteryExempt) stringResource(R.string.settings_privacy_permissions_all_granted)
                        else stringResource(R.string.settings_privacy_permissions_pending)
                    ),
                    icon = Icons.Default.Security,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("privacy") }
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_privacy_description),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Resumen de estado de permisos
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PermissionStatusBadge(
                                label = stringResource(R.string.settings_privacy_badge_files),
                                isOk = hasStorage,
                                modifier = Modifier.weight(1f)
                            )
                            PermissionStatusBadge(
                                label = stringResource(R.string.settings_privacy_badge_notifications),
                                isOk = hasNotifications,
                                modifier = Modifier.weight(1f)
                            )
                            PermissionStatusBadge(
                                label = stringResource(R.string.settings_privacy_badge_battery),
                                isOk = isBatteryExempt,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Boton de redireccion a la seccion dedicada de Permisos
                        Button(
                            onClick = onNavigateToPermissions,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.settings_privacy_view_permissions),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CATEGORIA 2: IDENTIDAD DEL DISPOSITIVO
            // =========================================================================
            item(key = "section_device_name") {
                val isExpanded = expandedSections.contains("device_name")
                val currentDisplayName = editedDeviceName.ifBlank { localDeviceName.ifBlank { stringResource(R.string.settings_device_name_unset) } }
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_device_title),
                    subtitle = stringResource(R.string.settings_device_subtitle, currentDisplayName),
                    icon = Icons.Default.Badge,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("device_name") }
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_device_name_label),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_device_name_desc),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = editedDeviceName,
                                onValueChange = { editedDeviceName = it },
                                placeholder = { Text(stringResource(R.string.settings_device_name_hint)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = {
                                    val trimmed = editedDeviceName.trim()
                                    if (trimmed.isNotEmpty() && trimmed != localDeviceName) {
                                        isSavingName = true
                                        onUpdateDeviceName(trimmed)
                                        isSavingName = false
                                    }
                                },
                                enabled = editedDeviceName.trim().isNotEmpty() && editedDeviceName.trim() != localDeviceName && !isSavingName,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.action_save),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // CATEGORIA 3: TEMA Y APARIENCIA
            // =========================================================================
            item(key = "section_themes") {
                val isExpanded = expandedSections.contains("themes")
                SettingsCategoryCard(
                    title = stringResource(R.string.action_theme),
                    subtitle = stringResource(R.string.settings_theme_subtitle, stringResource(currentTheme.displayNameRes)),
                    icon = Icons.Default.Palette,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("themes") }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppTheme.entries.forEach { theme ->
                            ThemeSelectionRow(
                                theme = theme,
                                isSelected = theme == currentTheme,
                                onSelect = { ThemeManager.setTheme(theme) }
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        var forceEnglish by remember {
                            mutableStateOf(sharedPrefs.getBoolean("force_english", false))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_theme_force_english_title),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_theme_force_english_desc),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = forceEnglish,
                                onCheckedChange = { checked ->
                                    forceEnglish = checked
                                    sharedPrefs.edit().putBoolean("force_english", checked).apply()
                                    net.syncthing.android.SyncthingApp.instance.applyAppLocale(context)
                                    Toast.makeText(context, context.getString(if (checked) R.string.settings_theme_force_english_on_toast else R.string.settings_theme_force_english_off_toast), Toast.LENGTH_SHORT).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CATEGORIA 4: REGLAS DE SINCRONIZACION
            // =========================================================================
            item(key = "section_rules") {
                val isExpanded = expandedSections.contains("rules")
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_rules_title),
                    subtitle = stringResource(R.string.settings_rules_subtitle),
                    icon = Icons.Default.Tune,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("rules") }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Switch 1: Solo Wi-Fi
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_rules_wifi_only_title),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_rules_wifi_only_desc),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = syncWifiOnly,
                                onCheckedChange = { checked ->
                                    syncWifiOnly = checked
                                    sharedPrefs.edit().putBoolean("sync_wifi_only", checked).apply()
                                    net.syncthing.android.service.SyncthingService.checkRules(context)
                                    Toast.makeText(context, context.getString(if (checked) R.string.settings_rules_wifi_only_enabled else R.string.settings_rules_wifi_only_disabled), Toast.LENGTH_SHORT).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Switch 2: Solo al cargar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryChargingFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_rules_charging_only_title),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_rules_charging_only_desc),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = syncChargingOnly,
                                onCheckedChange = { checked ->
                                    syncChargingOnly = checked
                                    sharedPrefs.edit().putBoolean("sync_charging_only", checked).apply()
                                    net.syncthing.android.service.SyncthingService.checkRules(context)
                                    Toast.makeText(context, context.getString(if (checked) R.string.settings_rules_charging_only_enabled else R.string.settings_rules_charging_only_disabled), Toast.LENGTH_SHORT).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CATEGORIA: RED DEL MOTOR (/rest/config/options)
            // =========================================================================
            item(key = "section_daemon_network") {
                val isExpanded = expandedSections.contains("daemon_network")
                SettingsCategoryCard(
                    title = stringResource(R.string.network_section_title),
                    subtitle = stringResource(R.string.network_section_subtitle),
                    icon = Icons.Default.Wifi,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("daemon_network") }
                ) {
                    net.syncthing.android.ui.components.DaemonNetworkSettings(
                        isEngineActive = serviceState == ServiceState.ACTIVE,
                        onLoad = onLoadDaemonOptions,
                        onSave = { options ->
                            val ok = onSaveDaemonOptions(options)
                            if (ok && perfLocalAnnounce != options.localAnnounceEnabled) {
                                perfLocalAnnounce = options.localAnnounceEnabled
                                activePreset = computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
                                sharedPrefs.edit().putString("perf_preset", activePreset).apply()
                            }
                            ok
                        }
                    )
                }
            }

            // =========================================================================
            // CATEGORIA 5: PERFILES DE RENDIMIENTO
            // =========================================================================
            item(key = "section_performance_profiles") {
                val isExpanded = expandedSections.contains("performance_profiles")
                val presetLabel = when (activePreset) {
                    "survival" -> stringResource(R.string.settings_perf_mode_survival)
                    "balanced" -> stringResource(R.string.settings_perf_mode_balanced)
                    "titan" -> stringResource(R.string.settings_perf_mode_titan)
                    else -> stringResource(R.string.settings_perf_mode_custom)
                }
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_perf_title),
                    subtitle = stringResource(R.string.settings_perf_subtitle, presetLabel),
                    icon = Icons.Default.Tune,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("performance_profiles") }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_perf_description),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Fila de selección rápida de Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "survival" to stringResource(R.string.settings_perf_preset_survival),
                                "balanced" to stringResource(R.string.settings_perf_preset_balanced),
                                "titan" to stringResource(R.string.settings_perf_preset_titan)
                            ).forEach { (key, label) ->
                                val isSelected = activePreset == key
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { applyPreset(key) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (activePreset == "custom") {
                            Text(
                                text = stringResource(R.string.settings_perf_custom_active),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        // Switch 1: Monitoreo en disco en tiempo real (fsWatcher)
                        PerformanceToggleRow(
                            title = stringResource(R.string.settings_perf_fs_watcher_title),
                            description = stringResource(R.string.settings_perf_fs_watcher_desc),
                            checked = perfFsWatcher,
                            onCheckedChange = { checked ->
                                perfFsWatcher = checked
                                sharedPrefs.edit().putBoolean("perf_fs_watcher", checked).apply()
                                activePreset = computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
                                sharedPrefs.edit().putString("perf_preset", activePreset).apply()
                                onPerformancePrefsChanged()
                            }
                        )

                        // Switch 2: Busqueda continua en red local (localAnnounce)
                        PerformanceToggleRow(
                            title = stringResource(R.string.settings_perf_local_announce_title),
                            description = stringResource(R.string.settings_perf_local_announce_desc),
                            checked = perfLocalAnnounce,
                            onCheckedChange = { checked ->
                                perfLocalAnnounce = checked
                                sharedPrefs.edit().putBoolean("perf_local_announce", checked).apply()
                                activePreset = computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
                                sharedPrefs.edit().putString("perf_preset", activePreset).apply()
                                onPerformancePrefsChanged()
                            }
                        )

                        // Switch 3: Registro de transferencias en vivo
                        PerformanceToggleRow(
                            title = stringResource(R.string.settings_perf_live_history_title),
                            description = stringResource(R.string.settings_perf_live_history_desc),
                            checked = perfLiveHistory,
                            onCheckedChange = { checked ->
                                perfLiveHistory = checked
                                sharedPrefs.edit().putBoolean("perf_live_history", checked).apply()
                                activePreset = computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
                                sharedPrefs.edit().putString("perf_preset", activePreset).apply()
                            }
                        )

                        // Switch 4: Estadisticas globales del Home
                        PerformanceToggleRow(
                            title = stringResource(R.string.settings_perf_global_stats_title),
                            description = stringResource(R.string.settings_perf_global_stats_desc),
                            checked = perfGlobalStats,
                            onCheckedChange = { checked ->
                                perfGlobalStats = checked
                                sharedPrefs.edit().putBoolean("perf_global_stats", checked).apply()
                                activePreset = computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
                                sharedPrefs.edit().putString("perf_preset", activePreset).apply()
                            }
                        )

                        // Switch 5: Animaciones de interfaz
                        PerformanceToggleRow(
                            title = stringResource(R.string.settings_perf_animations_title),
                            description = stringResource(R.string.settings_perf_animations_desc),
                            checked = perfAnimations,
                            onCheckedChange = { checked ->
                                perfAnimations = checked
                                sharedPrefs.edit().putBoolean("perf_animations", checked).apply()
                                activePreset = computePreset(perfFsWatcher, perfLocalAnnounce, perfLiveHistory, perfGlobalStats, perfAnimations)
                                sharedPrefs.edit().putString("perf_preset", activePreset).apply()
                            }
                        )
                    }
                }
            }

            // =========================================================================
            // CATEGORIA 6: CARPETAS IGNORADAS
            // =========================================================================
            item(key = "section_ignored_folders") {
                val isExpanded = expandedSections.contains("ignored_folders")
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_ignored_title),
                    subtitle = if (ignoredFolders.isEmpty()) stringResource(R.string.settings_ignored_none) else pluralStringResource(R.plurals.settings_ignored_count, ignoredFolders.size, ignoredFolders.size),
                    icon = Icons.Default.Security,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("ignored_folders") }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (ignoredFolders.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_ignored_empty),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            ignoredFolders.forEach { ignored ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ignored.folderId,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.invite_folder_offered_by, ignored.deviceName),
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Button(
                                            onClick = { onUnignoreFolder(ignored.deviceId, ignored.folderId) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.settings_ignored_restore),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // CATEGORIA 6: MOTOR SYNCTHING
            // =========================================================================
            item(key = "section_engine") {
                val isExpanded = expandedSections.contains("engine")
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_engine_title),
                    subtitle = when (serviceState) {
                        ServiceState.ACTIVE -> stringResource(R.string.settings_engine_subtitle_active, runner.getPort())
                        ServiceState.STARTING -> stringResource(R.string.settings_engine_subtitle_starting)
                        ServiceState.STOPPING -> stringResource(R.string.settings_engine_subtitle_stopping)
                        ServiceState.STOPPED -> stringResource(R.string.settings_engine_subtitle_stopped)
                        ServiceState.ERROR -> stringResource(R.string.settings_engine_subtitle_error)
                    },
                    icon = Icons.Default.Memory,
                    isExpanded = isExpanded,
                    onToggle = { toggleSection("engine") }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                            // 1. MONITOR DE ESTADO EN VIVO
                            val (badgeBg, badgeBorder, badgeText, badgeIcon, stateTitle, stateDesc) = when (serviceState) {
                                ServiceState.ACTIVE -> StateDisplay(
                                    bg = Color(0xFF132B1B),
                                    border = SyncStateGreen,
                                    text = Color(0xFF7EE787),
                                    icon = Icons.Default.CheckCircle,
                                    title = stringResource(R.string.settings_engine_state_active_title),
                                    desc = stringResource(R.string.settings_engine_state_active_desc, runner.getPort())
                                )
                                ServiceState.STARTING -> StateDisplay(
                                    bg = Color(0xFF382D13),
                                    border = SyncStateAmber,
                                    text = Color(0xFFFFD166),
                                    icon = Icons.Default.Refresh,
                                    title = stringResource(R.string.settings_engine_state_starting_title),
                                    desc = stringResource(R.string.settings_engine_state_starting_desc)
                                )
                                ServiceState.STOPPING -> StateDisplay(
                                    bg = Color(0xFF382D13),
                                    border = SyncStateAmber,
                                    text = Color(0xFFFFD166),
                                    icon = Icons.Default.Refresh,
                                    title = stringResource(R.string.settings_engine_state_stopping_title),
                                    desc = stringResource(R.string.settings_engine_state_stopping_desc)
                                )
                                ServiceState.ERROR -> StateDisplay(
                                    bg = Color(0xFF381014),
                                    border = Color(0xFFF85149),
                                    text = Color(0xFFFF9492),
                                    icon = Icons.Default.Warning,
                                    title = stringResource(R.string.settings_engine_state_error_title),
                                    desc = stringResource(R.string.settings_engine_state_error_desc)
                                )
                                ServiceState.STOPPED -> StateDisplay(
                                    bg = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = SyncStateGray,
                                    text = MaterialTheme.colorScheme.onSurfaceVariant,
                                    icon = Icons.Default.PowerSettingsNew,
                                    title = stringResource(R.string.settings_engine_state_stopped_title),
                                    desc = stringResource(R.string.settings_engine_state_stopped_desc)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = badgeBg,
                                border = BorderStroke(1.dp, badgeBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = badgeIcon,
                                            contentDescription = null,
                                            tint = badgeBorder,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stateTitle,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = badgeText,
                                            letterSpacing = 0.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = stateDesc,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )

                                    if (serviceState == ServiceState.STARTING) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = SyncStateAmber
                                        )
                                    }

                                    if (serviceState == ServiceState.ERROR && !lastErrorMessage.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF220A0C),
                                            border = BorderStroke(1.dp, Color(0xFFF85149).copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = stringResource(R.string.settings_engine_error_cause, lastErrorMessage.orEmpty()),
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = Color(0xFFFFB4AB),
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }

                                    if (serviceState == ServiceState.ACTIVE && systemStatus != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Uptime: ${formatUptime(systemStatus?.uptime)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = "RAM: ${(systemStatus?.alloc ?: 0L) / (1024 * 1024)} MB",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = "Sys: ${(systemStatus?.sys ?: 0L) / (1024 * 1024)} MB",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. BOTON DE ACCION INMEDIATA SEGUN ESTADO
                            if (serviceState == ServiceState.ERROR || serviceState == ServiceState.STOPPED) {
                                Button(
                                    onClick = {
                                        Toast.makeText(context, context.getString(R.string.settings_engine_starting_toast), Toast.LENGTH_SHORT).show()
                                        SyncthingService.start(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (serviceState == ServiceState.ERROR) Color(0xFFF85149) else MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = if (serviceState == ServiceState.ERROR) Icons.Default.Refresh else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (serviceState == ServiceState.ERROR) stringResource(R.string.settings_engine_retry_start) else stringResource(R.string.settings_engine_start),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            // 3. HERRAMIENTA DE TEST DIAGNOSTICO EN VIVO (PING HTTP)
                            Column {
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            isCheckingHealth = true
                                            healthCheckResult = null
                                            val start = System.currentTimeMillis()
                                            val ok = SyncthingService.apiInstance.ping()
                                            val duration = System.currentTimeMillis() - start
                                            isCheckingHealth = false
                                            healthCheckOk = ok
                                            healthCheckResult = if (ok) {
                                                context.getString(R.string.settings_engine_health_ok, duration)
                                            } else {
                                                context.getString(R.string.settings_engine_health_failed, runner.getPort(), duration)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !isCheckingHealth
                                ) {
                                    if (isCheckingHealth) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.settings_engine_health_checking), fontSize = 12.sp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.NetworkCheck,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.settings_engine_health_check), fontSize = 12.sp)
                                    }
                                }

                                if (healthCheckResult != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val isOk = healthCheckOk == true
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isOk) Color(0xFF132B1B) else Color(0xFF381014),
                                        border = BorderStroke(1.dp, if (isOk) SyncStateGreen else Color(0xFFF85149)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = if (isOk) SyncStateGreen else Color(0xFFF85149),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = healthCheckResult ?: "",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = if (isOk) Color(0xFF7EE787) else Color(0xFFFF9492)
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. FICHA TECNICA NATIVA
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.settings_engine_specs_title),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.settings_engine_specs_body, "Syncthing Core v2.1.7 (Go 1.26.2)", webPort),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            // 5. BOTONES DE ACCION TECNICA (PUERTO Y LOG)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showPortDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.settings_engine_configure_port), fontSize = 12.sp)
                                }

                                FilledTonalButton(
                                    onClick = { showLogDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.settings_engine_view_logs), fontSize = 12.sp)
                                }
                            }

                            // 6. BOTONES REINICIAR Y APAGAR (CUANDO ESTA ACTIVO O INICIANDO)
                            if (serviceState == ServiceState.ACTIVE || serviceState == ServiceState.STARTING) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            Toast.makeText(context, context.getString(R.string.settings_engine_restarting_toast), Toast.LENGTH_SHORT).show()
                                            SyncthingService.restart(context)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.settings_engine_restart), fontSize = 12.sp)
                                    }

                                    val isServiceActive = serviceState == ServiceState.ACTIVE || serviceState == ServiceState.STARTING
                                    OutlinedButton(
                                        onClick = {
                                            if (isServiceActive) {
                                                SyncthingService.stop(context)
                                                Toast.makeText(context, context.getString(R.string.settings_engine_service_stopped_toast), Toast.LENGTH_SHORT).show()
                                            } else {
                                                SyncthingService.start(context)
                                                Toast.makeText(context, context.getString(R.string.settings_engine_service_starting_toast), Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = if (isServiceActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isServiceActive) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (isServiceActive) Icons.Default.PowerSettingsNew else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = if (isServiceActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isServiceActive) stringResource(R.string.settings_engine_stop_service) else stringResource(R.string.settings_engine_start_service),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            // Footer con version
            item(key = "settings_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NeoSyncthing v${BuildConfig.VERSION_NAME}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_footer_tagline),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }

    if (showPortDialog) {
        SettingsDialog(
            currentPort = webPort,
            onSavePort = { newPort ->
                runner.setPort(newPort)
                Toast.makeText(context, context.getString(R.string.settings_port_updated_toast, newPort), Toast.LENGTH_SHORT).show()
                SyncthingService.restart(context)
            },
            onRestartDaemon = {
                Toast.makeText(context, context.getString(R.string.settings_restarting_syncthing_toast), Toast.LENGTH_SHORT).show()
                SyncthingService.restart(context)
            },
            onDismissRequest = { showPortDialog = false }
        )
    }

    if (showLogDialog) {
        LogViewerDialog(
            onDismissRequest = { showLogDialog = false }
        )
    }
}

@Composable
private fun PermissionStatusBadge(
    label: String,
    isOk: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isOk) SyncStateGreen.copy(alpha = 0.12f) else SyncStateAmber.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isOk) SyncStateGreen else SyncStateAmber,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isOk) SyncStateGreen else SyncStateAmber
            )
        }
    }
}

@Composable
private fun ThemeSelectionRow(
    theme: AppTheme,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val previewColors = theme.previewColors()

    val isAmoled = theme == AppTheme.AMOLED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .border(
                1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color.Transparent,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicador de colores de muestra
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(end = 12.dp)
        ) {
            previewColors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(theme.displayNameRes),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isAmoled) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_pure_oled_badge),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = stringResource(theme.descriptionRes),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }

        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(20.dp)
                    .padding(start = 4.dp)
            )
        }
    }
}

private data class StateDisplay(
    val bg: Color,
    val border: Color,
    val text: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val desc: String
)

private fun formatUptime(seconds: Long?): String {
    if (seconds == null || seconds <= 0) return "--"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m ${secs}s"
}

@Composable
private fun SettingsCategoryCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(
            1.dp,
            if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isExpanded) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isExpanded) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) stringResource(R.string.settings_collapse) else stringResource(R.string.settings_expand),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Box(modifier = Modifier.padding(16.dp)) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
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


