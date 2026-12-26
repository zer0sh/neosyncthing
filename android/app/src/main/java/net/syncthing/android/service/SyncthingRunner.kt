package net.syncthing.android.service

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.syncthing.android.R
import java.io.File
import java.io.IOException
import java.util.UUID

class SyncthingRunner(private val context: Context) {

    companion object {
        private const val TAG = "SyncthingRunner"
        const val BINARY_NAME = "libsyncthingnative.so"
        const val PREFS_NAME = "syncthing_daemon"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_PORT = "daemon_port"
    }

    private var process: Process? = null

    /**
     * Puerto real con el que se lanzo el core en esta instancia.
     * Evita que getPort() devuelva un puerto alternativo cuando el propio
     * core ya esta escuchando (y el puerto aparece como "ocupado").
     */
    @Volatile
    var launchedPort: Int? = null
        private set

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
        get() = process?.let(::isAlive) == true

    /** Equivalente a Process.isAlive(), que solo existe desde API 26. */
    private fun isAlive(proc: Process): Boolean = try {
        proc.exitValue()
        false
    } catch (_: IllegalThreadStateException) {
        true
    }

    private fun forceKill(proc: Process) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            proc.destroyForcibly()
        } else {
            // Sin destroyForcibly: SIGKILL a los PIDs del binario localizados en /proc
            killOrphanDaemons()
        }
    }

    fun getSavedPort(): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_PORT, 8384)
    }

    /**
     * Obtiene de forma instantanea el puerto activo o guardado sin bloquear hilos.
     */
    fun getPort(): Int {
        return launchedPort ?: getSavedPort()
    }

    private fun resolvePortForLaunch(): Int {
        val savedPort = getSavedPort()
        if (waitForPortAvailable(savedPort, 800)) {
            return savedPort
        }
        if (waitForPortAvailable(8385, 600)) {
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

    private fun waitForPortAvailable(port: Int, maxWaitMs: Long = 2500): Boolean {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < maxWaitMs) {
            if (isPortAvailable(port)) return true
            try {
                Thread.sleep(150)
            } catch (_: InterruptedException) {
                break
            }
        }
        return isPortAvailable(port)
    }

    private fun findProcessPids(binaryName: String): List<Int> {
        val myPid = android.os.Process.myPid()
        val result = mutableListOf<Int>()
        try {
            val procDir = File("/proc")
            val pidDirs = procDir.listFiles { file -> file.isDirectory && file.name.all { it.isDigit() } } ?: return emptyList()
            for (dir in pidDirs) {
                val pid = dir.name.toIntOrNull() ?: continue
                if (pid == myPid) continue
                val cmdlineFile = File(dir, "cmdline")
                if (cmdlineFile.exists()) {
                    val cmdline = runCatching { cmdlineFile.readText() }.getOrDefault("")
                    if (cmdline.contains(binaryName)) {
                        result.add(pid)
                    }
                }
            }
        } catch (_: Exception) {}
        return result
    }

    private fun killOrphanDaemons() {
        val pids = findProcessPids(BINARY_NAME)
        for (pid in pids) {
            Log.w(TAG, "Terminando proceso huerfano de Syncthing (PID $pid)...")
            try {
                android.os.Process.killProcess(pid)
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo matar PID $pid: ${e.message}")
            }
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

    @Volatile
    private var isExplicitlyStopping = false

    /**
     * Inicia el proceso de Syncthing en segundo plano con la sintaxis de Syncthing v2.x.
     */
    suspend fun start(onExit: (Int) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            isExplicitlyStopping = false
            if (isRunning) {
                Log.w(TAG, "Syncthing ya se encuentra en ejecucion.")
                return@runCatching
            }

            val binary = binaryFile
            if (!binary.exists() || !binary.canExecute()) {
                throw IOException(context.getString(R.string.engine_error_binary_missing, binary.absolutePath))
            }

            // Limpiar procesos huerfanos y locks previos
            killOrphanDaemons()
            val lockFile = File(homeDir, "syncthing.lock")
            if (lockFile.exists()) {
                Log.w(TAG, "Eliminando lock huerfano de ejecucion previa: ${lockFile.absolutePath}")
                lockFile.delete()
            }

            val apiKey = getOrCreateApiKey()
            val port = resolvePortForLaunch()

            val command = listOf(
                binary.absolutePath,
                "serve",
                "--home=${homeDir.absolutePath}",
                "--no-browser",
                "--no-restart",
                "--no-upgrade",
                "--gui-address=http://127.0.0.1:$port",
                "--log-file=${logFile.absolutePath}"
            )

            launchedPort = port
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putInt(KEY_PORT, port).apply()

            Log.i(TAG, "Iniciando Syncthing v2: ${command.joinToString(" ")}")

            val pb = ProcessBuilder(command)
                .directory(homeDir)
                .redirectErrorStream(true)

            pb.environment().apply {
                put("HOME", homeDir.absolutePath)
                put("STNOUPGRADE", "1")
                // Por entorno y no por CLI: /proc/<pid>/environ solo lo lee nuestro UID,
                // mientras que cmdline es legible por otras apps en API < 24 (y acababa en logcat)
                put("STGUIAPIKEY", apiKey)
            }

            val proc = pb.start()
            process = proc

            Thread {
                try {
                    val exitCode = proc.waitFor()
                    val wasExplicit = isExplicitlyStopping
                    isExplicitlyStopping = false
                    Log.i(TAG, "Syncthing finalizo con codigo: $exitCode (explicitStop=$wasExplicit)")
                    process = null
                    // Si se detuvo a peticion o por senal de terminacion (SIGTERM=143, SIGKILL=137), tratamos como salida normal
                    val cleanExitCode = if (wasExplicit || exitCode == 143 || exitCode == 137) 0 else exitCode
                    onExit(cleanExitCode)
                } catch (e: InterruptedException) {
                    Log.w(TAG, "Hilo de espera del proceso interrumpido", e)
                }
            }.start()
        }
    }

    /**
     * Detiene el proceso esperando a que termine y libere puertos y archivos de bloqueo.
     */
    suspend fun stop(): Unit = withContext(Dispatchers.IO) {
        isExplicitlyStopping = true
        val portToRelease = launchedPort ?: getSavedPort()
        process?.let { proc ->
            if (isAlive(proc)) {
                Log.i(TAG, "Deteniendo proceso de Syncthing...")
                proc.destroy()
                try {
                    var waitMs = 0
                    while (isAlive(proc) && waitMs < 2500) {
                        Thread.sleep(100)
                        waitMs += 100
                    }
                    if (isAlive(proc)) {
                        Log.w(TAG, "Proceso no finalizo tras 2.5s, forzando kill...")
                        forceKill(proc)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error esperando finalizacion del proceso", e)
                }
            }
        }
        killOrphanDaemons()
        waitForPortAvailable(portToRelease, 2000)
        // Cooldown para asegurar que los sockets del kernel (puerto de sync 22000 etc.) se liberen totalmente
        Thread.sleep(300)
        process = null
        launchedPort = null
    }

    /**
     * Retorna la API Key configurada para el daemon.
     */
    fun readApiKey(): String {
        return getOrCreateApiKey()
    }
}
