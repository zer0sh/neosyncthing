package net.syncthing.android.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class PendingFolderPathsTest {

    private val root = File("/storage/emulated/0")

    private fun resolve(id: String, label: String) = PendingFolderPaths.resolve(root, id, label).path

    @Test
    fun `well-known labels map to standard Android directories`() {
        assertEquals("/storage/emulated/0/Documents", resolve("abc", "Documents"))
        assertEquals("/storage/emulated/0/Download", resolve("abc", "Downloads"))
        assertEquals("/storage/emulated/0/DCIM/Camera", resolve("abc", "camera"))
    }

    @Test
    fun `default folder maps to Syncthing root`() {
        assertEquals("/storage/emulated/0/Syncthing", resolve("default", "Default Folder"))
    }

    @Test
    fun `other folders go under Syncthing using label or id`() {
        assertEquals("/storage/emulated/0/Syncthing/Work", resolve("x1", " Work "))
        assertEquals("/storage/emulated/0/Syncthing/x1", resolve("x1", ""))
    }
}
