package dev.ncarvis.aolonglass

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

data class PhotoFaceReport(
    val originalName: String,
    val savedName: String,
    val previewBytes: ByteArray
)

object PhotoFaceStore {
    private const val MAX_INPUT_BYTES = 25L * 1024L * 1024L
    private const val FACE_SIZE = 360

    /** Creates a square 360x360 photo-face preview and stores it privately on the phone. */
    fun import(input: InputStream, originalName: String, appFilesDir: File): PhotoFaceReport {
        val bytes = input.use { source ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_INPUT_BYTES) {
                    throw IllegalArgumentException("Photo is larger than 25 MB.")
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("This file is not a readable image.")
        }

        var sample = 1
        while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 1440) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IllegalArgumentException("This image could not be decoded.")

        val side = minOf(decoded.width, decoded.height)
        val left = (decoded.width - side) / 2
        val top = (decoded.height - side) / 2
        val square = Bitmap.createBitmap(decoded, left, top, side, side)
        val face = Bitmap.createScaledBitmap(square, FACE_SIZE, FACE_SIZE, true)
        if (square !== decoded) square.recycle()
        if (face !== square) decoded.recycle()

        val folder = File(appFilesDir, "photo-faces")
        if (!folder.exists() && !folder.mkdirs()) {
            face.recycle()
            throw IllegalStateException("Could not create the photo-face library.")
        }

        val base = originalName.substringAfterLast('/').substringAfterLast('\\')
            .substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(60)
            .ifBlank { "photo-face" }
        var file = File(folder, "$base.jpg")
        var suffix = 2
        while (file.exists()) {
            file = File(folder, "$base-$suffix.jpg")
            suffix++
        }

        try {
            file.outputStream().buffered().use { output ->
                if (!face.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                    throw IllegalStateException("Could not save the photo-face image.")
                }
            }
            val preview = file.readBytes()
            return PhotoFaceReport(originalName, file.name, preview)
        } finally {
            face.recycle()
            if (decoded !== face) decoded.recycle()
        }
    }

    fun list(appFilesDir: File): List<File> =
        File(appFilesDir, "photo-faces")
            .listFiles { file -> file.isFile && file.extension.equals("jpg", true) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
}
