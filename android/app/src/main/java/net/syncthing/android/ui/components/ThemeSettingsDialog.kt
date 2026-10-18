package net.syncthing.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.ui.theme.AmoledColorScheme
import net.syncthing.android.ui.theme.AppTheme
import net.syncthing.android.ui.theme.EmeraldColorScheme
import net.syncthing.android.ui.theme.IndigoColorScheme
import net.syncthing.android.ui.theme.SyncSurfaceVariant
import net.syncthing.android.ui.theme.SyncTextPrimary
import net.syncthing.android.ui.theme.SyncTextSecondary
import net.syncthing.android.ui.theme.ThemeManager
import net.syncthing.android.ui.theme.VioletColorScheme

@Composable
fun ThemeSettingsDialog(
    onDismiss: () -> Unit
) {
    val currentTheme by ThemeManager.currentTheme.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Tema y Apariencia",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Selecciona el estilo visual para NeoSyncthing:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                AppTheme.values().forEach { theme ->
                    val isSelected = theme == currentTheme
                    ThemeOptionItem(
                        theme = theme,
                        isSelected = isSelected,
                        onSelect = {
                            ThemeManager.setTheme(theme)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "NeoSyncthing v${net.syncthing.android.BuildConfig.VERSION_NAME}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Aceptar",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun ThemeOptionItem(
    theme: AppTheme,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val previewColors = when (theme) {
        AppTheme.DYNAMIC -> listOf(Color(0xFF388BFD), Color(0xFF2EA043), Color(0xFF9E86FF))
        AppTheme.AMOLED -> listOf(AmoledColorScheme.primary, AmoledColorScheme.surface, AmoledColorScheme.surfaceVariant)
        AppTheme.INDIGO -> listOf(IndigoColorScheme.primary, IndigoColorScheme.surface, IndigoColorScheme.surfaceVariant)
        AppTheme.EMERALD -> listOf(EmeraldColorScheme.primary, EmeraldColorScheme.surface, EmeraldColorScheme.surfaceVariant)
        AppTheme.VIOLET -> listOf(VioletColorScheme.primary, VioletColorScheme.surface, VioletColorScheme.surfaceVariant)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicador de colores de previsualizacion
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(end = 10.dp)
        ) {
            previewColors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = theme.displayName,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = theme.description,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 14.sp
            )
        }

        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(18.dp)
                    .padding(start = 4.dp)
            )
        }
    }
}
