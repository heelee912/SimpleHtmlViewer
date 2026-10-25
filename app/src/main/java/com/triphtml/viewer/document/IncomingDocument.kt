package com.triphtml.viewer.document

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Parcelable

/** Translates Android's Open with and Share requests into one file to read. */
data class IncomingDocument(val uri: Uri, val mimeType: String?, val grantFlags: Int) {
    companion object {
        fun isOpenRequest(intent: Intent): Boolean = intent.action == Intent.ACTION_VIEW || intent.action == Intent.ACTION_SEND

        fun from(intent: Intent): IncomingDocument? {
            val uri = when (intent.action) {
                Intent.ACTION_VIEW -> intent.data ?: intent.clipData?.firstUri()
                Intent.ACTION_SEND -> intent.streamUri() ?: intent.clipData?.firstUri() ?: intent.data
                else -> null
            } ?: return null
            if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
            return IncomingDocument(uri, intent.type, intent.flags)
        }

        private fun android.content.ClipData.firstUri(): Uri? =
            if (itemCount > 0) getItemAt(0).uri else null

        @Suppress("DEPRECATION")
        private fun Intent.streamUri(): Uri? = getParcelableExtra<Parcelable>(Intent.EXTRA_STREAM) as? Uri
    }
}
