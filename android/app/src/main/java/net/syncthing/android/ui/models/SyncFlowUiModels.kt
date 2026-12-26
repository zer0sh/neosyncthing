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
    val size: String,
    val lastSyncTime: String = "",
    val lastSyncEpochMs: Long = 0L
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
    val isPaused: Boolean = false,
    val autoAcceptFolders: Boolean = false
)

@Immutable
data class UiGlobalStats(
    val linkedDevices: Int = 0,
    val sharedFolders: Int = 0,
    val totalFiles: Long = 0,
    val totalSizeBytes: Long = 0
)

@Immutable
data class UiIgnoredFolder(
    val folderId: String,
    val deviceId: String,
    val deviceName: String,
    val time: String = ""
)

@Immutable
data class UiConflictFile(
    val file: java.io.File,
    val folderId: String,
    val name: String,
    val relativePath: String,
    val sizeText: String,
    val lastModifiedText: String
)

@Immutable
data class UiTrashItem(
    val file: java.io.File,
    val folderId: String,
    val name: String,
    val relativePath: String,
    val originalRelativePath: String,
    val sizeText: String,
    val lastModifiedText: String
)

enum class NeedState { DOWNLOADING, QUEUED, PENDING }

@Immutable
data class UiNeededFile(
    val name: String,
    val relativePath: String,
    val sizeText: String,
    val state: NeedState,
    val isDelete: Boolean
)


