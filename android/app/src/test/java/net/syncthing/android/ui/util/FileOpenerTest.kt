package net.syncthing.android.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileOpenerTest {

    private val root = "/storage/emulated/0"

    @Test
    fun `nested path keeps every segment in the document id`() {
        assertEquals("primary:Syncthing/My Photos", FileOpener.primaryDocumentId("/storage/emulated/0/Syncthing/My Photos/", root))
    }

    @Test
    fun `storage root maps to empty relative path`() {
        assertEquals("primary:", FileOpener.primaryDocumentId("/storage/emulated/0", root))
    }

    @Test
    fun `sdcard alias is accepted`() {
        assertEquals("primary:Download", FileOpener.primaryDocumentId("/sdcard/Download", root))
    }

    @Test
    fun `paths outside primary storage are rejected`() {
        assertNull(FileOpener.primaryDocumentId("/storage/1234-5678/Music", root))
        assertNull(FileOpener.primaryDocumentId("/storage/emulated/01/Music", root))
    }
}
