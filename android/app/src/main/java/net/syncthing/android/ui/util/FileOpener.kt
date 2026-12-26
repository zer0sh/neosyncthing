package net.syncthing.android.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.util.Log
import android.widget.Toast
import net.syncthing.android.R
import java.io.File

object FileOpener {

    private const val TAG = "FileOpener"
    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val PRIMARY_VOLUME = "primary"

    /**
     * documentId de DocumentsUI para una ruta del almacenamiento principal ("primary:Syncthing/Fotos").
     * Devuelve null si la ruta no cuelga del almacenamiento principal ni es una ruta relativa.
     */
    fun primaryDocumentId(path: String, primaryRoot: String): String? {
        val trimmed = path.trim()
        val normalized = trimmed.trimEnd('/')
        val roots = listOf(primaryRoot.trimEnd('/'), "/storage/emulated/0", "/sdcard").distinct()
        val root = roots.firstOrNull { normalized == it || normalized.startsWith("$it/") }
        if (root != null) {
            val rel = normalized.removePrefix(root).trimStart('/')
            return if (rel.isEmpty()) "$PRIMARY_VOLUME:" else "$PRIMARY_VOLUME:$rel"
        }
        if (!trimmed.startsWith("/")) {
            val rel = trimmed.removePrefix("~/").trimStart('/')
            return if (rel.isEmpty()) "$PRIMARY_VOLUME:" else "$PRIMARY_VOLUME:$rel"
        }
        return null
    }

    fun resolveFolderFile(context: Context, path: String): File {
        val trimmed = path.trim()
        if (trimmed.startsWith("/")) {
            return File(trimmed)
        }
        val sub = trimmed.removePrefix("~/").trimStart('/')
        val external = File(Environment.getExternalStorageDirectory(), sub)
        if (external.exists() || !sub.contains("..")) {
            return external
        }
        return File(context.filesDir, "syncthing/$sub")
    }

    fun openFolder(context: Context, path: String): Boolean {
        val dir = resolveFolderFile(context, path)
        if (!dir.exists()) {
            dir.mkdirs()
        }

        // 1. Samsung My Files intent nativo (dispositivos Galaxy / OneUI)
        val samsungIntent = Intent("samsung.myfiles.intent.action.LAUNCH_MY_FILES").apply {
            putExtra("samsung.myfiles.intent.extra.START_PATH", dir.absolutePath)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (tryStart(context, samsungIntent)) return true

        // 2. DocumentsUI nativo de Android mediante content://
        val documentId = primaryDocumentId(path, Environment.getExternalStorageDirectory().absolutePath)
        if (documentId != null) {
            val docUri = DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, documentId)
            val viewDir = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            if (tryStart(context, viewDir)) return true

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val browse = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(DocumentsContract.EXTRA_INITIAL_URI, docUri)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                if (tryStart(context, browse)) return true
            }
        }

        // 3. FileProvider seguro
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                dir
            )
            val fpIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            if (tryStart(context, fpIntent)) return true
        } catch (e: Exception) {
            Log.w(TAG, "FileProvider no pudo resolver carpeta: ${e.message}")
        }

        Toast.makeText(context, R.string.file_manager_not_found, Toast.LENGTH_SHORT).show()
        return false
    }

    private fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        Log.w(TAG, "No se pudo iniciar intent (${intent.action}): ${e.message}")
        false
    }

    fun openFile(context: Context, file: File): Boolean {
        if (!file.exists()) {
            Toast.makeText(context, R.string.file_not_found, Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val extension = file.extension.lowercase()
            val mimeType = android.webkit.MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extension) ?: "*/*"

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Toast.makeText(context, R.string.file_no_app_to_open, Toast.LENGTH_SHORT).show()
            false
        }
    }
}
