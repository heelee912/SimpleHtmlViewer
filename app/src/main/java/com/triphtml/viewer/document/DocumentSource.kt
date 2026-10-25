package com.triphtml.viewer.document

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.WebResourceResponse
import com.triphtml.viewer.domain.DocumentAddress
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream

/**
 * The one file the user chose or opened from another app. Only this URI is ever read: no filesystem path,
 * sibling file or folder grant is inferred. Picker files keep a durable grant and read the original;
 * a deleted or revoked picker file is reported as unavailable. When an incoming grant cannot be kept,
 * ImportedDocumentStore gives this source an app-private copy instead.
 */
class DocumentSource(
    private val resolver: ContentResolver,
    val uri: Uri,
    private var access: DocumentAccess = DocumentAccess.PERSISTED,
    private val importedFile: File? = null,
) {
    val address = DocumentAddress(uri.toString())
    val isDurable: Boolean get() = importedFile != null || access == DocumentAccess.PERSISTED

    /** Keeps read access across reboots. Throws when the provider did not grant a persistable read. */
    fun takeReadPermission(resultFlags: Int) {
        val read = resultFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (read == 0) throw SecurityException("No read grant")
        resolver.takePersistableUriPermission(uri, read)
        if (!hasReadPermission()) throw SecurityException("No persisted read grant")
        access = DocumentAccess.PERSISTED
    }

    /** Open-with/share grants are usually temporary. Keep them only when Android explicitly allows it. */
    fun useIncomingReadPermission(resultFlags: Int) {
        if (hasReadPermission()) {
            access = DocumentAccess.PERSISTED
            return
        }
        val persistableRead = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        if (resultFlags and persistableRead != persistableRead) return
        try {
            takeReadPermission(resultFlags)
        } catch (_: SecurityException) {
            access = DocumentAccess.TEMPORARY
        } catch (_: IllegalArgumentException) {
            access = DocumentAccess.TEMPORARY
        }
    }

    fun hasReadPermission(): Boolean =
        if (importedFile != null) importedFile.isFile
        else resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }

    fun releaseReadPermission() {
        if (importedFile != null || !isDurable) return
        try {
            resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // The provider may already have revoked this grant. Nothing is left to release.
        }
    }

    @Throws(IOException::class)
    fun verifyReadable() {
        openInput().use { it.read() }
    }

    @Throws(IOException::class)
    internal fun openInput(): InputStream {
        if (importedFile != null) return FileInputStream(importedFile)
        if (isDurable && !hasReadPermission()) throw SecurityException("Persisted grant was revoked")
        return resolver.openInputStream(uri) ?: throw IOException("Provider returned no stream")
    }

    /** The provider's display name. Call off the main thread because providers may block. */
    fun displayName(): String? = try {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            // Some providers ignore the projection, so the column is looked up by name.
            val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column >= 0 && cursor.moveToFirst() && !cursor.isNull(column)) {
                cursor.getString(column)
            } else {
                null
            }
        }
    } catch (_: RuntimeException) {
        null // The title is only a label. verifyReadable() and read() report real access failures.
    }

    /** Streams the HTML to WebView. The page's own charset or BOM decides the encoding. */
    @Throws(IOException::class)
    fun read(): WebResourceResponse {
        return WebResourceResponse(
            "text/html", null, 200, "OK",
            mapOf(
                "Cache-Control" to "no-store",
                "Content-Security-Policy" to "frame-src 'none'; object-src 'none'; form-action 'none'; worker-src 'none'",
            ),
            openInput(),
        )
    }

    companion object {
        internal fun imported(resolver: ContentResolver, uri: Uri, file: File) =
            DocumentSource(resolver, uri, DocumentAccess.PERSISTED, file)

        fun blocked(status: Int, message: String) = WebResourceResponse(
            "text/plain", "UTF-8", status, "Unavailable", mapOf("Cache-Control" to "no-store"),
            ByteArrayInputStream(message.toByteArray(Charsets.UTF_8)),
        )
    }
}

enum class DocumentAccess { PERSISTED, TEMPORARY }
