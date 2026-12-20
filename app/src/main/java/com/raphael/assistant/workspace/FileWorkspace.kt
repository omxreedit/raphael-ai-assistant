package com.raphael.assistant.workspace

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.raphael.assistant.data.model.ManagedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * SAF-based workspace. The user picks a folder; we only operate within granted URIs.
 * This avoids raw storage permission abuse and keeps access user-controlled.
 */
class FileWorkspace(private val context: Context) {

    fun persistPermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
    }

    suspend fun listChildren(treeUri: Uri): Result<List<ManagedFile>> = withContext(Dispatchers.IO) {
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val result = mutableListOf<ManagedFile>()
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED
                ),
                null, null, null
            )?.use { c ->
                val idIdx = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (c.moveToNext()) {
                    val childDocId = c.getString(idIdx)
                    val name = c.getString(nameIdx) ?: "(unnamed)"
                    val mime = c.getString(mimeIdx)
                    val size = if (c.isNull(sizeIdx)) null else c.getLong(sizeIdx)
                    val mod = if (c.isNull(modIdx)) null else c.getLong(modIdx)
                    val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    result += ManagedFile(
                        uri = childUri.toString(),
                        name = name,
                        mimeType = mime,
                        size = size,
                        isDirectory = isDir,
                        lastModified = mod
                    )
                }
            }
            result.sortedWith(compareBy<ManagedFile> { !it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    suspend fun readText(uri: Uri, maxChars: Int = 60_000): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input)).use { reader ->
                    val sb = StringBuilder()
                    val buf = CharArray(4096)
                    var total = 0
                    while (total < maxChars) {
                        val n = reader.read(buf, 0, minOf(buf.size, maxChars - total))
                        if (n <= 0) break
                        sb.append(buf, 0, n)
                        total += n
                    }
                    if (total >= maxChars) sb.append("\n\n[...truncated for safety/size...]")
                    sb.toString()
                }
            } ?: error("Unable to open file")
        }
    }

    suspend fun writeText(treeUri: Uri, displayName: String, mime: String, content: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                val newUri = DocumentsContract.createDocument(context.contentResolver, parentUri, mime, displayName)
                    ?: error("Could not create document (permission denied or invalid location)")
                context.contentResolver.openOutputStream(newUri, "wt")?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("Could not write file")
                newUri
            }
        }

    suspend fun overwriteText(uri: Uri, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not open file for writing")
        }
    }

    suspend fun delete(uri: Uri): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
    }
}
