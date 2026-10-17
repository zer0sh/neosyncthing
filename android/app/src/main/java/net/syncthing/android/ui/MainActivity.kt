package net.syncthing.android.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import net.syncthing.android.ui.screens.DashboardScreen
import net.syncthing.android.ui.theme.SyncthingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SyncthingTheme {
                DashboardScreen()
            }
        }
    }
}
