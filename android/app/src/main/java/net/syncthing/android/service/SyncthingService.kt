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
    ERROR
}

class SyncthingService : Service() {

    companion object {
        private const val TAG = "SyncthingService"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "net.syncthing.android.action.START"
        const val ACTION_STOP = "net.syncthing.android.action.STOP"

        private val _serviceState = MutableStateFlow(ServiceState.STOPPED)
        val serviceState: StateFlow<ServiceState> = _serviceState.asStateFlow()

        private val _systemStatus = MutableStateFlow<SystemStatus?>(null)
        val systemStatus: StateFlow<SystemStatus?> = _systemStatus.asStateFlow()

        val apiInstance = SyncthingApi()

        fun start(context: Context) {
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
            val intent = Intent(context, SyncthingService::class.java).apply {
                action = ACTION_STOP
            }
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

    inner class LocalBinder : Binder() {
        fun getService(): SyncthingService = this@SyncthingService
    }

    override fun onCreate() {
        super.onCreate()
        runner = SyncthingRunner(this)
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopServiceInternal()
            ACTION_START, null -> startServiceInternal()
        }
        return START_STICKY
    }

    private fun startServiceInternal() {
        if (_serviceState.value == ServiceState.ACTIVE || _serviceState.value == ServiceState.STARTING) {
            return
        }

        _serviceState.value = ServiceState.STARTING
        startForegroundNotification(getString(R.string.sync_starting))

        acquireWakeLock()

        serviceScope.launch {
            val result = runner.start { exitCode ->
                _serviceState.value = if (exitCode == 0) ServiceState.STOPPED else ServiceState.ERROR
                stopForegroundNotification()
                releaseWakeLock()
            }

            if (result.isSuccess) {
                // Esperar a que el servidor HTTP local responda
                waitForCoreOnline()
            } else {
                Log.e(TAG, "Error iniciando core nativo", result.exceptionOrNull())
                _serviceState.value = ServiceState.ERROR
                updateNotification("Error al iniciar el motor")
                releaseWakeLock()
            }
        }
    }

    private suspend fun waitForCoreOnline() {
        val port = runner.getPort()
        api.baseUrl = "http://127.0.0.1:$port"
        api.apiKey = runner.readApiKey()
        Log.i(TAG, "Connecting to Syncthing core at http://127.0.0.1:$port")
        var attempts = 0
        while (attempts < 40) {
            delay(500)
            if (api.ping()) {
                _serviceState.value = ServiceState.ACTIVE
                updateNotification(getString(R.string.sync_active))
                startPollingStatus()
                return
            }
            attempts++
        }
        _serviceState.value = ServiceState.ERROR
        updateNotification("Tiempo de espera agotado al conectar con Syncthing")
    }

    private fun startPollingStatus() {
        pollJob?.cancel()
        pollJob = serviceScope.launch {
            while (isActive && _serviceState.value == ServiceState.ACTIVE) {
                api.getStatus().onSuccess { status ->
                    _systemStatus.value = status
                }
                delay(5000)
            }
        }
    }

    private fun stopServiceInternal() {
        pollJob?.cancel()
        runner.stop()
        _serviceState.value = ServiceState.STOPPED
        _systemStatus.value = null
        releaseWakeLock()
        stopForegroundNotification()
        stopSelf()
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

        return NotificationCompat.Builder(this, SyncthingApp.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(content)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener", stopPendingIntent)
            .build()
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

    override fun onDestroy() {
        super.onDestroy()
        stopServiceInternal()
    }
}
