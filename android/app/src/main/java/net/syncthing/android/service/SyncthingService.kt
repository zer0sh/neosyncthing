package net.syncthing.android.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.syncthing.android.R
import net.syncthing.android.SyncthingApp
import net.syncthing.android.data.SyncthingApi
import net.syncthing.android.data.models.SystemStatus
import net.syncthing.android.ui.MainActivity

enum class ServiceState {
    STOPPED,
    STARTING,
    ACTIVE,
    STOPPING,
    ERROR
}

class SyncthingService : Service() {

    companion object {
        private const val TAG = "SyncthingService"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "net.syncthing.android.action.START"
        const val ACTION_STOP = "net.syncthing.android.action.STOP"
        const val ACTION_PAUSE = "net.syncthing.android.action.PAUSE"
        const val ACTION_RESUME = "net.syncthing.android.action.RESUME"
        const val ACTION_CHECK_RULES = "net.syncthing.android.action.CHECK_RULES"

        private val _serviceState = MutableStateFlow(ServiceState.STOPPED)
        val serviceState: StateFlow<ServiceState> = _serviceState.asStateFlow()

        private val _isManuallyPaused = MutableStateFlow(false)
        val isManuallyPaused: StateFlow<Boolean> = _isManuallyPaused.asStateFlow()

        private val _systemStatus = MutableStateFlow<SystemStatus?>(null)
        val systemStatus: StateFlow<SystemStatus?> = _systemStatus.asStateFlow()

        private val _lastErrorMessage = MutableStateFlow<String?>(null)
        val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

        private val _activePort = MutableStateFlow<Int?>(null)
        /** Puerto HTTP real donde el core esta escuchando (nulo si el servicio no esta activo). */
        val activePort: StateFlow<Int?> = _activePort.asStateFlow()

        private val _isPausedByRules = MutableStateFlow(false)
        val isPausedByRules: StateFlow<Boolean> = _isPausedByRules.asStateFlow()

        val apiInstance = SyncthingApi()

        fun start(context: Context) {
            val current = _serviceState.value
            if (current == ServiceState.ACTIVE || current == ServiceState.STARTING || current == ServiceState.STOPPING) {
                Log.w(TAG, "Ignorando start(): estado actual es $current")
                return
            }
            val intent = Intent(context, SyncthingService::class.java).apply {
                action = ACTION_START
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Cannot start foreground service yet (app transitioning or backgrounded): ${e.message}")
            }
        }

        fun stop(context: Context) {
            val current = _serviceState.value
            if (current == ServiceState.STOPPED || current == ServiceState.STOPPING) {
                Log.w(TAG, "Ignorando stop(): estado actual es $current")
                return
            }
            val intent = Intent(context, SyncthingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun checkRules(context: Context) {
            val intent = Intent(context, SyncthingService::class.java).apply {
                action = ACTION_CHECK_RULES
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Cannot send CHECK_RULES: ${e.message}")
            }
        }

        fun pause(context: Context) {
            val intent = Intent(context, SyncthingService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, SyncthingService::class.java).apply { action = ACTION_RESUME }
            context.startService(intent)
        }

        fun restart(context: Context) {
            stop(context)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                start(context)
            }, 1000)
        }
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var pollJob: Job? = null

    private lateinit var runner: SyncthingRunner
    private val api get() = apiInstance
    private var wakeLock: PowerManager.WakeLock? = null

    private var connectivityManager: android.net.ConnectivityManager? = null
    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null
    private var batteryReceiver: android.content.BroadcastReceiver? = null

    inner class LocalBinder : Binder() {
        fun getService(): SyncthingService = this@SyncthingService
    }

    override fun onCreate() {
        super.onCreate()
        runner = SyncthingRunner(this)
        registerRuleMonitors()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopServiceInternal()
            ACTION_PAUSE -> pauseSyncInternal()
            ACTION_RESUME -> resumeSyncInternal()
            ACTION_CHECK_RULES -> evaluateSyncRules()
            ACTION_START, null -> startServiceInternal()
        }
        return START_STICKY
    }

