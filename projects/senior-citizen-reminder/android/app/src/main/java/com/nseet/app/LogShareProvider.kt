package com.nseet.app

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File

/**
 * Serves diagnostic report files from `filesDir/shared/` to the app's own
 * share targets. The app deliberately has no AndroidX, so it cannot use
 * `androidx.core.content.FileProvider`; this is the minimal framework
 * equivalent.
 *
 * Authority: `${applicationId}.logshare` (declared in AndroidManifest.xml).
 * URI shape: `content://com.nseet.app.logshare/<file-name>.txt`.
 * The provider is not exported; access is granted per-Intent with
 * `FLAG_GRANT_READ_URI_PERMISSION`.
 */
class LogShareProvider : ContentProvider() {

    private val sharedDir: File?
        get() = context?.let { File(it.filesDir, "shared").apply { mkdirs() } }

    override fun onCreate(): Boolean = true

    private fun fileFor(uri: Uri): File? {
        val name = uri.lastPathSegment ?: return null
        // Never allow path traversal or sub-paths.
        if (name.contains('/') || name.contains('\\') || name == ".." || name == ".") return null
        val dir = sharedDir ?: return null
        val file = File(dir, name)
        return try {
            val dirPath = dir.canonicalPath
            val filePath = file.canonicalPath
            if (file.exists() && file.isFile && filePath.startsWith(dirPath + File.separator)) file else null
        } catch (_: Exception) {
            null
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val file = fileFor(uri) ?: return null
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = "text/plain"

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(columns)
        val file = fileFor(uri) ?: return cursor
        val values = columns.map { col ->
            when (col) {
                OpenableColumns.DISPLAY_NAME -> file.name
                OpenableColumns.SIZE -> file.length()
                else -> null
            }
        }.toTypedArray()
        cursor.addRow(values)
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
