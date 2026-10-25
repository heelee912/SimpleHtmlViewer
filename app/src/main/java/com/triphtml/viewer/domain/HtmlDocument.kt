package com.triphtml.viewer.domain

import java.util.Locale

/** Recognizes HTML files even when a file provider reports a generic MIME type. */
object HtmlDocument {
    private val htmlMimeTypes = setOf("text/html", "application/xhtml+xml")
    private val htmlExtensions = listOf(".html", ".htm", ".xhtml")

    fun matches(intentMimeType: String?, providerMimeType: String?, displayName: String?, uriSegment: String?): Boolean =
        listOf(intentMimeType, providerMimeType).any { it?.lowercase(Locale.ROOT) in htmlMimeTypes } ||
            listOf(displayName, uriSegment).any { name ->
                val lower = name?.trim()?.lowercase(Locale.ROOT) ?: return@any false
                htmlExtensions.any { lower.length > it.length && lower.endsWith(it) }
            }
}
