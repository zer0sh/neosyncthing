package net.syncthing.android.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import net.syncthing.android.data.models.*
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class SyncthingApi(
    private val baseUrl: String = "http://127.0.0.1:8384",
    var apiKey: String = ""
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // Cliente HTTP con soporte para certificados autofirmados en loopback local
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(this@SyncthingApi.json)
        }
        engine {
            config {
                val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
                    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                })
                val sslContext = SSLContext.getInstance("TLS").apply {
                    init(null, trustAllCerts, SecureRandom())
                }
                sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
                hostnameVerifier { _, _ -> true }
            }
        }
    }

    suspend fun getStatus(): Result<SystemStatus> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/system/status") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<SystemStatus>()
        }
    }

    suspend fun getConfig(): Result<SystemConfig> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/system/config") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<SystemConfig>()
        }
    }

    suspend fun getConnections(): Result<ConnectionsResponse> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/system/connections") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<ConnectionsResponse>()
        }
    }

    suspend fun getFolderCompletion(folder: String): Result<FolderCompletion> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/db/completion") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folder)
            }.body<FolderCompletion>()
        }
    }

    suspend fun getFolderStatus(folder: String): Result<FolderStatus> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/db/status") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folder)
            }.body<FolderStatus>()
        }
    }

    suspend fun saveConfig(config: SystemConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.post("$baseUrl/rest/system/config") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(config)
            }
            Unit
        }
    }

    suspend fun pauseAll(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/system/pause") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun resumeAll(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/system/resume") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun pauseDevice(deviceId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/system/pause") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("device", deviceId)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun resumeDevice(deviceId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/system/resume") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("device", deviceId)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun addDevice(device: DeviceConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/config/devices") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(device)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to add device: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun updateDevice(device: DeviceConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.put("$baseUrl/rest/config/devices/${device.deviceID}") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(device)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to update device: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.delete("$baseUrl/rest/config/devices/$deviceId") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to delete device: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun getPendingDevices(): Result<Map<String, net.syncthing.android.data.models.PendingDevice>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/cluster/pending/devices") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<Map<String, net.syncthing.android.data.models.PendingDevice>>()
        }
    }

    suspend fun dismissPendingDevice(deviceId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.delete("$baseUrl/rest/cluster/pending/devices") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("device", deviceId)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to dismiss pending device: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun addFolder(folder: FolderConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/config/folders") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(folder)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to add folder: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.delete("$baseUrl/rest/config/folders/$folderId") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to delete folder: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun getFolderConfig(folderId: String): Result<FolderConfig> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/config/folders/$folderId") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<FolderConfig>()
        }
    }

    suspend fun updateFolderConfig(folder: FolderConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.put("$baseUrl/rest/config/folders/${folder.id}") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(folder)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to update folder: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun pauseFolder(folderId: String): Boolean = withContext(Dispatchers.IO) {
        val cfg = getFolderConfig(folderId).getOrNull() ?: return@withContext false
        updateFolderConfig(cfg.copy(paused = true)).isSuccess
    }

    suspend fun resumeFolder(folderId: String): Boolean = withContext(Dispatchers.IO) {
        val cfg = getFolderConfig(folderId).getOrNull() ?: return@withContext false
        updateFolderConfig(cfg.copy(paused = false)).isSuccess
    }

    suspend fun scanFolder(folder: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/db/scan") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folder)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun getEvents(since: Long = 0, limit: Int = 50): Result<List<SyncthingEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/events") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("since", since.toString())
                url.parameters.append("limit", limit.toString())
            }.body<List<SyncthingEvent>>()
        }
    }

    suspend fun ping(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.get("$baseUrl/rest/system/ping") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun shutdown(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/system/shutdown") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }
}