    private fun startServiceInternal() {
        if (_serviceState.value == ServiceState.ACTIVE || _serviceState.value == ServiceState.STARTING || _serviceState.value == ServiceState.STOPPING) {
            return
        }

        _serviceState.value = ServiceState.STARTING
        _lastErrorMessage.value = null
        startForegroundNotification(getString(R.string.sync_starting))

        acquireWakeLock()

        serviceScope.launch {
            val result = runner.start { exitCode ->
                val isStoppingNow = _serviceState.value == ServiceState.STOPPING
                if (exitCode == 0 || isStoppingNow) {
                    _serviceState.value = ServiceState.STOPPED
                    _lastErrorMessage.value = null
                } else {
                    _serviceState.value = ServiceState.ERROR
                    _lastErrorMessage.value = getString(R.string.engine_error_exit_code, exitCode)
                }
                stopForegroundNotification()
                releaseWakeLock()
            }

            if (result.isSuccess) {
                // Esperar a que el servidor HTTP local responda
                waitForCoreOnline()
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: getString(R.string.engine_error_unknown_start)
                Log.e(TAG, "Error iniciando core nativo: $errorMsg")
                _serviceState.value = ServiceState.ERROR
                _lastErrorMessage.value = errorMsg
                updateNotification(getString(R.string.engine_notif_start_failed))
                releaseWakeLock()
            }
        }
    }

    private suspend fun waitForCoreOnline() {
        val port = runner.launchedPort ?: runner.getPort()
        _activePort.value = port
        api.baseUrl = "http://127.0.0.1:$port"
        api.apiKey = runner.readApiKey()
        Log.i(TAG, "Connecting to Syncthing core at http://127.0.0.1:$port")
        var attempts = 0
        while (attempts < 40) {
            if (_serviceState.value == ServiceState.STOPPING || _serviceState.value == ServiceState.STOPPED) {
                Log.i(TAG, "waitForCoreOnline abortado porque el servicio se esta deteniendo.")
                return
            }
            delay(500)
            if (_serviceState.value == ServiceState.STOPPING || _serviceState.value == ServiceState.STOPPED) {
                return
            }
            if (api.ping()) {
                if (_serviceState.value == ServiceState.STOPPING || _serviceState.value == ServiceState.STOPPED) {
                    return
                }
                _serviceState.value = ServiceState.ACTIVE
                _lastErrorMessage.value = null
                updateNotification(getString(R.string.sync_active))
                startPollingStatus()
                evaluateSyncRules()
                return
            }
            attempts++
        }
        if (_serviceState.value == ServiceState.STARTING) {
            _serviceState.value = ServiceState.ERROR
            _lastErrorMessage.value = getString(R.string.engine_error_timeout, port)
            updateNotification(getString(R.string.engine_notif_timeout))
        }
    }

    private fun startPollingStatus() {
        pollJob?.cancel()
        pollJob = serviceScope.launch {
            var consecutiveFailures = 0
            while (isActive && _serviceState.value == ServiceState.ACTIVE) {
                val result = api.getStatus()
                if (result.isSuccess) {
                    consecutiveFailures = 0
                    _systemStatus.value = result.getOrNull()
                } else {
                    consecutiveFailures++
                    val e = result.exceptionOrNull()
                    Log.w(TAG, "Fallo al consultar status de Syncthing ($consecutiveFailures/3): ${e?.message}")
                    if (consecutiveFailures >= 3) {
                        Log.e(TAG, "Motor Syncthing no responde despues de 3 intentos fallidos.")
                        _serviceState.value = ServiceState.ERROR
                        _lastErrorMessage.value = getString(R.string.engine_error_not_responding, runner.getPort())
                        _systemStatus.value = null
                        updateNotification(getString(R.string.engine_notif_disconnected))
                        break
                    }
                }
                delay(5000)
            }
        }
    }

    private fun stopServiceInternal() {
        if (_serviceState.value == ServiceState.STOPPING || _serviceState.value == ServiceState.STOPPED) {
            return
        }
        _serviceState.value = ServiceState.STOPPING
        pollJob?.cancel()
        updateNotification(getString(R.string.engine_notif_stopping))

        serviceScope.launch {
            runner.stop()
            _serviceState.value = ServiceState.STOPPED
            _isManuallyPaused.value = false
            _systemStatus.value = null
            _lastErrorMessage.value = null
            _activePort.value = null
            releaseWakeLock()
            stopForegroundNotification()
            stopSelf()
        }
    }

    private fun pauseSyncInternal() {
        if (_serviceState.value != ServiceState.ACTIVE) return
        serviceScope.launch {
            if (api.pauseAll()) {
                _isManuallyPaused.value = true
                updateNotification(getString(R.string.engine_notif_paused))
            }
        }
    }

    private fun resumeSyncInternal() {
        if (_serviceState.value != ServiceState.ACTIVE) return
        serviceScope.launch {
            if (api.resumeAll()) {
                _isManuallyPaused.value = false
                updateNotification(getString(R.string.sync_active))
            }
        }
    }

