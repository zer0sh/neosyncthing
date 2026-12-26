package net.syncthing.android.data.activity

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import net.syncthing.android.data.models.SyncthingEvent

/**
 * Traduce eventos REST de Syncthing a entradas de actividad y mantiene la bitacora acotada.
 *
 * - ItemStarted / ItemFinished: solo se emiten al aplicar cambios remotos (entrantes).
 * - LocalChangeDetected (/rest/events/disk): cambios locales que se anuncian a los pares (salientes).
 */
object ActivityLog {

    const val MAX_ENTRIES = 200
    private const val CONFLICT_MARKER = ".sync-conflict-"

    val SUPPORTED_EVENTS = setOf("ItemStarted", "ItemFinished", "LocalChangeDetected")

    fun fromEvent(event: SyncthingEvent, parseTimeMs: (String) -> Long): ActivityEntry? {
        if (event.type !in SUPPORTED_EVENTS) return null
        val data = event.data as? JsonObject ?: return null

        val folderId = data.string("folder") ?: return null
        val path = when (event.type) {
            "LocalChangeDetected" -> data.string("path")
            else -> data.string("item")
        }
        if (path.isNullOrBlank()) return null

        val error = data.string("error")?.takeIf { it.isNotBlank() }
        val isConflict = path.substringAfterLast('/').contains(CONFLICT_MARKER)
        val status = when {
            event.type == "ItemStarted" -> ActivityStatus.IN_PROGRESS
            error != null -> ActivityStatus.ERROR
            isConflict -> ActivityStatus.CONFLICT
            else -> ActivityStatus.COMPLETED
        }

        return ActivityEntry(
            eventId = event.id,
            folderId = folderId,
            path = path,
            itemType = data.string("type") ?: "file",
            action = parseAction(data.string("action")),
            direction = if (event.type == "LocalChangeDetected") ActivityDirection.OUTGOING else ActivityDirection.INCOMING,
            status = status,
            timestampMs = parseTimeMs(event.time),
            error = error
        )
    }

    /**
     * Inserta las entradas nuevas (orden cronologico) al inicio de la lista. Una entrada terminal
     * reemplaza a su ItemStarted pendiente para no duplicar el mismo archivo.
     */
    fun merge(current: List<ActivityEntry>, incoming: List<ActivityEntry>, max: Int = MAX_ENTRIES): List<ActivityEntry> {
        if (incoming.isEmpty()) return current
        val result = ArrayDeque(current)
        for (entry in incoming) {
            if (entry.status != ActivityStatus.IN_PROGRESS) {
                val pending = result.indexOfFirst { it.key == entry.key && it.status == ActivityStatus.IN_PROGRESS }
                if (pending >= 0) result.removeAt(pending)
            }
            result.addFirst(entry)
        }
        return result.take(max)
    }

    fun filter(entries: List<ActivityEntry>, filter: ActivityFilter): List<ActivityEntry> = when (filter) {
        ActivityFilter.ALL -> entries
        ActivityFilter.COMPLETED -> entries.filter { it.status == ActivityStatus.COMPLETED }
        ActivityFilter.IN_PROGRESS -> entries.filter { it.status == ActivityStatus.IN_PROGRESS }
        ActivityFilter.ERRORS -> entries.filter { it.status == ActivityStatus.ERROR }
        ActivityFilter.CONFLICTS -> entries.filter { it.status == ActivityStatus.CONFLICT }
    }

    private fun parseAction(raw: String?): ActivityAction = when (raw?.lowercase()) {
        "delete", "deleted" -> ActivityAction.DELETE
        "metadata" -> ActivityAction.METADATA
        else -> ActivityAction.UPDATE
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
}
