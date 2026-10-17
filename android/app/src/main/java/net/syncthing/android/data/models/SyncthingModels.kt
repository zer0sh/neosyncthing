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
    val devices: List<DeviceConfig> = emptyList()
)

@Serializable
data class FolderConfig(
    val id: String,
    val label: String = "",
    val path: String,
    val type: String = "sendreceive", // sendreceive, sendonly, receiveonly
    val paused: Boolean = false,
    val ignorePerms: Boolean = true,
    val devices: List<FolderDevice> = emptyList()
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
    val paused: Boolean = false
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
data class SyncthingEvent(
    val id: Long,
    val type: String,
    val time: String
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
    val inSyncBytes: Long = 0,
    val needBytes: Long = 0
)

@Serializable
data class SyncthingVersion(
    val version: String = "",
    val os: String = "",
    val arch: String = ""
)
