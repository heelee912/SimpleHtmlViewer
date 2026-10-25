package com.triphtml.viewer.document

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * Keeps one imported HTML file when another app grants read access only for the current activity.
 * The complete copy is written before the active document changes; a failed import leaves it intact.
 */
class ImportedDocumentStore(private val context: Context) {
    private val directory = File(context.filesDir, "imported-documents")

    @Throws(IOException::class)
    fun import(source: DocumentSource): DocumentSource {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create imported document directory")
        val id = UUID.randomUUID().toString()
        val pending = File(directory, "$id.part")
        val saved = File(directory, "$id.html")
        try {
            source.openInput().use { input ->
                FileOutputStream(pending).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_IMPORT_BYTES) throw DocumentTooLargeException()
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            Files.move(pending.toPath(), saved.toPath(), StandardCopyOption.ATOMIC_MOVE)
            return DocumentSource.imported(context.contentResolver, uriFor(id), saved)
        } finally {
            pending.delete()
        }
    }

    fun restore(uri: Uri): DocumentSource? {
        if (uri.scheme != "content" || uri.authority != AUTHORITY || uri.pathSegments.size != 1) return null
        val id = uri.lastPathSegment?.takeIf { ID_PATTERN.matches(it) } ?: return null
        return DocumentSource.imported(context.contentResolver, uri, File(directory, "$id.html"))
    }

    /** Remove old copies after the new document and its location have been committed. */
    fun pruneExcept(currentUri: Uri) {
        val current = restore(currentUri)?.uri?.lastPathSegment
        directory.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".part") || file.name.endsWith(".html")) &&
                file.name.substringBeforeLast('.') != current
            ) {
                file.delete()
            }
        }
    }

    private fun uriFor(id: String): Uri = Uri.Builder().scheme("content").authority(AUTHORITY).appendPath(id).build()

    private companion object {
        const val AUTHORITY = "com.triphtml.viewer.imported"
        const val MAX_IMPORT_BYTES = 128L * 1024 * 1024
        val ID_PATTERN = Regex("[0-9a-fA-F-]{36}")
    }
}

class DocumentTooLargeException : IOException("Incoming HTML is too large to import")
