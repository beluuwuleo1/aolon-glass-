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
        val bytes = archive("../outside.txt" to "nope")
        try {
            FacePackInspector.inspect(ByteArrayInputStream(bytes), "unsafe.zip")
            throw AssertionError("Expected unsafe path to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("Unsafe archive path"))
        }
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
        try {
            FacePackInspector.inspect(
                ByteArrayInputStream("not a zip".toByteArray()),
                "notes.txt"
            )
            throw AssertionError("Expected non-ZIP input to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("not a supported ZIP"))
        }
    }
}
