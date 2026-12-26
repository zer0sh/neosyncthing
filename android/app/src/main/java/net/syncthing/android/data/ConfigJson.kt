package net.syncthing.android.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import net.syncthing.android.data.models.FolderVersioningConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Helpers puros para construir cuerpos PATCH sin perder campos que la app no modela. */
object ConfigJson {

    fun nowIsoUtc(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(now)

    /**
     * Conserva las entradas existentes de los dispositivos que siguen compartidos
     * (introducedBy, encryptionPassword) y agrega entradas minimas para los nuevos.
     */
    fun mergeFolderDevices(current: JsonArray, wantedIds: List<String>): JsonArray {
        val wanted = wantedIds.filter { it.isNotBlank() }.distinct()
        val existingById = current.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = (obj["deviceID"] as? JsonPrimitive)?.content ?: return@mapNotNull null
            id to obj
        }.toMap()
        return JsonArray(wanted.map { id ->
            existingById[id] ?: buildJsonObject { put("deviceID", id) }
        })
    }
}

/** Presets de versionado expuestos en la UI (tipo -> parametros por defecto). */
object FolderVersioning {

    private val presets: Map<String, Map<String, String>> = mapOf(
        "trashcan" to mapOf("cleanoutDays" to "30"),
        "simple" to mapOf("keep" to "5"),
        "staggered" to mapOf("maxAge" to "2592000", "cleanInterval" to "3600")
    )

    fun toModel(type: String): FolderVersioningConfig {
        val params = presets[type] ?: return FolderVersioningConfig()
        return FolderVersioningConfig(type = type, params = params)
    }

    fun toJson(type: String): JsonObject = buildJsonObject {
        val params = presets[type]
        put("type", if (params == null) "" else type)
        put("params", JsonObject(params.orEmpty().mapValues { JsonPrimitive(it.value) }))
    }
}
