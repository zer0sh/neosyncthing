package net.syncthing.android.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.widget.Toast
import java.io.File

object FileOpener {

    fun openFolder(context: Context, path: String): Boolean {
        // Ensure directory exists on disk
        val dir = File(path)
        if (!dir.exists()) {
            dir.mkdirs()
        }

        val primaryPrefix = Environment.getExternalStorageDirectory().absolutePath
        val relativePath = if (path.startsWith(primaryPrefix)) {
            path.removePrefix(primaryPrefix).trimStart('/')
        } else if (path.startsWith("/storage/emulated/0")) {
            path.removePrefix("/storage/emulated/0").trimStart('/')
        } else {
            ""
        }

        // Method 1: Android DocumentsUI content URI for primary external storage
        if (relativePath.isNotEmpty()) {
            try {
                val docUri = Uri.parse("content://com.android.externalstorage.documents/document/primary:$relativePath")
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
            }
        }

        // Method 2: Intent with resource/folder MIME type
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.fromFile(dir), "resource/folder")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            return true
        } catch (_: Exception) {
        }

        // Method 3: Generic open document / tree fallback
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            return true
        } catch (_: Exception) {
            Toast.makeText(context, "No se encontro aplicacion de explorador de archivos", Toast.LENGTH_SHORT).show()
            return false
        }
    }
}
