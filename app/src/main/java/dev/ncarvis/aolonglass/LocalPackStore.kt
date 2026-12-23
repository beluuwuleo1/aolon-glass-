package dev.ncarvis.aolonglass

import java.io.File
import java.io.InputStream

object LocalPackStore {
    private const val MAX_ARCHIVE_BYTES = 40L * 1024L * 1024L

    /** Saves a validated user-selected archive in app-private storage. */
    fun save(input: InputStream, originalName: String, appFilesDir: File): String {
        val folder = File(appFilesDir, "watch-face-packs")
        if (!folder.exists() && !folder.mkdirs()) {
            throw IllegalStateException("Could not create the local watch-face library.")
        }

        val cleaned = originalName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .trim('.')
            .ifBlank { "watch-face" }
            .let { if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip" }

        val stem = cleaned.removeSuffix(".zip").removeSuffix(".ZIP")
        var candidate = File(folder, "$stem.zip")
        var suffix = 2
        while (candidate.exists()) {
            candidate = File(folder, "$stem-$suffix.zip")
            suffix++
        }

        input.use { source ->
            candidate.outputStream().buffered().use { target ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = source.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_ARCHIVE_BYTES) {
                        candidate.delete()
                        throw IllegalArgumentException("Compressed archive exceeds 40 MB.")
                    }
                    target.write(buffer, 0, count)
                }
            }
        }
        return candidate.name
    }

    fun list(appFilesDir: File): List<File> =
        File(appFilesDir, "watch-face-packs")
            .listFiles { file -> file.isFile && file.extension.equals("zip", true) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
}
