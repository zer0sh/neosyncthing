package net.syncthing.android.service

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class SyncthingRunner(private val context: Context) {

    companion object {
        private const val TAG = "SyncthingRunner"
        const val BINARY_NAME = "libsyncthingnative.so"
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
     * Inicia el proceso de Syncthing en segundo plano.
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

            val command = listOf(
                binary.absolutePath,
                "-home", homeDir.absolutePath,
                "-no-browser",
                "-no-restart",
                "-gui-address", "http://127.0.0.1:8384",
                "-logfile", logFile.absolutePath
            )

            Log.i(TAG, "Iniciando comando: ${command.joinToString(" ")}")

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
     * Extrae la API Key leyendo el archivo config.xml generado por Syncthing.
     */
    fun readApiKey(): String? {
        val configFile = File(homeDir, "config.xml")
        if (!configFile.exists()) return null
        return try {
            val content = configFile.readText()
            val match = Regex("<apikey>([a-zA-Z0-9-_]+)</apikey>").find(content)
            match?.groupValues?.get(1)
        } catch (e: Exception) {
            Log.e(TAG, "Error leyendo apiKey de config.xml", e)
            null
        }
    }
}
