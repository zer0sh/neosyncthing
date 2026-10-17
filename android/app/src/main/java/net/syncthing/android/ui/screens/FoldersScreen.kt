package net.syncthing.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.ui.components.FolderCardFull
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.theme.SyncPrimary
import net.syncthing.android.ui.theme.SyncSurface
import net.syncthing.android.ui.theme.SyncTextPrimary
import net.syncthing.android.ui.theme.SyncTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    onAddFolderClick: () -> Unit = {}
) {
    val folders = listOf(
        UiFolder(
            id = "f1",
            name = "Documentos de Trabajo",
            path = "/storage/emulated/0/Trabajo",
            status = FolderSyncStatus.SYNCED,
            sharedWith = "2 dispositivos",
            size = "4.2 GB"
        ),
        UiFolder(
            id = "f2",
            name = "Fotos de Camara",
            path = "/storage/emulated/0/DCIM/Camera",
            status = FolderSyncStatus.SYNCING,
            progress = 25,
            speedText = "Subiendo 1.2 MB/s",
            sharedWith = "Servidor-NAS",
            size = "12.8 GB"
        ),
        UiFolder(
            id = "f3",
            name = "Musica",
            path = "/storage/emulated/0/Music",
            status = FolderSyncStatus.PAUSED,
            sharedWith = "Laptop-HP",
            size = "8.5 GB"
        ),
        UiFolder(
            id = "f4",
            name = "Descargas",
            path = "/storage/emulated/0/Download",
            status = FolderSyncStatus.SEND_ONLY,
            sharedWith = "Laptop-HP, Tablet",
            size = "1.5 GB"
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mis Carpetas",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledIconButton(
                        onClick = onAddFolderClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nueva Carpeta",
                            tint = MaterialTheme.colorScheme.onPrimary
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(folders) { folder ->
                FolderCardFull(folder = folder)
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