    private fun startForegroundNotification(text: String) {
        val notification = createNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        val notification = createNotification(text)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun stopForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotification(content: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, SyncthingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val isPaused = _isManuallyPaused.value || _isPausedByRules.value
        val pauseResumeIntent = Intent(this, SyncthingService::class.java).apply {
            action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        }
        val pauseResumePendingIntent = PendingIntent.getService(
            this,
            2,
            pauseResumeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseResumeTitle = getString(if (isPaused) R.string.engine_action_resume else R.string.engine_action_pause)
        val pauseResumeIcon = if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause

        val builder = NotificationCompat.Builder(this, SyncthingApp.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(content)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        // Solo permitir pausar/reanudar cuando el motor está activo
        if (_serviceState.value == ServiceState.ACTIVE) {
            builder.addAction(pauseResumeIcon, pauseResumeTitle, pauseResumePendingIntent)
        }
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.engine_action_stop), stopPendingIntent)

        return builder.build()
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "syncthing:service_wakelock"
            ).apply {
                acquire(60 * 60 * 1000L) // 1 hora timeout de seguridad
            }
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
    }

    private fun registerRuleMonitors() {
        try {
            connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            val networkRequest = android.net.NetworkRequest.Builder().build()
            networkCallback = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    evaluateSyncRules()
                }
                override fun onLost(network: android.net.Network) {
                    evaluateSyncRules()
                }
                override fun onCapabilitiesChanged(
                    network: android.net.Network,
                    networkCapabilities: android.net.NetworkCapabilities
                ) {
                    evaluateSyncRules()
                }
            }
            networkCallback?.let { connectivityManager?.registerNetworkCallback(networkRequest, it) }
        } catch (e: Exception) {
            Log.w(TAG, "Error registering network callback: ${e.message}")
        }

        try {
            batteryReceiver = object : android.content.BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    evaluateSyncRules()
                }
            }
            val filter = android.content.IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            registerReceiver(batteryReceiver, filter)
        } catch (e: Exception) {
            Log.w(TAG, "Error registering battery receiver: ${e.message}")
        }
    }

    private fun evaluateSyncRules() {
        if (_serviceState.value != ServiceState.ACTIVE) return

        serviceScope.launch {
            val prefs = getSharedPreferences("neosyncthing_prefs", Context.MODE_PRIVATE)
            val wifiOnly = prefs.getBoolean("sync_wifi_only", false)
            val chargingOnly = prefs.getBoolean("sync_charging_only", false)

            val isWifi = isConnectedToWifi()
            val isCharging = isDeviceCharging()

            val shouldPause = (wifiOnly && !isWifi) || (chargingOnly && !isCharging)

            if (shouldPause && !_isPausedByRules.value) {
                Log.i(TAG, "Sync paused by rules (wifiOnly=$wifiOnly, isWifi=$isWifi, chargingOnly=$chargingOnly, isCharging=$isCharging)")
                val ok = api.pauseAll()
                if (ok) {
                    _isPausedByRules.value = true
                    val reason = getString(
                        if (wifiOnly && !isWifi) R.string.engine_reason_waiting_wifi else R.string.engine_reason_waiting_charger
                    )
                    updateNotification(getString(R.string.engine_notif_paused_by_rules, reason))
                }
            } else if (!shouldPause && _isPausedByRules.value) {
                Log.i(TAG, "Sync resumed by rules: conditions satisfied")
                val ok = api.resumeAll()
                if (ok) {
                    _isPausedByRules.value = false
                    updateNotification(getString(R.string.sync_active))
                }
            }
        }
    }

    private fun isConnectedToWifi(): Boolean {
        return try {
            val cm = connectivityManager ?: getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                ?: return false
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                // activeNetwork no existe antes de API 23
                @Suppress("DEPRECATION")
                val type = cm.activeNetworkInfo?.takeIf { it.isConnected }?.type ?: return false
                @Suppress("DEPRECATION")
                return type == android.net.ConnectivityManager.TYPE_WIFI || type == android.net.ConnectivityManager.TYPE_ETHERNET
            }
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (e: Exception) {
            true // default permissive on error
        }
    }

    private fun isDeviceCharging(): Boolean {
        return try {
            val batteryStatus: Intent? = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val status = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
            status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == android.os.BatteryManager.BATTERY_STATUS_FULL
        } catch (e: Exception) {
            true
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering network callback: ${e.message}")
        }
        try {
            batteryReceiver?.let { unregisterReceiver(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering battery receiver: ${e.message}")
        }
        stopServiceInternal()
    }
}
