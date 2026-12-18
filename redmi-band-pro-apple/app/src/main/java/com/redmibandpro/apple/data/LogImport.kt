package com.redmibandpro.apple.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import club.touchtech.openmemeband.protocol.keyimport.FoundKey
import club.touchtech.openmemeband.protocol.keyimport.MiFitnessLogs
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LogImport {
    suspend fun findKeys(context: Context, uri: Uri): List<FoundKey> = withContext(Dispatchers.IO) {
        val logs = MiFitnessLogs()
        val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't open the selected file")
        BufferedInputStream(input).use { scan(it, logs, 0) }
        logs.results()
    }

    /** Scans a user-selected Mi Fitness log folder without broad file access permission. */
    suspend fun findKeysInTree(context: Context, treeUri: Uri): List<FoundKey> = withContext(Dispatchers.IO) {
        val logs = MiFitnessLogs()
        val resolver = context.contentResolver
        var scanned = 0
        fun scanTree(documentId: String, depth: Int) {
            if (depth > 5 || scanned >= 80) return
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
            resolver.query(
                children,
                arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE),
                null, null, null,
            )?.use { cursor ->
                while (cursor.moveToNext() && scanned < 80) {
                    val id = cursor.getString(0) ?: continue
                    val name = cursor.getString(1).orEmpty()
                    val mime = cursor.getString(2).orEmpty()
                    if (mime == Document.MIME_TYPE_DIR) {
                        scanTree(id, depth + 1)
                    } else if (name.lowercase().let {
                            it.endsWith(".zip") || it.endsWith(".log") || it.endsWith(".txt") || it.endsWith(".bak") || it.contains(".log.")
                        }
                    ) {
                        scanned++
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        runCatching {
                            resolver.openInputStream(fileUri)?.let { BufferedInputStream(it).use { stream -> scan(stream, logs, 0) } }
                        }
                    }
                }
            }
        }
        scanTree(DocumentsContract.getTreeDocumentId(treeUri), 0)
        logs.results()
    }

    private fun scan(input: BufferedInputStream, logs: MiFitnessLogs, depth: Int) {
        if (!isZip(input)) {
            input.bufferedReader().use(logs::scan)
            return
        }
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val entryStream = BufferedInputStream(NonClosing(zip))
                if (entry.name.endsWith(".zip", ignoreCase = true) && depth < 2) {
                    scan(entryStream, logs, depth + 1)
                } else if (entry.name.endsWith(".log", true) || entry.name.endsWith(".txt", true)) {
                    entryStream.bufferedReader().use(logs::scan)
                }
                zip.closeEntry()
            }
        }
    }

    private fun isZip(input: BufferedInputStream): Boolean {
        input.mark(4)
        val magic = ByteArray(4)
        val count = input.read(magic)
        input.reset()
        return count >= 2 && magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte()
    }

    private class NonClosing(private val inner: InputStream) : InputStream() {
        override fun read(): Int = inner.read()
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = inner.read(buffer, offset, length)
        override fun close() = Unit
    }
}
