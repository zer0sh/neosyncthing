package net.syncthing.android.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import net.syncthing.android.service.ServiceState
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.components.SyncFlowNavBar
import net.syncthing.android.ui.components.SyncFlowTab
import net.syncthing.android.ui.screens.DevicesScreen
import net.syncthing.android.ui.screens.FoldersScreen
import net.syncthing.android.ui.screens.HistoryScreen
import net.syncthing.android.ui.screens.HomeScreen
import net.syncthing.android.ui.theme.SyncSurface
import net.syncthing.android.ui.theme.SyncthingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SyncthingTheme {
                MainAppContainer()
            }
        }
    }
}

@Composable
fun MainAppContainer() {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(SyncFlowTab.HOME) }

    val serviceState by SyncthingService.serviceState.collectAsState()
    val isRunning = serviceState == ServiceState.ACTIVE || serviceState == ServiceState.STARTING

    Scaffold(
        bottomBar = {
            SyncFlowNavBar(
                selectedTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        },
        containerColor = SyncSurface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                SyncFlowTab.HOME -> {
                    HomeScreen(
                        isSyncing = isRunning,
                        progress = if (isRunning) 84 else 0,
                        speedText = if (isRunning) "1.2 MB/s" else "0 KB/s",
                        onToggleSync = {
                            if (isRunning) {
                                SyncthingService.stop(context)
                            } else {
                                SyncthingService.start(context)
                            }
                        },
                        onAddDeviceClick = {
                            currentTab = SyncFlowTab.DEVICES
                        }
                    )
                }
                SyncFlowTab.FOLDERS -> {
                    FoldersScreen()
                }
                SyncFlowTab.DEVICES -> {
                    DevicesScreen()
                }
                SyncFlowTab.HISTORY -> {
                    HistoryScreen()
                }
            }
        }
    }
}
