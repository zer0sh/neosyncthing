package net.syncthing.android.data

import java.io.File

/** Resuelve la ruta local donde se materializa una carpeta remota aceptada. */
object PendingFolderPaths {

    fun resolve(storageRoot: File, folderId: String, label: String): File {
        val folderName = label.ifBlank { folderId }.trim()
        return when {
            folderName.equals("Syncthing", ignoreCase = true) || folderId.equals("default", ignoreCase = true) ->
                File(storageRoot, "Syncthing")
            folderName.equals("Documents", ignoreCase = true) -> File(storageRoot, "Documents")
            folderName.equals("Download", ignoreCase = true) || folderName.equals("Downloads", ignoreCase = true) ->
                File(storageRoot, "Download")
            folderName.equals("Camera", ignoreCase = true) || folderName.equals("DCIM", ignoreCase = true) ->
                File(storageRoot, "DCIM/Camera")
            folderName.equals("Music", ignoreCase = true) -> File(storageRoot, "Music")
            folderName.equals("Pictures", ignoreCase = true) -> File(storageRoot, "Pictures")
            folderName.startsWith("Syncthing/", ignoreCase = true) -> File(storageRoot, folderName)
            else -> File(storageRoot, "Syncthing/$folderName")
        }
    }
}
