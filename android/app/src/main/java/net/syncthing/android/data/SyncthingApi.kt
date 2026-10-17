package net.syncthing.android.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import net.syncthing.android.data.models.ConnectionsResponse
import net.syncthing.android.data.models.SystemConfig
import net.syncthing.android.data.models.SystemStatus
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
