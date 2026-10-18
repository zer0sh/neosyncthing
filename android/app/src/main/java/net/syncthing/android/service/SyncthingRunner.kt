package net.syncthing.android.service

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class SyncthingRunner(private val context: Context) {

    companion object {
        private const val TAG = "SyncthingRunner"
        const val BINARY_NAME = "libsyncthingnative.so"
        private const val PREFS_NAME = "syncthing_daemon"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_PORT = "daemon_port"
    }

    private var process: Process? = null

    val homeDir: File by lazy {
        File(context.filesDir, "syncthing").apply {
            if (!exists()) mkdirs()
        }
    }

    val logFile: File by lazy {
        File(context.cacheDir, "syncthing.log")
    }

    val binaryFile: File
        get() = File(context.applicationInfo.nativeLibraryDir, BINARY_NAME)

    val isRunning: Boolean
        get() = process?.isAlive == true

    /**
     * Obtiene el puerto configurado o busca automaticamente un puerto libre si 8384 esta ocupado.
     */
    fun getPort(): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPort = prefs.getInt(KEY_PORT, 8384)
        if (isPortAvailable(savedPort)) {
            return savedPort
        }
        // Si el puerto guardado (ej. 8384) esta tomado por otra app (como Catfriend1), probar 8385
        if (isPortAvailable(8385)) {
            Log.w(TAG, "Puerto $savedPort en uso por otra app. Usando puerto alternativo 8385.")
            return 8385
        }
        return savedPort
    }

    fun setPort(port: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_PORT, port).apply()
    }

    private fun isPortAvailable(port: Int): Boolean {
        return try {
            java.net.ServerSocket(port, 1, java.net.InetAddress.getByName("127.0.0.1")).use { true }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Obtiene o genera una clave de API persistente para la comunicacion REST con el core.
     */
    fun getOrCreateApiKey(): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var key = prefs.getString(KEY_API_KEY, null)
        if (key.isNullOrBlank()) {
            key = UUID.randomUUID().toString().replace("-", "")
            prefs.edit().putString(KEY_API_KEY, key).apply()
        }
        return key
    }

    /**
     * Inicia el proceso de Syncthing en segundo plano con la sintaxis de Syncthing v2.x.
     */
    suspend fun start(onExit: (Int) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (isRunning) {
                Log.w(TAG, "Syncthing ya se encuentra en ejecucion.")
                return@runCatching
            }

            val binary = binaryFile
            if (!binary.exists() || !binary.canExecute()) {
                throw IOException("El binario nativo no existe o no tiene permisos de ejecucion: ${binary.absolutePath}")
            }

            // Limpiar lock huerfano si el proceso anterior fue terminado abruptamente
            val lockFile = File(homeDir, "syncthing.lock")
            if (lockFile.exists()) {
                Log.w(TAG, "Eliminando lock huerfano de ejecucion previa: ${lockFile.absolutePath}")
                lockFile.delete()
            }

            val apiKey = getOrCreateApiKey()
            val port = getPort()

            val command = listOf(
                binary.absolutePath,
                "serve",
                "--home=${homeDir.absolutePath}",
                "--no-browser",
                "--no-restart",
                "--no-upgrade",
                "--gui-address=http://127.0.0.1:$port",
                "--gui-apikey=$apiKey",
                "--log-file=${logFile.absolutePath}"
            )

            Log.i(TAG, "Iniciando Syncthing v2: ${command.joinToString(" ")}")

            val pb = ProcessBuilder(command)
                .directory(homeDir)
                .redirectErrorStream(true)

            pb.environment().apply {
                put("HOME", homeDir.absolutePath)
                put("STNOUPGRADE", "1")
            }

            val proc = pb.start()
            process = proc

            Thread {
                try {
                    val exitCode = proc.waitFor()
                    Log.i(TAG, "Syncthing finalizo con codigo: $exitCode")
                    process = null
                    onExit(exitCode)
                } catch (e: InterruptedException) {
                    Log.w(TAG, "Hilo de espera del proceso interrumpido", e)
                }
            }.start()
        }
    }

    /**
     * Detiene el proceso inmediatamente.
     */
    fun stop() {
        process?.let { proc ->
            if (proc.isAlive) {
                Log.i(TAG, "Deteniendo proceso de Syncthing...")
                proc.destroy()
            }
        }
        process = null
    }

    /**
     * Retorna la API Key configurada para el daemon.
     */
    fun readApiKey(): String {
        return getOrCreateApiKey()
    }
}
