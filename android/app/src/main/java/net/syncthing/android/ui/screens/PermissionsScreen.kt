package net.syncthing.android.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import net.syncthing.android.R
import net.syncthing.android.service.PermissionHelper
import net.syncthing.android.ui.theme.SyncStateAmber
import net.syncthing.android.ui.theme.SyncStateGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasStorage by remember { mutableStateOf(PermissionHelper.hasStoragePermission(context)) }
    var hasNotifications by remember { mutableStateOf(PermissionHelper.hasNotificationPermission(context)) }
    var isIgnoringBattery by remember { mutableStateOf(PermissionHelper.isIgnoringBatteryOptimizations(context)) }

    // Refrescar estado de permisos cuando la actividad vuelve a primer plano
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasStorage = PermissionHelper.hasStoragePermission(context)
                hasNotifications = PermissionHelper.hasNotificationPermission(context)
                isIgnoringBattery = PermissionHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.permissions_title),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta Hero: Manifiesto de privacidad y transparencia
            item(key = "privacy_manifest") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.permissions_zero_trust_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(R.string.permissions_zero_trust_desc),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Acceso a todos los archivos
            item(key = "perm_storage") {
                PermissionItemCard(
                    title = stringResource(R.string.permissions_storage_title),
                    manifestName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "MANAGE_EXTERNAL_STORAGE" else "READ/WRITE_EXTERNAL_STORAGE",
                    icon = Icons.Default.FolderShared,
                    isGranted = hasStorage,
                    grantedLabel = stringResource(R.string.permissions_storage_granted),
                    deniedLabel = stringResource(R.string.permissions_storage_denied),
                    explanation = stringResource(R.string.permissions_storage_explanation),
                    actionLabel = stringResource(R.string.permissions_storage_action),
                    onActionClick = {
                        try {
                            context.startActivity(PermissionHelper.createStorageSettingsIntent(context))
                        } catch (_: Exception) {
                            context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                        }
                    }
                )
            }

            // 2. Notificaciones persistentes
            item(key = "perm_notifications") {
                PermissionItemCard(
                    title = stringResource(R.string.permissions_notifications_title),
                    manifestName = "POST_NOTIFICATIONS / FOREGROUND_SERVICE",
                    icon = Icons.Default.Notifications,
                    isGranted = hasNotifications,
                    grantedLabel = stringResource(R.string.permissions_notifications_granted),
                    deniedLabel = stringResource(R.string.permissions_notifications_denied),
                    explanation = stringResource(R.string.permissions_notifications_explanation),
                    actionLabel = stringResource(R.string.permissions_notifications_action),
                    onActionClick = {
                        try {
                            context.startActivity(PermissionHelper.createNotificationSettingsIntent(context))
                        } catch (_: Exception) {
                            context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                        }
                    }
                )
            }

            // 3. Optimizacion de bateria
            item(key = "perm_battery") {
                PermissionItemCard(
                    title = stringResource(R.string.permissions_battery_title),
                    manifestName = "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                    icon = Icons.Default.BatteryAlert,
                    isGranted = isIgnoringBattery,
                    grantedLabel = stringResource(R.string.permissions_battery_granted),
                    deniedLabel = stringResource(R.string.permissions_battery_denied),
                    explanation = stringResource(R.string.permissions_battery_explanation),
                    actionLabel = if (isIgnoringBattery) stringResource(R.string.permissions_battery_action_configured) else stringResource(R.string.permissions_battery_action_request),
                    onActionClick = {
                        try {
                            context.startActivity(PermissionHelper.createBatteryOptimizationIntent(context))
                        } catch (_: Exception) {
                            context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                        }
                    }
                )
            }

            // 4. Red e Internet
            item(key = "perm_network") {
                PermissionItemCard(
                    title = stringResource(R.string.permissions_network_title),
                    manifestName = "INTERNET / ACCESS_NETWORK_STATE / ACCESS_WIFI_STATE",
                    icon = Icons.Default.Wifi,
                    isGranted = true,
                    grantedLabel = stringResource(R.string.permissions_status_auto_granted),
                    deniedLabel = "",
                    explanation = stringResource(R.string.permissions_network_explanation),
                    actionLabel = null,
                    onActionClick = null
                )
            }

            // 5. Arranque automatico
            item(key = "perm_boot") {
                PermissionItemCard(
                    title = stringResource(R.string.permissions_boot_title),
                    manifestName = "RECEIVE_BOOT_COMPLETED",
                    icon = Icons.Default.PowerSettingsNew,
                    isGranted = true,
                    grantedLabel = stringResource(R.string.permissions_status_auto_granted),
                    deniedLabel = "",
                    explanation = stringResource(R.string.permissions_boot_explanation),
                    actionLabel = null,
                    onActionClick = null
                )
            }

            // Boton inferior para abrir Ajustes de Sistema de la App
            item(key = "app_settings_button") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.permissions_open_app_settings),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    title: String,
    manifestName: String,
    icon: ImageVector,
    isGranted: Boolean,
    grantedLabel: String,
    deniedLabel: String,
    explanation: String,
    actionLabel: String?,
    onActionClick: (() -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(
            1.dp,
            if (isGranted) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Fila superior: Icono, Titulo y Chip de estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = manifestName,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                // Chip de estado
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isGranted) SyncStateGreen.copy(alpha = 0.15f)
                            else SyncStateAmber.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isGranted) SyncStateGreen else SyncStateAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isGranted) grantedLabel else deniedLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isGranted) SyncStateGreen else SyncStateAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Explicacion tecnica
            Text(
                text = explanation,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Boton de accion (si aplica)
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isGranted) {
                        OutlinedButton(
                            onClick = onActionClick,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = actionLabel, fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = onActionClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(text = actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
