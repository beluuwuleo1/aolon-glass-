package dev.ncarvis.aolonglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FacePackInspectorTest {
    private fun archive(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, body) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun assertRejected(bytes: ByteArray, expectedMessage: String) {
        try {
            FacePackInspector.inspect(ByteArrayInputStream(bytes), "invalid.zip")
            throw AssertionError("Expected archive to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(
                "Expected message containing '$expectedMessage', got '${expected.message}'",
                expected.message!!.contains(expectedMessage)
            )
        }
    }

    @Test
    fun inspectsImagesAndConfiguration() {
        val bytes = archive(
            "preview.png" to "not-a-real-png-but-an-entry",
            "config.json" to """{"width":240}""",
            "assets/background.bin" to "opaque"
        )
        val report = FacePackInspector.inspect(ByteArrayInputStream(bytes), "sample.zip")
        assertEquals(3, report.entries.size)
        assertEquals(listOf("preview.png"), report.imageEntries)
        assertEquals(listOf("config.json"), report.configEntries)
        assertTrue(report.warnings.any { it.contains("does not prove") })
    }

    @Test
    fun rejectsZipSlipPaths() {
        assertRejected(archive("../outside.txt" to "nope"), "Unsafe archive path")
    }

    @Test
    fun rejectsBackslashTraversalPaths() {
        assertRejected(archive("folder\\..\\outside.txt" to "nope"), "Unsafe archive path")
    }

    @Test
    fun rejectsAbsoluteAndWindowsDrivePaths() {
        assertRejected(archive("/outside.txt" to "nope"), "Unsafe archive path")
        assertRejected(archive("C:/outside.txt" to "nope"), "Unsafe archive path")
    }

    @Test
    fun rejectsEntriesLargerThanEightMegabytes() {
        val oversized = "x".repeat(8 * 1024 * 1024 + 1)
        assertRejected(archive("large.bin" to oversized), "exceeds 8 MB")
    }

    @Test
    fun rejectsArchivesWithMoreThanFiveHundredEntries() {
        val entries = (1..501).map { "file-$it.txt" to "x" }.toTypedArray()
        assertRejected(archive(*entries), "more than 500 entries")
    }

    @Test
    fun emptyArchiveReturnsHelpfulWarning() {
        val report = FacePackInspector.inspect(
            ByteArrayInputStream(archive()),
            "empty.zip"
        )
        assertTrue(report.entries.isEmpty())
        assertTrue(report.warnings.any { it.contains("No files") })
    }

    @Test
    fun rejectsNonZipInput() {
        assertRejected("not a zip".toByteArray(), "not a supported ZIP")
    }
}
