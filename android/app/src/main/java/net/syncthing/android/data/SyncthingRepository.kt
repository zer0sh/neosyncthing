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
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import net.syncthing.android.data.activity.ActivityEntry
import net.syncthing.android.data.activity.ActivityLog
import net.syncthing.android.data.activity.ActivityStatus
import net.syncthing.android.R
import net.syncthing.android.data.models.DaemonOptions
import net.syncthing.android.service.ServiceState
import net.syncthing.android.service.SyncthingService
import net.syncthing.android.ui.models.DeviceType
import net.syncthing.android.ui.models.FolderSyncStatus
import net.syncthing.android.ui.models.UiDevice
import net.syncthing.android.ui.models.UiFolder
import net.syncthing.android.ui.models.UiGlobalStats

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

    private val _localDeviceName = MutableStateFlow(
        prefs.getString(PREF_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
            ?: (android.os.Build.MODEL ?: net.syncthing.android.SyncthingApp.instance.getString(R.string.data_local_device_default))
    )
    val localDeviceName: StateFlow<String> = _localDeviceName.asStateFlow()

    private val _pendingDevices = MutableStateFlow<Map<String, net.syncthing.android.data.models.PendingDevice>>(emptyMap())
    val pendingDevices: StateFlow<Map<String, net.syncthing.android.data.models.PendingDevice>> = _pendingDevices.asStateFlow()

    private val _pendingFolders = MutableStateFlow<Map<String, net.syncthing.android.data.models.PendingFolder>>(emptyMap())
    val pendingFolders: StateFlow<Map<String, net.syncthing.android.data.models.PendingFolder>> = _pendingFolders.asStateFlow()

    private val _ignoredFolders = MutableStateFlow<List<net.syncthing.android.ui.models.UiIgnoredFolder>>(emptyList())
    val ignoredFolders: StateFlow<List<net.syncthing.android.ui.models.UiIgnoredFolder>> = _ignoredFolders.asStateFlow()

    private val _downloadSpeed = MutableStateFlow(0L)
    val downloadSpeed: StateFlow<Long> = _downloadSpeed.asStateFlow()

    private val _uploadSpeed = MutableStateFlow(0L)
    val uploadSpeed: StateFlow<Long> = _uploadSpeed.asStateFlow()

    private val _overallProgress = MutableStateFlow(100)
    val overallProgress: StateFlow<Int> = _overallProgress.asStateFlow()

    private val _globalStats = MutableStateFlow(UiGlobalStats())
    val globalStats: StateFlow<UiGlobalStats> = _globalStats.asStateFlow()

    private val _activity = MutableStateFlow<List<ActivityEntry>>(emptyList())
    val activity: StateFlow<List<ActivityEntry>> = _activity.asStateFlow()

    private val _folderLabels = MutableStateFlow<Map<String, String>>(emptyMap())
    val folderLabels: StateFlow<Map<String, String>> = _folderLabels.asStateFlow()

    private val prefs get() = net.syncthing.android.SyncthingApp.instance
        .getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)

    private val isLiveHistoryEnabled: Boolean get() = prefs.getBoolean(PREF_LIVE_HISTORY, false)

    @Volatile
    private var folderPaths: Map<String, String> = emptyMap()

    private var lastEventId: Long = 0
    private var lastDiskEventId: Long = 0
    private var diskEventJob: Job? = null

    private var lastInBytes: Long = 0
    private var lastOutBytes: Long = 0
    private var lastTimestamp: Long = 0

    private var eventStreamJob: Job? = null

    init {
        scope.launch {
            SyncthingService.serviceState.collect { state ->
                if (state == ServiceState.ACTIVE) {
                    startPolling()
                    startEventStream()
                    startDiskEventStream()
                    launch {
                        ensureGuiCredentials()
                        applyPerformancePrefs()
                        ensureLocalDeviceName()
                    }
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
                // Heartbeat para metricas de ancho de banda y chequeo periodico
                fetchConnections()
                delay(4000)
            }
        }
    }

    private fun startEventStream() {
        eventStreamJob?.cancel()
        eventStreamJob = scope.launch {
            // 1. Carga inicial del estado completo
            refreshAll()

            // 2. Obtener el ultimo event ID si aun no lo tenemos
            if (lastEventId == 0L) {
                val latest = api.getEvents(limit = 1).getOrNull()
                lastEventId = latest?.lastOrNull()?.id ?: 0L
            }

            // 3. Bucle reactivo de Long-Polling
            while (isActive) {
                try {
                    val eventsResult = api.getEvents(
                        since = lastEventId,
                        timeout = 25
                    )
                    val events = eventsResult.getOrNull()
                    if (events == null) {
                        // Evita un bucle activo mientras la GUI se reinicia (p. ej. tras cambiar sus credenciales)
                        delay(2000)
                        continue
                    }
                    if (events.isNotEmpty()) {
                        processEvents(events)
                        lastEventId = events.last().id
                    }
                } catch (e: Exception) {
                    delay(2000)
                }
            }
        }
    }

    /** Long-polling de /rest/events/disk (cambios locales salientes), solo con el registro en vivo activo. */
    private fun startDiskEventStream() {
        diskEventJob?.cancel()
        diskEventJob = scope.launch {
            while (isActive) {
                if (!isLiveHistoryEnabled) {
                    // Al reactivar se descarta el backlog acumulado
                    lastDiskEventId = 0
                    delay(10_000)
                    continue
                }
                if (lastDiskEventId == 0L) {
                    lastDiskEventId = api.getDiskEvents(limit = 1).getOrNull()?.lastOrNull()?.id ?: 0L
                }
                val events = api.getDiskEvents(since = lastDiskEventId, timeout = 25).getOrNull()
                if (events == null) {
                    delay(2000)
                    continue
                }
                if (events.isNotEmpty()) {
                    lastDiskEventId = events.last().id
                    appendActivity(events)
                }
            }
        }
    }

    private suspend fun appendActivity(events: List<net.syncthing.android.data.models.SyncthingEvent>) {
        if (!isLiveHistoryEnabled) return
        val entries = events.mapNotNull { ActivityLog.fromEvent(it) { time -> parseIsoToEpochMs(time) } }
        if (entries.isEmpty()) return
        val withSizes = withContext(Dispatchers.IO) { entries.map(::attachSize) }
        _activity.value = ActivityLog.merge(_activity.value, withSizes)
    }

    private fun attachSize(entry: ActivityEntry): ActivityEntry {
        if (entry.status == ActivityStatus.IN_PROGRESS || entry.itemType != "file") return entry
        val root = folderPaths[entry.folderId] ?: return entry
        val file = java.io.File(root, entry.path)
        return if (file.isFile) entry.copy(sizeBytes = file.length()) else entry
    }

    fun clearActivity() {
        _activity.value = emptyList()
    }

    private suspend fun processEvents(events: List<net.syncthing.android.data.models.SyncthingEvent>) {
        var needsConfigRefresh = false
        var needsConnectionsRefresh = false

        appendActivity(events)

        for (event in events) {
            when (event.type) {
                "DeviceConnected", "DeviceDisconnected" -> {
                    needsConnectionsRefresh = true
                }
                "PendingFoldersChanged", "FolderRejected", "ConfigSaved" -> {
                    needsConfigRefresh = true
                }
                "StateChanged", "FolderCompletion", "FolderSummary", "LocalIndexUpdated", "RemoteIndexUpdated" -> {
                    needsConfigRefresh = true
                }
            }
        }

        if (needsConfigRefresh) {
            fetchConfigAndState()
        }
        if (needsConnectionsRefresh) {
            fetchConnections()
        }
    }

    private fun stopPolling() {
        syncPollingJob?.cancel()
        eventStreamJob?.cancel()
        diskEventJob?.cancel()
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

        api.getPendingDevices().onSuccess { newMap ->
            val prevMap = _pendingDevices.value
            newMap.forEach { (devId, pending) ->
                if (!prevMap.containsKey(devId)) {
                    try {
                        net.syncthing.android.service.NotificationHelper.showPendingDeviceNotification(
                            net.syncthing.android.SyncthingApp.instance,
                            devId,
                            pending.name
                        )
                    } catch (_: Exception) {}
                }
            }
            _pendingDevices.value = newMap
        }

        api.getPendingFolders().onSuccess { newFolders ->
            val prevFolders = _pendingFolders.value
            newFolders.forEach { (fid, pending) ->
                if (!prevFolders.containsKey(fid)) {
                    try {
                        net.syncthing.android.service.NotificationHelper.showPendingFolderNotification(
                            net.syncthing.android.SyncthingApp.instance,
                            fid,
                            pending.label,
                            pending.offeredBy
                        )
                    } catch (_: Exception) {}
                }
            }
            _pendingFolders.value = newFolders
        }

        configResult.onSuccess { config ->
            val appRes = net.syncthing.android.SyncthingApp.instance.resources
            folderPaths = config.folders.associate { it.id to it.path }
            _folderLabels.value = config.folders.associate { it.id to it.label.ifEmpty { it.id } }
            val calculateGlobalStats = prefs.getBoolean("perf_global_stats", true)

            // Mapear carpetas y acumular estadisticas globales del cluster
            var totalFiles = 0L
            var totalSizeBytes = 0L
            val mappedFolders = mutableListOf<UiFolder>()
            val folderStats = api.getFolderStats().getOrNull() ?: emptyMap()

            config.folders.forEach { folderConfig ->
                val completion = api.getFolderCompletion(folderConfig.id).getOrNull()
                val folderStatus = if (calculateGlobalStats) api.getFolderStatus(folderConfig.id).getOrNull() else null

                if (calculateGlobalStats && folderStatus != null) {
                    totalFiles += folderStatus.globalFiles
                    totalSizeBytes += folderStatus.globalBytes
                }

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
                    remoteDevices.isEmpty() -> appRes.getString(R.string.data_folder_shared_only_this)
                    else -> appRes.getQuantityString(R.plurals.data_folder_shared_devices, remoteDevices.size, remoteDevices.size)
                }

                val stats = folderStats[folderConfig.id]
                val lastTimeIso = stats?.lastFile?.at?.ifEmpty { stats.lastScan } ?: stats?.lastScan ?: ""
                val relativeSync = if (lastTimeIso.isNotBlank()) formatRelativeTime(lastTimeIso) else appRes.getString(R.string.data_never_synced)
                val syncEpochMs = parseIsoToEpochMs(lastTimeIso)

                mappedFolders.add(
                    UiFolder(
                        id = folderConfig.id,
                        name = folderConfig.label.ifEmpty { folderConfig.id },
                        path = folderConfig.path,
                        status = status,
                        progress = syncPercent,
                        sharedWith = sharedText,
                        size = formatBytes(folderStatus?.globalBytes ?: 0),
                        lastSyncTime = relativeSync,
                        lastSyncEpochMs = syncEpochMs
                    )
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
                    isPaused -> appRes.getString(R.string.status_paused)
                    isOnline -> appRes.getString(R.string.status_online)
                    else -> appRes.getString(R.string.status_disconnected)
                }

                val sharedCount = config.folders.count { f ->
                    f.devices.any { it.deviceID == deviceConfig.deviceID }
                }

                val preferredLocalName = _localDeviceName.value.ifBlank {
                    prefs.getString(PREF_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
                        ?: (android.os.Build.MODEL ?: appRes.getString(R.string.data_local_device_default))
                }
                val rawDevName = deviceConfig.name.trim()
                val displayName = if (isLocal && (rawDevName.isEmpty() || rawDevName.equals("localhost", ignoreCase = true))) {
                    preferredLocalName
                } else {
                    rawDevName.ifEmpty { deviceConfig.deviceID.take(7) }
                }

                UiDevice(
                    id = deviceConfig.deviceID,
                    name = displayName,
                    type = inferDeviceType(displayName),
                    isLocal = isLocal,
                    isOnline = isOnline,
                    statusText = statusText,
                    ipAddress = conn?.address?.substringBefore(":") ?: appRes.getString(R.string.data_address_dynamic),
                    lastSyncText = appRes.getString(if (isOnline) R.string.data_device_active else R.string.data_device_seen_before),
                    sharedFoldersCount = sharedCount,
                    isPaused = isPaused,
                    autoAcceptFolders = deviceConfig.autoAcceptFolders
                )
            }
            _devices.value = mappedDevices

            _globalStats.value = UiGlobalStats(
                linkedDevices = mappedDevices.count { !it.isLocal },
                sharedFolders = mappedFolders.size,
                totalFiles = totalFiles,
                totalSizeBytes = totalSizeBytes
            )

            val localDev = mappedDevices.firstOrNull { it.isLocal }
            if (localDev != null && localDev.name.isNotBlank()) {
                val configuredName = config.devices.firstOrNull { it.deviceID == myId }?.name?.trim().orEmpty()
                if (configuredName.isNotBlank() && !configuredName.equals("localhost", ignoreCase = true)) {
                    _localDeviceName.value = configuredName
                    prefs.edit().putString(PREF_DEVICE_NAME, configuredName).apply()
                } else {
                    _localDeviceName.value = localDev.name
                }
            }

            // Mapear carpetas ignoradas por cada dispositivo remoto
            val allIgnoredFolders = mutableListOf<net.syncthing.android.ui.models.UiIgnoredFolder>()
            config.devices.forEach { dev ->
                val devName = dev.name.ifBlank { dev.deviceID.take(7) }
                dev.ignoredFolders.forEach { ign ->
                    allIgnoredFolders.add(
                        net.syncthing.android.ui.models.UiIgnoredFolder(
                            folderId = ign.id,
                            deviceId = dev.deviceID,
                            deviceName = devName,
                            time = ign.time
                        )
                    )
                }
            }
            _ignoredFolders.value = allIgnoredFolders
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
        addresses: List<String> = listOf("dynamic"),
        autoAcceptFolders: Boolean = false
    ): Result<Unit> {
        val deviceConfig = net.syncthing.android.data.models.DeviceConfig(
            deviceID = deviceId,
            name = name,
            addresses = addresses,
            autoAcceptFolders = autoAcceptFolders
        )
        val res = api.addDevice(deviceConfig)
        if (res.isFailure) return res

        folderIds.forEach { fid ->
            api.getFolderConfig(fid).onSuccess { fConfig ->
                if (fConfig.devices.none { it.deviceID == deviceId }) {
                    api.setFolderDevices(fid, fConfig.devices.map { it.deviceID } + deviceId)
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

    suspend fun updateDevice(
        deviceId: String,
        newName: String,
        autoAcceptFolders: Boolean
    ): Result<Unit> {
        val res = api.patchDevice(deviceId, buildJsonObject {
            put("name", newName)
            put("autoAcceptFolders", autoAcceptFolders)
        })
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

    suspend fun rescanAllFolders(): Boolean {
        var anyScanned = false
        _folders.value.forEach { folder ->
            api.scanFolder(folder.id)
            anyScanned = true
        }
        refreshAll()
        return anyScanned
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
        folderIds: List<String> = emptyList(),
        autoAcceptFolders: Boolean = false
    ): Result<Unit> {
        val res = addDevice(
            deviceId = deviceId,
            name = name,
            folderIds = folderIds,
            autoAcceptFolders = autoAcceptFolders
        )
        if (res.isSuccess) {
            val context = net.syncthing.android.SyncthingApp.instance
            net.syncthing.android.service.NotificationHelper.dismissPendingDeviceNotification(context, deviceId)
            net.syncthing.android.service.NotificationHelper.showDeviceAcceptedNotification(
                context,
                deviceId,
                name.ifBlank { deviceId.take(7) }
            )
        }
        return res
    }

    suspend fun dismissPendingDevice(deviceId: String): Result<Unit> {
        val res = api.dismissPendingDevice(deviceId)
        if (res.isSuccess) {
            net.syncthing.android.service.NotificationHelper.dismissPendingDeviceNotification(
                net.syncthing.android.SyncthingApp.instance,
                deviceId
            )
            refreshAll()
        }
        return res
    }

    suspend fun setDesiredDeviceName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        prefs.edit().putString(PREF_DEVICE_NAME, trimmed).apply()
        _localDeviceName.value = trimmed
        if (SyncthingService.serviceState.value == ServiceState.ACTIVE && _localDeviceId.value.isNotEmpty()) {
            updateLocalDeviceName(trimmed)
        }
    }

    suspend fun ensureLocalDeviceName() {
        val targetName = prefs.getString(PREF_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
            ?: (android.os.Build.MODEL?.takeIf { it.isNotBlank() } ?: return)

        var myId = _localDeviceId.value
        if (myId.isEmpty()) {
            val status = api.getStatus().getOrNull()
            if (status != null && status.myID.isNotEmpty()) {
                _localDeviceId.value = status.myID
                myId = status.myID
            }
        }
        if (myId.isEmpty()) return

        val config = api.getConfig().getOrNull() ?: return
        val myDevice = config.devices.firstOrNull { it.deviceID == myId }
        val currentName = myDevice?.name?.trim().orEmpty()

        if (currentName.isEmpty() || currentName.equals("localhost", ignoreCase = true) || (currentName != targetName && prefs.contains(PREF_DEVICE_NAME))) {
            val res = api.patchDevice(myId, buildJsonObject { put("name", targetName) })
            if (res.isSuccess) {
                _localDeviceName.value = targetName
                prefs.edit().putString(PREF_DEVICE_NAME, targetName).apply()
                refreshAll()
            }
        }
    }

    suspend fun updateLocalDeviceName(newName: String): Result<Unit> {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            prefs.edit().putString(PREF_DEVICE_NAME, trimmed).apply()
            _localDeviceName.value = trimmed
        }
        val myId = _localDeviceId.value
        if (myId.isEmpty()) return Result.failure(
            IllegalStateException(net.syncthing.android.SyncthingApp.instance.getString(R.string.data_error_local_id_unavailable))
        )
        val res = api.patchDevice(myId, buildJsonObject { put("name", trimmed) })
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun acceptPendingFolder(
        folderId: String,
        label: String,
        path: String = "",
        offeredBy: String = ""
    ): Result<Unit> {
        val targetPath = path.ifBlank { resolvePendingFolderPath(folderId, label) }

        val folderDevices = if (offeredBy.isNotBlank()) listOf(offeredBy) else emptyList()
        val folderRes = addFolder(
            id = folderId,
            label = label.ifBlank { folderId },
            path = targetPath,
            type = "sendreceive",
            deviceIds = folderDevices
        )
        if (folderRes.isSuccess) {
            api.dismissPendingFolder(folderId)
            val context = net.syncthing.android.SyncthingApp.instance
            net.syncthing.android.service.NotificationHelper.dismissPendingFolderNotification(context, folderId)
            net.syncthing.android.service.NotificationHelper.showFolderAcceptedNotification(
                context,
                folderId,
                label.ifBlank { folderId },
                targetPath
            )
            refreshAll()
        }
        return folderRes
    }

    fun resolvePendingFolderPath(folderId: String, label: String): String =
        PendingFolderPaths.resolve(android.os.Environment.getExternalStorageDirectory(), folderId, label).absolutePath

    suspend fun dismissPendingFolder(folderId: String): Result<Unit> {
        val res = api.dismissPendingFolder(folderId)
        if (res.isSuccess) {
            net.syncthing.android.service.NotificationHelper.dismissPendingFolderNotification(
                net.syncthing.android.SyncthingApp.instance,
                folderId
            )
            refreshAll()
        }
        return res
    }

    suspend fun ignorePendingFolderPermanently(folderId: String, offeredByDeviceId: String): Result<Unit> {
        if (offeredByDeviceId.isNotBlank()) {
            val label = _pendingFolders.value[folderId]?.label.orEmpty()
            api.addIgnoredFolder(offeredByDeviceId, folderId, label)
        }
        val res = api.dismissPendingFolder(folderId)
        net.syncthing.android.service.NotificationHelper.dismissPendingFolderNotification(
            net.syncthing.android.SyncthingApp.instance,
            folderId
        )
        refreshAll()
        return res
    }

    suspend fun unignoreFolder(deviceId: String, folderId: String): Result<Unit> {
        val res = api.removeIgnoredFolder(deviceId, folderId)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun getNearbyDevices(): List<net.syncthing.android.data.models.NearbyDevice> {
        val discoveryRes = api.getDiscovery()
        val currentDevices = _devices.value
        val myId = _localDeviceId.value

        val discoveryMap = discoveryRes.getOrNull() ?: emptyMap()
        return discoveryMap.filter { (id, _) -> id != myId }.map { (id, entry) ->
            val existing = currentDevices.firstOrNull { it.id == id }
            net.syncthing.android.data.models.NearbyDevice(
                deviceId = id,
                addresses = entry.addresses,
                isAlreadyAdded = existing != null,
                name = existing?.name ?: ""
            )
        }
    }

    suspend fun getFolderConfig(folderId: String) = api.getFolderConfig(folderId)

    suspend fun updateFolder(
        id: String,
        label: String,
        path: String,
        type: String,
        deviceIds: List<String>,
        versioningType: String = ""
    ): Result<Unit> {
        java.io.File(path).mkdirs()

        val current = api.getFolderConfig(id).getOrElse { return Result.failure(it) }
        val myId = api.getStatus().getOrNull()?.myID ?: ""
        val res = api.patchFolder(id, buildJsonObject {
            put("label", label)
            put("path", path)
            put("type", type)
            // Solo se reescribe el versionado si cambia el tipo, para no pisar parametros personalizados
            if (current.versioning.type != versioningType) {
                put("versioning", FolderVersioning.toJson(versioningType))
            }
        }).mapCatching {
            api.setFolderDevices(id, listOf(myId) + deviceIds).getOrThrow()
        }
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
        deviceIds: List<String>,
        versioningType: String = ""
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
            fsWatcherEnabled = prefs.getBoolean(PREF_FS_WATCHER, true),
            devices = allDeviceIds.map { net.syncthing.android.data.models.FolderDevice(it) },
            versioning = FolderVersioning.toModel(versioningType)
        )
        val res = api.addFolder(config)
        if (res.isSuccess) {
            refreshAll()
        }
        return res
    }

    suspend fun getDaemonOptions(): Result<DaemonOptions> = api.getOptions()

    suspend fun updateDaemonOptions(options: DaemonOptions): Result<Unit> {
        val res = api.patchOptions(buildJsonObject {
            put("relaysEnabled", options.relaysEnabled)
            put("localAnnounceEnabled", options.localAnnounceEnabled)
            put("globalAnnounceEnabled", options.globalAnnounceEnabled)
            put("natEnabled", options.natEnabled)
            put("maxSendKbps", options.maxSendKbps.coerceAtLeast(0))
            put("maxRecvKbps", options.maxRecvKbps.coerceAtLeast(0))
        })
        if (res.isSuccess) {
            prefs.edit().putBoolean(PREF_LOCAL_ANNOUNCE, options.localAnnounceEnabled).apply()
        }
        return res
    }

    /**
     * Protege la GUI/REST del core con usuario y contrasena si no tiene credenciales.
     * La app no se ve afectada: el core acepta X-API-Key sin pasar por la autenticacion.
     */
    suspend fun ensureGuiCredentials() {
        val context = net.syncthing.android.SyncthingApp.instance
        val gui = api.getGuiConfig().getOrNull() ?: return
        if (gui.authMode == "ldap") return
        if (gui.user.isNotBlank()) {
            // Credenciales cambiadas desde la Web GUI: las guardadas ya no sirven
            if (GuiCredentials.load(context)?.user != gui.user) GuiCredentials.clear(context)
            return
        }
        val credentials = GuiCredentials.Credentials(GuiCredentials.DEFAULT_USER, GuiCredentials.generatePassword())
        if (!GuiCredentials.save(context, credentials)) return
        api.patchGui(buildJsonObject {
            put("user", credentials.user)
            put("password", credentials.password)
        }).onFailure {
            android.util.Log.w("SyncthingRepository", "No se pudieron fijar credenciales de la GUI: ${it.message}")
        }
    }

    /**
     * Sincroniza los conmutadores del perfil de rendimiento con el daemon. Solo escribe
     * cuando hay diferencias, para no generar ConfigSaved en cada arranque.
     */
    suspend fun applyPerformancePrefs() {
        if (SyncthingService.serviceState.value != ServiceState.ACTIVE) return
        val localAnnounce = prefs.getBoolean(PREF_LOCAL_ANNOUNCE, true)
        val fsWatcher = prefs.getBoolean(PREF_FS_WATCHER, true)

        api.getOptions().onSuccess { opts ->
            if (opts.localAnnounceEnabled != localAnnounce) {
                api.patchOptions(buildJsonObject { put("localAnnounceEnabled", localAnnounce) })
            }
        }
        api.getConfig().onSuccess { cfg ->
            cfg.folders.filter { it.fsWatcherEnabled != fsWatcher }.forEach { folder ->
                api.patchFolder(folder.id, buildJsonObject { put("fsWatcherEnabled", fsWatcher) })
            }
        }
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

    suspend fun getFolderIgnores(folderId: String): List<String> {
        return api.getFolderIgnores(folderId).getOrDefault(emptyList())
    }

    suspend fun setFolderIgnores(folderId: String, ignores: List<String>): Boolean {
        val result = api.setFolderIgnores(folderId, ignores)
        if (result.isSuccess) {
            api.scanFolder(folderId)
        }
        return result.isSuccess
    }

    suspend fun getFolderConflicts(folderPath: String, folderId: String): List<net.syncthing.android.ui.models.UiConflictFile> = withContext(Dispatchers.IO) {
        try {
            val root = java.io.File(folderPath)
            if (!root.exists() || !root.isDirectory) return@withContext emptyList()

            val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())

            root.walkTopDown()
                .maxDepth(30)
                .filter { it.isFile && it.name.contains(".sync-conflict") }
                .map { file ->
                    val sizeBytes = file.length()
                    val sizeText = when {
                        sizeBytes < 1024 -> "$sizeBytes B"
                        sizeBytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", sizeBytes / 1024.0)
                        else -> String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
                    }
                    net.syncthing.android.ui.models.UiConflictFile(
                        file = file,
                        folderId = folderId,
                        name = file.name,
                        relativePath = file.relativeTo(root).path,
                        sizeText = sizeText,
                        lastModifiedText = dateFormat.format(java.util.Date(file.lastModified()))
                    )
                }
                .toList()
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error buscando conflictos en $folderPath", e)
            emptyList()
        }
    }

    suspend fun deleteConflictFile(folderId: String = "", file: java.io.File): Boolean = withContext(Dispatchers.IO) {
        try {
            val deleted = file.delete()
            if (deleted && folderId.isNotEmpty()) {
                api.scanFolder(folderId)
            }
            deleted
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error eliminando conflicto: ${file.absolutePath}", e)
            false
        }
    }

    suspend fun getFolderTrashItems(folderPath: String, folderId: String): List<net.syncthing.android.ui.models.UiTrashItem> = withContext(Dispatchers.IO) {
        try {
            val trashRoot = java.io.File(folderPath, ".stversions")
            if (!trashRoot.exists() || !trashRoot.isDirectory) return@withContext emptyList()

            val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
            val timestampRegex = Regex("~\\d{8}-\\d{6}")

            trashRoot.walkTopDown()
                .maxDepth(30)
                .filter { it.isFile }
                .map { file ->
                    val relativeInTrash = file.relativeTo(trashRoot).path
                    val originalRelativePath = relativeInTrash.replace(timestampRegex, "")
                    val sizeBytes = file.length()
                    val sizeText = formatBytes(sizeBytes)

                    net.syncthing.android.ui.models.UiTrashItem(
                        file = file,
                        folderId = folderId,
                        name = file.name,
                        relativePath = relativeInTrash,
                        originalRelativePath = originalRelativePath,
                        sizeText = sizeText,
                        lastModifiedText = dateFormat.format(java.util.Date(file.lastModified()))
                    )
                }
                .sortedByDescending { it.file.lastModified() }
                .toList()
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error obteniendo papelera de $folderPath", e)
            emptyList()
        }
    }

    suspend fun restoreTrashItem(folderPath: String, folderId: String, item: net.syncthing.android.ui.models.UiTrashItem): Boolean = withContext(Dispatchers.IO) {
        try {
            val destination = java.io.File(folderPath, item.originalRelativePath)
            destination.parentFile?.mkdirs()

            if (destination.exists()) {
                destination.delete()
            }

            val moved = item.file.renameTo(destination)
            val success = if (!moved) {
                item.file.copyTo(destination, overwrite = true)
                item.file.delete()
            } else {
                true
            }

            if (success && folderId.isNotEmpty()) {
                api.scanFolder(folderId)
            }
            success
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error restaurando archivo de papelera: ${item.file.absolutePath}", e)
            false
        }
    }

    suspend fun deleteTrashItem(item: net.syncthing.android.ui.models.UiTrashItem): Boolean = withContext(Dispatchers.IO) {
        try {
            item.file.delete()
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error eliminando version de papelera: ${item.file.absolutePath}", e)
            false
        }
    }

    suspend fun emptyFolderTrash(folderPath: String, folderId: String = ""): Boolean = withContext(Dispatchers.IO) {
        try {
            val trashRoot = java.io.File(folderPath, ".stversions")
            if (trashRoot.exists()) {
                trashRoot.deleteRecursively()
            }
            if (folderId.isNotEmpty()) {
                api.scanFolder(folderId)
            }
            true
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error vaciando papelera en $folderPath", e)
            false
        }
    }

    suspend fun getFolderNeedFiles(folderId: String): List<net.syncthing.android.ui.models.UiNeededFile> = withContext(Dispatchers.IO) {
        try {
            val res = api.getFolderNeed(folderId, page = 1, perpage = 100).getOrNull()
            if (res == null) return@withContext emptyList()

            val list = mutableListOf<net.syncthing.android.ui.models.UiNeededFile>()
            res.progress.forEach { item ->
                list.add(
                    net.syncthing.android.ui.models.UiNeededFile(
                        name = item.name.substringAfterLast('/'),
                        relativePath = item.name,
                        sizeText = formatBytes(item.size),
                        state = net.syncthing.android.ui.models.NeedState.DOWNLOADING,
                        isDelete = item.action.equals("delete", ignoreCase = true)
                    )
                )
            }

            res.queued.forEach { item ->
                list.add(
                    net.syncthing.android.ui.models.UiNeededFile(
                        name = item.name.substringAfterLast('/'),
                        relativePath = item.name,
                        sizeText = formatBytes(item.size),
                        state = net.syncthing.android.ui.models.NeedState.QUEUED,
                        isDelete = item.action.equals("delete", ignoreCase = true)
                    )
                )
            }

            res.rest.forEach { item ->
                list.add(
                    net.syncthing.android.ui.models.UiNeededFile(
                        name = item.name.substringAfterLast('/'),
                        relativePath = item.name,
                        sizeText = formatBytes(item.size),
                        state = net.syncthing.android.ui.models.NeedState.PENDING,
                        isDelete = item.action.equals("delete", ignoreCase = true)
                    )
                )
            }

            list
        } catch (e: Exception) {
            android.util.Log.e("SyncthingRepository", "Error obteniendo archivos necesarios para $folderId", e)
            emptyList()
        }
    }

    companion object {
        const val PREFS_NAME = "neosyncthing_prefs"
        const val PREF_LIVE_HISTORY = "perf_live_history"
        const val PREF_LOCAL_ANNOUNCE = "perf_local_announce"
        const val PREF_FS_WATCHER = "perf_fs_watcher"
        const val PREF_DEVICE_NAME = "device_name"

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

        fun formatRelativeTime(isoString: String): String {
            val appRes = net.syncthing.android.SyncthingApp.instance.resources
            if (isoString.isBlank()) return appRes.getString(R.string.data_never_synced)
            return try {
                val dt = java.time.OffsetDateTime.parse(isoString)
                val now = java.time.OffsetDateTime.now(dt.offset)
                val seconds = java.time.Duration.between(dt, now).seconds
                when {
                    seconds < 5 -> appRes.getString(R.string.data_time_just_now)
                    seconds < 60 -> appRes.getString(R.string.data_time_seconds_ago, seconds.toInt())
                    seconds < 120 -> appRes.getString(R.string.data_time_minutes_ago, 1)
                    seconds < 3600 -> appRes.getString(R.string.data_time_minutes_ago, (seconds / 60).toInt())
                    seconds < 7200 -> appRes.getQuantityString(R.plurals.data_time_hours_ago, 1, 1)
                    seconds < 86400 -> appRes.getString(
                        R.string.data_time_hours_minutes_ago,
                        (seconds / 3600).toInt(),
                        ((seconds % 3600) / 60).toInt()
                    )
                    seconds < 172800 -> appRes.getQuantityString(R.plurals.data_time_days_ago, 1, 1)
                    else -> (seconds / 86400).toInt().let { days ->
                        appRes.getQuantityString(R.plurals.data_time_days_ago, days, days)
                    }
                }
            } catch (_: Exception) {
                appRes.getString(R.string.data_time_recent)
            }
        }

        fun parseIsoToEpochMs(isoString: String): Long {
            return try {
                java.time.OffsetDateTime.parse(isoString).toInstant().toEpochMilli()
            } catch (_: Exception) {
                0L
            }
        }
    }
}
