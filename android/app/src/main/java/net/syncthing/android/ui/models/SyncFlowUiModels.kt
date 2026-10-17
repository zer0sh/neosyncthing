package net.syncthing.android.ui.models

import androidx.compose.runtime.Immutable

enum class FolderSyncStatus {
    SYNCED,
    SYNCING,
    PAUSED,
    SEND_ONLY,
    RECEIVE_ONLY
}

@Immutable
data class UiFolder(
    val id: String,
    val name: String,
    val path: String,
    val status: FolderSyncStatus,
    val progress: Int = 100,
    val speedText: String = "",
    val sharedWith: String,
    val size: String
)

enum class DeviceType {
    LAPTOP,
    SERVER,
    PHONE,
    TABLET
}

@Immutable
data class UiDevice(
    val id: String,
    val name: String,
    val type: DeviceType,
    val isLocal: Boolean = false,
    val isOnline: Boolean = true,
    val statusText: String? = null,
    val ipAddress: String,
    val lastSyncText: String,
    val sharedFoldersCount: Int = 0,
    val isPaused: Boolean = false
)

@Immutable
data class UiHistoryItem(
    val id: String,
    val fileName: String,
    val folderName: String,
    val deviceName: String,
    val timeAgo: String,
    val size: String,
    val isUpload: Boolean
)
