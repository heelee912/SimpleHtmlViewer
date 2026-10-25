package com.triphtml.viewer.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlDocumentTest {
    @Test fun acceptsHtmlMimeEvenWithOpaqueUri() {
        assertTrue(HtmlDocument.matches("text/html", null, null, "42"))
        assertTrue(HtmlDocument.matches(null, "application/xhtml+xml", null, "42"))
    }

    @Test fun acceptsMislabelledHtmlFilesByName() {
        assertTrue(HtmlDocument.matches("text/plain", null, "Trip.HTM", "42"))
        assertTrue(HtmlDocument.matches("application/octet-stream", null, null, "Download/Trip.xhtml"))
    }

    @Test fun rejectsOrdinaryTextAndSimilarExtensions() {
        assertFalse(HtmlDocument.matches("text/plain", null, "notes.txt", "42"))
        assertFalse(HtmlDocument.matches("application/octet-stream", null, "archive.html.zip", "42"))
        assertFalse(HtmlDocument.matches(null, null, null, null))
    }
}
