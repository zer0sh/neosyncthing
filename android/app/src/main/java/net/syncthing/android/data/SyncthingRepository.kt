package net.syncthing.android.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.syncthing.android.data.models.ConnectionsResponse
import net.syncthing.android.data.models.SystemConfig
import net.syncthing.android.data.models.SystemStatus
import net.syncthing.android.service.ServiceState
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.models.DeviceType
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder

class SyncthingRepository(
    private val api: SyncthingApi = SyncthingService.apiInstance
) {
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var syncPollingJob: Job? = null

    private val _folders = MutableStateFlow<List<UiFolder>>(emptyList())
    val folders: StateFlow<List<UiFolder>> = _folders.asStateFlow()

    private val _devices = MutableStateFlow<List<UiDevice>>(emptyList())
    val devices: StateFlow<List<UiDevice>> = _devices.asStateFlow()

    private val _localDeviceId = MutableStateFlow("")
    val localDeviceId: StateFlow<String> = _localDeviceId.asStateFlow()

    private val _pendingDevices = MutableStateFlow<Map<String, net.syncthing.android.data.models.PendingDevice>>(emptyMap())
    val pendingDevices: StateFlow<Map<String, net.syncthing.android.data.models.PendingDevice>> = _pendingDevices.asStateFlow()

    private val _downloadSpeed = MutableStateFlow(0L)
    val downloadSpeed: StateFlow<Long> = _downloadSpeed.asStateFlow()

    private val _uploadSpeed = MutableStateFlow(0L)
    val uploadSpeed: StateFlow<Long> = _uploadSpeed.asStateFlow()

    private val _overallProgress = MutableStateFlow(100)
    val overallProgress: StateFlow<Int> = _overallProgress.asStateFlow()

    private var lastInBytes: Long = 0
    private var lastOutBytes: Long = 0
    private var lastTimestamp: Long = 0

    init {
        scope.launch {
            SyncthingService.serviceState.collect { state ->
                if (state == ServiceState.ACTIVE) {
                    startPolling()
                } else {
                    stopPolling()
                }
            }
        }
    }

    private fun startPolling() {
        syncPollingJob?.cancel()
        syncPollingJob = scope.launch {
            while (isActive) {
                refreshAll()
                delay(3000)
            }
        }
    }

    private fun stopPolling() {
        syncPollingJob?.cancel()
        _downloadSpeed.value = 0
        _uploadSpeed.value = 0
    }

    suspend fun refreshAll() {
        fetchConfigAndState()
        fetchConnections()
    }

    private suspend fun fetchConfigAndState() {
        val configResult = api.getConfig()
        val statusResult = api.getStatus()

        val myId = statusResult.getOrNull()?.myID ?: ""
        if (myId.isNotEmpty() && _localDeviceId.value != myId) {
            _localDeviceId.value = myId
        }

        api.getPendingDevices().onSuccess {
            _pendingDevices.value = it
        }

        configResult.onSuccess { config ->
            // Mapear carpetas
            val mappedFolders = config.folders.map { folderConfig ->
                val completion = api.getFolderCompletion(folderConfig.id).getOrNull()
                val folderStatus = api.getFolderStatus(folderConfig.id).getOrNull()

                val syncPercent = completion?.completion?.toInt() ?: 100
                val status = when {
                    folderConfig.paused -> FolderSyncStatus.PAUSED
                    folderStatus?.state == "syncing" -> FolderSyncStatus.SYNCING
                    folderConfig.type == "sendonly" -> FolderSyncStatus.SEND_ONLY
                    folderConfig.type == "receiveonly" -> FolderSyncStatus.RECEIVE_ONLY
                    else -> FolderSyncStatus.SYNCED
                }

                val remoteDevices = folderConfig.devices.filter { it.deviceID != myId }
                val sharedText = when {
                    remoteDevices.isEmpty() -> "Solo este dispositivo"
                    remoteDevices.size == 1 -> "1 dispositivo"
                    else -> "${remoteDevices.size} dispositivos"
                }

                UiFolder(
                    id = folderConfig.id,
                    name = folderConfig.label.ifEmpty { folderConfig.id },
                    path = folderConfig.path,
                    status = status,
                    progress = syncPercent,
                    sharedWith = sharedText,
                    size = formatBytes(folderStatus?.globalBytes ?: 0)
                )
            }
            _folders.value = mappedFolders

            // Calcular progreso general
            if (mappedFolders.isNotEmpty()) {
                val avgProgress = mappedFolders.map { it.progress }.average().toInt()
                _overallProgress.value = avgProgress
            } else {
                _overallProgress.value = 100
            }

            // Mapear dispositivos
            val connections = api.getConnections().getOrNull()?.connections ?: emptyMap()

            val mappedDevices = config.devices.map { deviceConfig ->
                val isLocal = deviceConfig.deviceID == myId
                val conn = connections[deviceConfig.deviceID]
                val isOnline = conn?.connected == true
                val isPaused = deviceConfig.paused

                val statusText = when {
                    isPaused -> "Pausado"
                    isOnline -> "En linea"
                    else -> "Desconectado"
                }

                val sharedCount = config.folders.count { f ->
                    f.devices.any { it.deviceID == deviceConfig.deviceID }
                }

                UiDevice(
                    id = deviceConfig.deviceID,
                    name = deviceConfig.name.ifEmpty { deviceConfig.deviceID.take(7) },
                    type = inferDeviceType(deviceConfig.name),
                    isLocal = isLocal,
                    isOnline = isOnline,
                    statusText = statusText,
                    ipAddress = conn?.address?.substringBefore(":") ?: "Dinamico",
                    lastSyncText = if (isOnline) "Activo" else "Visto anteriormente",
                    sharedFoldersCount = sharedCount,
                    isPaused = isPaused
                )
            }
            _devices.value = mappedDevices
        }
    }

    private suspend fun fetchConnections() {
        api.getConnections().onSuccess { response ->
            val now = System.currentTimeMillis()
            if (lastTimestamp > 0) {
                val elapsedSec = (now - lastTimestamp) / 1000.0
                if (elapsedSec > 0) {
                    val inDelta = response.total.inBytesTotal - lastInBytes
                    val outDelta = response.total.outBytesTotal - lastOutBytes

                    _downloadSpeed.value = if (inDelta > 0) (inDelta / elapsedSec).toLong() else 0L
                    _uploadSpeed.value = if (outDelta > 0) (outDelta / elapsedSec).toLong() else 0L
                }
            }
            lastInBytes = response.total.inBytesTotal
            lastOutBytes = response.total.outBytesTotal
            lastTimestamp = now
        }
    }

    suspend fun pauseAll() = api.pauseAll()
    suspend fun resumeAll() = api.resumeAll()

    suspend fun togglePauseDevice(deviceId: String, currentPaused: Boolean): Boolean {
        val success = if (currentPaused) {
            api.resumeDevice(deviceId)
        } else {
            api.pauseDevice(deviceId)
        }
        if (success) refreshAll()
        return success
    }

    suspend fun addDevice(
        deviceId: String,
        name: String,
        folderIds: List<String> = emptyList(),
        addresses: List<String> = listOf("dynamic")
    ): Result<Unit> {
        val deviceConfig = net.syncthing.android.data.models.DeviceConfig(
            deviceID = deviceId,
            name = name,
            addresses = addresses
        )
        val res = api.addDevice(deviceConfig)
        if (res.isFailure) return res

        if (folderIds.isNotEmpty()) {
            folderIds.forEach { fid ->
                val folderResult = api.getFolderConfig(fid)
                folderResult.onSuccess { fConfig ->
                    if (fConfig.devices.none { it.deviceID == deviceId }) {
                        val updatedDevices = fConfig.devices + net.syncthing.android.data.models.FolderDevice(deviceID = deviceId)
                        api.updateFolderConfig(fConfig.copy(devices = updatedDevices))
                    }
                }
            }
        }
        refreshAll()
        return Result.success(Unit)
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> {
        val res = api.deleteDevice(deviceId)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }
    suspend fun scanFolder(folderId: String): Boolean {
        val result = api.scanFolder(folderId)
        if (result) refreshAll()
        return result
    }

    suspend fun togglePauseFolder(folderId: String, currentStatus: FolderSyncStatus): Boolean {
        val success = if (currentStatus == FolderSyncStatus.PAUSED) {
            api.resumeFolder(folderId)
        } else {
            api.pauseFolder(folderId)
        }
        if (success) refreshAll()
        return success
    }

    suspend fun acceptPendingDevice(
        deviceId: String,
        name: String,
        folderIds: List<String> = emptyList()
    ): Result<Unit> {
        val res = addDevice(deviceId = deviceId, name = name, folderIds = folderIds)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun dismissPendingDevice(deviceId: String): Result<Unit> {
        val res = api.dismissPendingDevice(deviceId)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun getFolderConfig(folderId: String) = api.getFolderConfig(folderId)

    suspend fun updateFolder(
        id: String,
        label: String,
        path: String,
        type: String,
        deviceIds: List<String>
    ): Result<Unit> {
        // Force directory creation on disk
        java.io.File(path).mkdirs()

        val statusResult = api.getStatus()
        val myId = statusResult.getOrNull()?.myID ?: ""
        val allDeviceIds = (listOf(myId) + deviceIds).filter { it.isNotEmpty() }.distinct()
        val config = net.syncthing.android.data.models.FolderConfig(
            id = id,
            label = label,
            path = path,
            type = type,
            ignorePerms = true,
            devices = allDeviceIds.map { net.syncthing.android.data.models.FolderDevice(it) }
        )
        val res = api.updateFolderConfig(config)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun addFolder(
        id: String,
        label: String,
        path: String,
        type: String,
        deviceIds: List<String>
    ): Result<Unit> {
        // Force directory creation on disk
        java.io.File(path).mkdirs()

        val statusResult = api.getStatus()
        val myId = statusResult.getOrNull()?.myID ?: ""
        val allDeviceIds = (listOf(myId) + deviceIds).filter { it.isNotEmpty() }.distinct()
        val config = net.syncthing.android.data.models.FolderConfig(
            id = id,
            label = label,
            path = path,
            type = type,
            ignorePerms = true,
            devices = allDeviceIds.map { net.syncthing.android.data.models.FolderDevice(it) }
        )
        val res = api.addFolder(config)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        val res = api.deleteFolder(folderId)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    private fun inferDeviceType(name: String): DeviceType {
        val lower = name.lowercase()
        return when {
            lower.contains("nas") || lower.contains("server") -> DeviceType.SERVER
            lower.contains("phone") || lower.contains("movil") || lower.contains("pixel") || lower.contains("galaxy") -> DeviceType.PHONE
            lower.contains("tablet") || lower.contains("pad") -> DeviceType.TABLET
            else -> DeviceType.LAPTOP
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 1024) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024) return String.format("%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024) return String.format("%.1f MB", mb)
            val gb = mb / 1024.0
            return String.format("%.1f GB", gb)
        }

        fun formatSpeed(bytesPerSec: Long): String {
            return "${formatBytes(bytesPerSec)}/s"
        }
    }
}
