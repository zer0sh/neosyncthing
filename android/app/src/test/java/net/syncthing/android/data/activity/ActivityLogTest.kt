package net.syncthing.android.data.activity

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import net.syncthing.android.data.models.SyncthingEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityLogTest {

    private val fixedTime: (String) -> Long = { 1_000L }

    private fun itemEvent(id: Long, type: String, item: String, error: String? = null, action: String = "update") =
        SyncthingEvent(
            id = id,
            type = type,
            time = "2026-10-19T10:00:00Z",
            data = buildJsonObject {
                put("folder", "docs")
                put("item", item)
                put("type", "file")
                put("action", action)
                if (type == "ItemFinished") {
                    if (error == null) put("error", JsonNull) else put("error", error)
                }
            }
        )

    @Test
    fun `ItemStarted maps to incoming in-progress entry`() {
        val entry = ActivityLog.fromEvent(itemEvent(1, "ItemStarted", "a/report.pdf"), fixedTime)!!

        assertEquals(ActivityStatus.IN_PROGRESS, entry.status)
        assertEquals(ActivityDirection.INCOMING, entry.direction)
        assertEquals("report.pdf", entry.fileName)
        assertEquals("docs/a/report.pdf", entry.key)
    }

    @Test
    fun `ItemFinished with error maps to ERROR and null error to COMPLETED`() {
        val failed = ActivityLog.fromEvent(itemEvent(2, "ItemFinished", "x.txt", error = "permission denied"), fixedTime)!!
        val ok = ActivityLog.fromEvent(itemEvent(3, "ItemFinished", "x.txt"), fixedTime)!!

        assertEquals(ActivityStatus.ERROR, failed.status)
        assertEquals("permission denied", failed.error)
        assertEquals(ActivityStatus.COMPLETED, ok.status)
        assertNull(ok.error)
    }

    @Test
    fun `sync-conflict files are flagged as CONFLICT`() {
        val entry = ActivityLog.fromEvent(
            itemEvent(4, "ItemFinished", "notes.sync-conflict-20261019-100000-ABCDEFG.md"),
            fixedTime
        )!!

        assertEquals(ActivityStatus.CONFLICT, entry.status)
    }

    @Test
    fun `LocalChangeDetected maps to outgoing entry using path field`() {
        val event = SyncthingEvent(
            id = 5,
            type = "LocalChangeDetected",
            time = "2026-10-19T10:00:00Z",
            data = buildJsonObject {
                put("folder", "docs")
                put("path", "photos/img.jpg")
                put("type", "file")
                put("action", "deleted")
            }
        )

        val entry = ActivityLog.fromEvent(event, fixedTime)!!

        assertEquals(ActivityDirection.OUTGOING, entry.direction)
        assertEquals(ActivityAction.DELETE, entry.action)
        assertEquals("photos/img.jpg", entry.path)
    }

    @Test
    fun `unsupported or incomplete events are ignored`() {
        val unsupported = SyncthingEvent(id = 6, type = "StateChanged", time = "", data = buildJsonObject { put("folder", "docs") })
        val noFolder = SyncthingEvent(id = 7, type = "ItemStarted", time = "", data = buildJsonObject { put("item", "a") })

        assertNull(ActivityLog.fromEvent(unsupported, fixedTime))
        assertNull(ActivityLog.fromEvent(noFolder, fixedTime))
    }

    @Test
    fun `merge replaces pending entry when item finishes and keeps newest first`() {
        val started = ActivityLog.fromEvent(itemEvent(1, "ItemStarted", "a.txt"), fixedTime)!!
        val other = ActivityLog.fromEvent(itemEvent(2, "ItemStarted", "b.txt"), fixedTime)!!
        val finished = ActivityLog.fromEvent(itemEvent(3, "ItemFinished", "a.txt"), fixedTime)!!

        val log = ActivityLog.merge(emptyList(), listOf(started, other))
        val merged = ActivityLog.merge(log, listOf(finished))

        assertEquals(listOf(3L, 2L), merged.map { it.eventId })
        assertEquals(ActivityStatus.COMPLETED, merged.first().status)
    }

    @Test
    fun `merge caps the log size`() {
        val entries = (1L..10L).map { ActivityLog.fromEvent(itemEvent(it, "ItemFinished", "f$it"), fixedTime)!! }

        val merged = ActivityLog.merge(emptyList(), entries, max = 3)

        assertEquals(listOf(10L, 9L, 8L), merged.map { it.eventId })
    }

    @Test
    fun `filter selects by status`() {
        val entries = listOf(
            ActivityLog.fromEvent(itemEvent(1, "ItemStarted", "a"), fixedTime)!!,
            ActivityLog.fromEvent(itemEvent(2, "ItemFinished", "b"), fixedTime)!!,
            ActivityLog.fromEvent(itemEvent(3, "ItemFinished", "c", error = "boom"), fixedTime)!!
        )

        assertEquals(3, ActivityLog.filter(entries, ActivityFilter.ALL).size)
        assertEquals(listOf(1L), ActivityLog.filter(entries, ActivityFilter.IN_PROGRESS).map { it.eventId })
        assertEquals(listOf(2L), ActivityLog.filter(entries, ActivityFilter.COMPLETED).map { it.eventId })
        assertEquals(listOf(3L), ActivityLog.filter(entries, ActivityFilter.ERRORS).map { it.eventId })
        assertEquals(0, ActivityLog.filter(entries, ActivityFilter.CONFLICTS).size)
    }
}
