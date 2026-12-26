package net.syncthing.android.data.activity

enum class ActivityDirection { INCOMING, OUTGOING }

enum class ActivityStatus { IN_PROGRESS, COMPLETED, ERROR, CONFLICT }

enum class ActivityAction { UPDATE, DELETE, METADATA }

enum class ActivityFilter { ALL, COMPLETED, IN_PROGRESS, ERRORS, CONFLICTS }

data class ActivityEntry(
    val eventId: Long,
    val folderId: String,
    val path: String,
    val itemType: String,
    val action: ActivityAction,
    val direction: ActivityDirection,
    val status: ActivityStatus,
    val timestampMs: Long,
    val error: String? = null,
    val sizeBytes: Long? = null
) {
    /** Identifica el mismo archivo entre ItemStarted e ItemFinished. */
    val key: String get() = "$folderId/$path"
    val fileName: String get() = path.substringAfterLast('/').substringAfterLast('\\')
}
