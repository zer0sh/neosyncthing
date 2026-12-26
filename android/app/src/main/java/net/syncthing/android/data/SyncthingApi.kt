package net.syncthing.android.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.put
import net.syncthing.android.data.models.*
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class SyncthingApi(
    var baseUrl: String = "http://127.0.0.1:8384",
    var apiKey: String = ""
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        // POST de carpetas/dispositivos nuevos parte de los defaults del core: enviar
        // explicitamente nuestros valores (p. ej. ignorePerms=true en Android)
        encodeDefaults = true
    }

    // Cliente HTTP con soporte para certificados autofirmados en loopback local
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(this@SyncthingApi.json)
        }
        engine {
            config {
                readTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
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

    suspend fun getFolderStats(): Result<Map<String, FolderStatsEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/stats/folder") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<Map<String, FolderStatsEntry>>()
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

    /**
     * PATCH parcial: el PUT del core parte de los valores por defecto y borraria
     * campos que la app no modela (introducer, compression, limites, etc.).
     */
    private suspend fun patch(path: String, body: JsonObject): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.patch("$baseUrl$path") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            if (response.status.value !in 200..299) {
                throw Exception("PATCH $path failed: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun patchDevice(deviceId: String, body: JsonObject): Result<Unit> =
        patch("/rest/config/devices/$deviceId", body)

    suspend fun patchFolder(folderId: String, body: JsonObject): Result<Unit> =
        patch("/rest/config/folders/$folderId", body)

    suspend fun patchOptions(body: JsonObject): Result<Unit> =
        patch("/rest/config/options", body)

    suspend fun patchGui(body: JsonObject): Result<Unit> =
        patch("/rest/config/gui", body)

    suspend fun getGuiConfig(): Result<GuiConfig> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/config/gui") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<GuiConfig>()
        }
    }

    suspend fun getOptions(): Result<DaemonOptions> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/config/options") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<DaemonOptions>()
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

    suspend fun getPendingFolders(): Result<Map<String, net.syncthing.android.data.models.PendingFolder>> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.get("$baseUrl/rest/cluster/pending/folders") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<Map<String, net.syncthing.android.data.models.PendingFolderEntry>>()

            raw.mapValues { (_, entry) ->
                val firstOffer = entry.offeredBy.entries.firstOrNull()
                net.syncthing.android.data.models.PendingFolder(
                    offeredBy = firstOffer?.key ?: "",
                    time = firstOffer?.value?.time ?: "",
                    label = firstOffer?.value?.label ?: "",
                    receiveEncrypted = firstOffer?.value?.receiveEncrypted ?: false,
                    remoteEncrypted = firstOffer?.value?.remoteEncrypted ?: false
                )
            }
        }
    }

    suspend fun dismissPendingFolder(folderId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.delete("$baseUrl/rest/cluster/pending/folders") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folderId)
            }
            if (response.status.value !in 200..299) {
                throw Exception("Failed to dismiss pending folder: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    private suspend fun getRawObject(path: String): Result<JsonObject> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl$path") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<JsonObject>()
        }
    }

    suspend fun getAllDevices(): Result<List<DeviceConfig>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/config/devices") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<List<DeviceConfig>>()
        }
    }

    suspend fun addIgnoredFolder(deviceId: String, folderId: String, label: String = ""): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dev = getRawObject("/rest/config/devices/$deviceId").getOrThrow()
            val current = dev["ignoredFolders"]?.jsonArray ?: JsonArray(emptyList())
            if (current.any { (it as? JsonObject)?.get("id")?.let { id -> (id as? JsonPrimitive)?.content } == folderId }) {
                return@runCatching
            }
            val entry = buildJsonObject {
                put("id", folderId)
                put("label", label)
                put("time", ConfigJson.nowIsoUtc())
            }
            patchDevice(deviceId, buildJsonObject { put("ignoredFolders", JsonArray(current + entry)) }).getOrThrow()
        }
    }

    suspend fun removeIgnoredFolder(deviceId: String, folderId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dev = getRawObject("/rest/config/devices/$deviceId").getOrThrow()
            val current = dev["ignoredFolders"]?.jsonArray ?: JsonArray(emptyList())
            val filtered = current.filterNot {
                (it as? JsonObject)?.get("id")?.let { id -> (id as? JsonPrimitive)?.content } == folderId
            }
            patchDevice(deviceId, buildJsonObject { put("ignoredFolders", JsonArray(filtered)) }).getOrThrow()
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

    /** Mantiene las entradas existentes (encryptionPassword, introducedBy) de los dispositivos conservados. */
    suspend fun setFolderDevices(folderId: String, deviceIds: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val folder = getRawObject("/rest/config/folders/$folderId").getOrThrow()
            val current = folder["devices"]?.jsonArray ?: JsonArray(emptyList())
            patchFolder(folderId, buildJsonObject {
                put("devices", ConfigJson.mergeFolderDevices(current, deviceIds))
            }).getOrThrow()
        }
    }

    suspend fun pauseFolder(folderId: String): Boolean =
        patchFolder(folderId, buildJsonObject { put("paused", true) }).isSuccess

    suspend fun resumeFolder(folderId: String): Boolean =
        patchFolder(folderId, buildJsonObject { put("paused", false) }).isSuccess

    suspend fun scanFolder(folder: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/db/scan") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folder)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun getEvents(
        since: Long = 0,
        timeout: Int = 0,
        limit: Int = 0,
        events: List<String> = emptyList()
    ): Result<List<SyncthingEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/events") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                if (since > 0) url.parameters.append("since", since.toString())
                if (timeout > 0) url.parameters.append("timeout", timeout.toString())
                if (limit > 0) url.parameters.append("limit", limit.toString())
                if (events.isNotEmpty()) url.parameters.append("events", events.joinToString(","))
            }.body<List<SyncthingEvent>>()
        }
    }

    /** Eventos LocalChangeDetected/RemoteChangeDetected: excluidos de /rest/events por defecto. */
    suspend fun getDiskEvents(since: Long = 0, timeout: Int = 0, limit: Int = 0): Result<List<SyncthingEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/events/disk") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                if (since > 0) url.parameters.append("since", since.toString())
                if (timeout > 0) url.parameters.append("timeout", timeout.toString())
                if (limit > 0) url.parameters.append("limit", limit.toString())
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

    suspend fun getDiscovery(): Result<Map<String, DiscoveryEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/system/discovery") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }.body<Map<String, DiscoveryEntry>>()
        }
    }

    suspend fun shutdown(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/system/shutdown") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
            }
            response.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun getFolderIgnores(folderId: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.get("$baseUrl/rest/db/ignores") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folderId)
            }
            if (response.status.value in 200..299) {
                response.body<FolderIgnores>().ignore
            } else {
                emptyList()
            }
        }
    }

    suspend fun setFolderIgnores(folderId: String, ignores: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post("$baseUrl/rest/db/ignores") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folderId)
                contentType(ContentType.Application.Json)
                setBody(FolderIgnores(ignore = ignores))
            }
            if (response.status.value !in 200..299) {
                throw Exception("Error guardando reglas ignores: HTTP ${response.status.value}")
            }
            Unit
        }
    }

    suspend fun getFolderNeed(folderId: String, page: Int = 1, perpage: Int = 100): Result<FolderNeedResponse> = withContext(Dispatchers.IO) {
        runCatching {
            client.get("$baseUrl/rest/db/need") {
                if (apiKey.isNotEmpty()) header("X-API-Key", apiKey)
                url.parameters.append("folder", folderId)
                url.parameters.append("page", page.toString())
                url.parameters.append("perpage", perpage.toString())
            }.body<FolderNeedResponse>()
        }
    }
}
