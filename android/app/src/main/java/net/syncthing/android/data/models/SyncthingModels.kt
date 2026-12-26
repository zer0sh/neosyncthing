package net.syncthing.android.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SystemStatus(
    val myID: String = "",
    val alloc: Long = 0,
    val sys: Long = 0,
    val uptime: Long = 0,
    val version: String = "",
    val tilde: String = ""
)

@Serializable
data class SystemConfig(
    val folders: List<FolderConfig> = emptyList(),
    val devices: List<DeviceConfig> = emptyList(),
    val remoteIgnoredDevices: List<IgnoredDeviceEntry> = emptyList()
)

@Serializable
data class IgnoredDeviceEntry(
    val deviceID: String = "",
    val time: String = ""
)

@Serializable
data class IgnoredFolderEntry(
    val id: String = "",
    val time: String = "",
    val label: String = ""
)

@Serializable
data class FolderVersioningConfig(
    val type: String = "", // "", "trashcan", "simple", "staggered"
    val params: Map<String, String> = emptyMap(),
    val cleanupIntervalS: Long = 3600
)

@Serializable
data class FolderConfig(
    val id: String,
    val label: String = "",
    val path: String,
    val type: String = "sendreceive", // sendreceive, sendonly, receiveonly
    val paused: Boolean = false,
    val ignorePerms: Boolean = true,
    val fsWatcherEnabled: Boolean = true,
    val devices: List<FolderDevice> = emptyList(),
    val versioning: FolderVersioningConfig = FolderVersioningConfig()
)

@Serializable
data class FolderDevice(
    val deviceID: String
)

@Serializable
data class DeviceConfig(
    val deviceID: String,
    val name: String = "",
    val addresses: List<String> = emptyList(),
    val paused: Boolean = false,
    val ignoredFolders: List<IgnoredFolderEntry> = emptyList(),
    val autoAcceptFolders: Boolean = false
)

@Serializable
data class ConnectionsResponse(
    val total: ConnectionTotal = ConnectionTotal(),
    val connections: Map<String, DeviceConnection> = emptyMap()
)

@Serializable
data class ConnectionTotal(
    val inBytesTotal: Long = 0,
    val outBytesTotal: Long = 0
)

@Serializable
data class DeviceConnection(
    val connected: Boolean = false,
    val paused: Boolean = false,
    val inBytesTotal: Long = 0,
    val outBytesTotal: Long = 0,
    val address: String = "",
    val type: String = "",
    val clientVersion: String = ""
)

@Serializable
data class PendingDevice(
    val time: String = "",
    val name: String = "",
    val address: String = ""
)

@Serializable
data class PendingFolderEntry(
    val offeredBy: Map<String, PendingFolderOffer> = emptyMap()
)

@Serializable
data class PendingFolderOffer(
    val time: String = "",
    val label: String = "",
    val receiveEncrypted: Boolean = false,
    val remoteEncrypted: Boolean = false
)

data class PendingFolder(
    val offeredBy: String = "",
    val time: String = "",
    val label: String = "",
    val receiveEncrypted: Boolean = false,
    val remoteEncrypted: Boolean = false
)


@Serializable
data class SyncthingEvent(
    val id: Long,
    val globalID: Long = 0,
    val type: String,
    val time: String,
    val data: kotlinx.serialization.json.JsonElement? = null
)

@Serializable
data class FolderCompletion(
    val completion: Double = 100.0,
    val globalBytes: Long = 0,
    val needBytes: Long = 0,
    val needItems: Long = 0
)

@Serializable
data class FolderStatus(
    val state: String = "idle", // "idle", "syncing", "scanning", "error"
    val globalBytes: Long = 0,
    val globalFiles: Long = 0,
    val inSyncBytes: Long = 0,
    val needBytes: Long = 0
)

@Serializable
data class SyncthingVersion(
    val version: String = "",
    val os: String = "",
    val arch: String = ""
)

@Serializable
data class DiscoveryEntry(
    val addresses: List<String> = emptyList()
)

data class NearbyDevice(
    val deviceId: String,
    val addresses: List<String> = emptyList(),
    val isAlreadyAdded: Boolean = false,
    val name: String = ""
)

@Serializable
data class FolderIgnores(
    val ignore: List<String> = emptyList(),
    val patterns: List<String> = emptyList()
)

@Serializable
data class FolderNeedResponse(
    val page: Int = 1,
    val perpage: Int = 50,
    val total: Int = 0,
    val progress: List<NeedItem> = emptyList(),
    val queued: List<NeedItem> = emptyList(),
    val rest: List<NeedItem> = emptyList()
)

@Serializable
data class NeedItem(
    val name: String = "",
    val size: Long = 0,
    val action: String = "update",
    val flags: Long = 0,
    val modTime: String = ""
)

/** Subconjunto de /rest/config/gui. El core nunca devuelve la contrasena en claro (solo el hash bcrypt). */
@Serializable
data class GuiConfig(
    val user: String = "",
    val authMode: String = "static"
)

/** Subconjunto de /rest/config/options gestionado desde la app (se escribe via PATCH). */
@Serializable
data class DaemonOptions(
    val relaysEnabled: Boolean = true,
    val localAnnounceEnabled: Boolean = true,
    val globalAnnounceEnabled: Boolean = true,
    val natEnabled: Boolean = true,
    val maxSendKbps: Int = 0,
    val maxRecvKbps: Int = 0
)

@Serializable
data class FolderStatsEntry(
    val lastScan: String = "",
    val lastFile: FolderStatsLastFile? = null
)

@Serializable
data class FolderStatsLastFile(
    val at: String = "",
    val filename: String = "",
    val deleted: Boolean = false
)

