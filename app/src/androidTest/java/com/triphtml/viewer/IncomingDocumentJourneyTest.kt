package com.triphtml.viewer

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.triphtml.viewer.document.ReadingMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IncomingDocumentJourneyTest {
    private val probe = ViewerProbe()

    @Test fun openWithAndShareKeepHtmlAfterTheSenderGrantEnds() {
        probe.forgetDocument()
        try {
            send(Intent.ACTION_VIEW, "trip.html", "text/html")
            probe.awaitForegroundViewer()
            probe.awaitReady()
            val firstAddress = probe.js("location.href")
            assertEquals("true", probe.js("window.fixtureReady"))
            val firstDocument = ReadingMemory(probe.instrumentation.targetContext).documentUri
            assertNotNull(firstDocument)
            assertTrue(firstDocument!!.startsWith("content://com.triphtml.viewer.imported/"))
            assertEquals(0, probe.instrumentation.targetContext.contentResolver.persistedUriPermissions.size)

            val firstActivity = requireNotNull(probe.activity)
            probe.instrumentation.runOnMainSync { firstActivity.recreate() }
            probe.await("The first viewer was not recreated") { firstActivity.isDestroyed }
            probe.awaitForegroundViewer()
            probe.awaitReady()
            assertEquals(firstDocument, ReadingMemory(probe.instrumentation.targetContext).documentUri)

            val recreated = requireNotNull(probe.activity)
            probe.instrumentation.runOnMainSync { recreated.finish() }
            probe.await("The recreated viewer did not finish") { recreated.isDestroyed }
            val targetContext = probe.instrumentation.targetContext
            targetContext.startActivity(Intent(targetContext, ViewerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            probe.awaitForegroundViewer()
            probe.awaitReady()
            assertEquals(firstAddress, probe.js("location.href"))

            send(Intent.ACTION_SEND, "other.html", "text/plain")
            probe.awaitForegroundViewer()
            probe.await("The shared HTML was not opened") { probe.js("location.href") != firstAddress }
            probe.awaitReady()
            assertNotEquals(firstAddress, probe.js("location.href"))
            val sharedAddress = probe.js("location.href")
            val sharedDocument = ReadingMemory(probe.instrumentation.targetContext).documentUri
            assertNotNull(sharedDocument)
            assertEquals(0, probe.instrumentation.targetContext.contentResolver.persistedUriPermissions.size)

            send(Intent.ACTION_SEND, "notes.txt", "text/plain")
            probe.awaitForegroundViewer()
            val warning = probe.instrumentation.targetContext.getString(R.string.unsupported_document)
            assertNotNull(probe.device.wait(Until.findObject(By.text(warning)), 5_000))
            assertEquals(sharedAddress, probe.js("location.href"))
            assertEquals(sharedDocument, ReadingMemory(probe.instrumentation.targetContext).documentUri)
        } finally {
            probe.activity?.let { activity -> probe.instrumentation.runOnMainSync { activity.finish() } }
            probe.forgetDocument()
        }
    }

    private fun send(action: String, document: String, mime: String) {
        val testContext = probe.instrumentation.context
        testContext.startActivity(
            Intent(testContext, FixtureSenderActivity::class.java)
                .putExtra("action", action)
                .putExtra("document", document)
                .putExtra("mime", mime)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
