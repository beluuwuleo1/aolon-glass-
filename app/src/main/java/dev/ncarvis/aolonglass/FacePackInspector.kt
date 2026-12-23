package dev.ncarvis.aolonglass

import java.io.InputStream
import java.io.PushbackInputStream
import java.util.Locale
import java.util.zip.ZipInputStream

data class FacePackReport(
    val fileName: String,
    val entries: List<String>,
    val imageEntries: List<String>,
    val configEntries: List<String>,
    val previewBytes: ByteArray?,
    val warnings: List<String>,
    val expandedBytes: Long,
    val savedCopyName: String? = null
)

object FacePackInspector {
    private const val MAX_ENTRIES = 500
    private const val MAX_ENTRY_BYTES = 8L * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 32L * 1024 * 1024
    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp")
    private val configExtensions = setOf("json", "xml", "txt", "cfg", "ini")

    /**
     * Inspects a user-selected ZIP without extracting it to disk.
     * It rejects unsafe paths and applies expanded-size limits to reduce ZIP-bomb risk.
     * This is a local preview/validation step, not a verified Aolon upload format.
     */
    fun inspect(input: InputStream, fileName: String): FacePackReport {
        val entries = mutableListOf<String>()
        val images = mutableListOf<String>()
        val configs = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var preview: ByteArray? = null
        var total = 0L

        val checked = PushbackInputStream(input.buffered(), 4)
        val signature = ByteArray(4)
        var signatureLength = 0
        while (signatureLength < signature.size) {
            val count = checked.read(signature, signatureLength, signature.size - signatureLength)
            if (count < 0) break
            signatureLength += count
        }
        val validZipHeader = signatureLength == 4 &&
            signature[0] == 0x50.toByte() && signature[1] == 0x4B.toByte() &&
            (signature[2] == 0x03.toByte() || signature[2] == 0x05.toByte() || signature[2] == 0x07.toByte())
        if (!validZipHeader) {
            checked.close()
            throw IllegalArgumentException("This file is not a supported ZIP archive.")
        }
        checked.unread(signature, 0, signatureLength)
        ZipInputStream(checked).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entries.size >= MAX_ENTRIES) {
                    throw IllegalArgumentException("Archive has more than $MAX_ENTRIES entries.")
                }

                val rawName = entry.name.replace('\\', '/')
                val segments = rawName.split('/')
                if (rawName.startsWith("/") || segments.any { it == ".." } ||
                    rawName.startsWith("../") || Regex("^[A-Za-z]:").containsMatchIn(rawName)
                ) {
                    throw IllegalArgumentException("Unsafe archive path found: $rawName")
                }

                if (!entry.isDirectory) {
                    val bytes = zip.readBounded(MAX_ENTRY_BYTES)
                    total += bytes.size
                    if (total > MAX_TOTAL_BYTES) {
                        throw IllegalArgumentException("Expanded archive exceeds 32 MB.")
                    }
                    entries += rawName
                    val extension = rawName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    when {
                        extension in imageExtensions -> {
                            images += rawName
                            if (preview == null) preview = bytes
                        }
                        extension in configExtensions -> configs += rawName
                    }
                }
                zip.closeEntry()
            }
        }

        if (entries.isEmpty()) warnings += "No files were found in this archive."
        if (images.isEmpty()) warnings += "No PNG, JPG, JPEG, or WebP preview image was found."
        if (configs.isEmpty()) warnings += "No recognized text configuration file was found."
        warnings += "Archive inspection does not prove this pack is compatible with the GTR Ultra."
        warnings += "No files were sent to the watch."

        return FacePackReport(
            fileName = fileName,
            entries = entries,
            imageEntries = images,
            configEntries = configs,
            previewBytes = preview,
            warnings = warnings,
            expandedBytes = total
        )
    }

    private fun ZipInputStream.readBounded(limit: Long): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var count = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            count += read
            if (count > limit) throw IllegalArgumentException("A file in the archive exceeds 8 MB.")
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
