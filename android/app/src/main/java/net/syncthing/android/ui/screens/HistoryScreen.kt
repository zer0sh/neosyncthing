package net.syncthing.android.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.ui.models.UiHistoryItem
import net.syncthing.android.ui.theme.SyncCardBorder
import net.syncthing.android.ui.theme.SyncPrimary
import net.syncthing.android.ui.theme.SyncStateGreen
import net.syncthing.android.ui.theme.SyncSurface
import net.syncthing.android.ui.theme.SyncSurfaceVariant
import net.syncthing.android.ui.theme.SyncTextPrimary
import net.syncthing.android.ui.theme.SyncTextSecondary
import net.syncthing.android.ui.theme.SyncTextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen() {
    val historyItems = listOf(
        UiHistoryItem(
            id = "h1",
            fileName = "informe_financiero_octubre.pdf",
            folderName = "Documentos de Trabajo",
            deviceName = "Laptop-HP",
            timeAgo = "Hace 3 min",
            size = "2.4 MB",
            isUpload = false
        ),
        UiHistoryItem(
            id = "h2",
            fileName = "IMG_20261017_123510.jpg",
            folderName = "Fotos de Camara",
            deviceName = "Servidor-NAS",
            timeAgo = "Hace 12 min",
            size = "4.8 MB",
            isUpload = true
        ),
        UiHistoryItem(
            id = "h3",
            fileName = "presentation_final_v2.pptx",
            folderName = "Documentos de Trabajo",
            deviceName = "Tablet-Trabajo",
            timeAgo = "Hace 45 min",
            size = "18.2 MB",
            isUpload = false
        ),
        UiHistoryItem(
            id = "h4",
            fileName = "podcast_syncflow_ep14.mp3",
            folderName = "Musica",
            deviceName = "Laptop-HP",
            timeAgo = "Ayer a las 21:10",
            size = "64.0 MB",
            isUpload = true
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Historial",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Limpiar Historial",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(historyItems) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.isUpload) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = if (item.isUpload) SyncPrimary else SyncStateGreen,
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.fileName,
                                color = SyncTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${item.folderName} · ${item.deviceName} · ${item.timeAgo}",
                                color = SyncTextTertiary,
                                fontSize = 12.sp
                            )
                        }

                        Text(
                            text = item.size,
                            color = SyncTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
