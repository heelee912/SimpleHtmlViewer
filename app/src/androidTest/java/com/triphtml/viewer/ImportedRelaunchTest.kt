package com.triphtml.viewer

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.triphtml.viewer.document.ReadingMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Run after FixtureSenderActivity opened a file and the viewer process was stopped. */
@RunWith(AndroidJUnit4::class)
class ImportedRelaunchTest {
    private val probe = ViewerProbe()

    @Test fun reopensAnImportedFileWithoutTheSendersTemporaryGrant() {
        val context = probe.instrumentation.targetContext
        assertTrue(ReadingMemory(context).documentUri.orEmpty().startsWith("content://com.triphtml.viewer.imported/"))
        assertEquals(0, context.contentResolver.persistedUriPermissions.size)
        probe.launch().use {
            probe.awaitReady()
            assertEquals("true", probe.js("window.fixtureReady"))
        }
        probe.forgetDocument()
    }
}
