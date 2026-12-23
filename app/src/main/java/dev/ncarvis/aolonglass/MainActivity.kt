package dev.ncarvis.aolonglass

import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AolonGlassApp(initialSavedPacks = LocalPackStore.list(filesDir).map { it.name }, initialSavedPhotos = PhotoFaceStore.list(filesDir).map { it.name }, onInspect = { uri, name -> inspectUri(uri, name) }, onPhotoImport = { uri, name -> importPhoto(uri, name) }) }
    }

    private fun displayName(uri: Uri): String? = contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }

    private fun importPhoto(uri: Uri, name: String): PhotoFaceReport {
        val stream = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Android could not open this image.")
        return PhotoFaceStore.import(stream, displayName(uri) ?: name, filesDir)
    }

    private fun inspectUri(uri: Uri, name: String): FacePackReport {
        val reportStream = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Android could not open this file.")
        val actualName = displayName(uri) ?: name
        val report = FacePackInspector.inspect(reportStream, actualName)
        val saveStream = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Android could not reopen this file to save it.")
        val savedName = LocalPackStore.save(saveStream, actualName, filesDir)
        return report.copy(savedCopyName = savedName)
    }
}

private enum class GlassMode(val title: String, val subtitle: String) {
    FROSTED("Frosted", "Balanced diffusion"),
    CLEAR("Clear", "Light and transparent"),
    BLUR("Blur", "Soft warm diffusion")
}

@Composable
private fun AolonGlassApp(
    initialSavedPacks: List<String>,
    initialSavedPhotos: List<String>,
    onInspect: (Uri, String) -> FacePackReport,
    onPhotoImport: (Uri, String) -> PhotoFaceReport
) {
    var mode by remember { mutableStateOf(GlassMode.FROSTED) }
    var report by remember { mutableStateOf<FacePackReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var savedPacks by remember { mutableStateOf(initialSavedPacks) }
    var photoReport by remember { mutableStateOf<PhotoFaceReport?>(null) }
    var savedPhotos by remember { mutableStateOf(initialSavedPhotos) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            error = null
            report = null
            try {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "watch-face.zip"
                report = onInspect(uri, name)
                report?.savedCopyName?.let { savedPacks = (listOf(it) + savedPacks).distinct() }
            } catch (e: Exception) {
                error = e.message ?: "Could not inspect this archive."
            } finally {
                busy = false
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            error = null
            try {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "photo-face"
                photoReport = onPhotoImport(uri, name)
                photoReport?.let { savedPhotos = (listOf(it.savedName) + savedPhotos).distinct() }
            } catch (e: Exception) {
                error = e.message ?: "Could not import this image."
            }
        }
    }

    val background = Brush.linearGradient(
        listOf(Color(0xFF10151B), Color(0xFF283B3C), Color(0xFF6D4936), Color(0xFF17151A))
    )
    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(Modifier.fillMaxSize().background(background)) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 80.dp, end = 20.dp)
                    .size(210.dp).background(Color(0x66E59A65), RoundedCornerShape(100.dp))
                    .blur(if (mode == GlassMode.CLEAR) 35.dp else 75.dp)
            )
            Box(
                Modifier.align(Alignment.BottomStart).padding(start = 5.dp, bottom = 120.dp)
                    .size(190.dp).background(Color(0x6654A7A0), RoundedCornerShape(100.dp))
                    .blur(if (mode == GlassMode.BLUR) 90.dp else 55.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(Modifier.height(26.dp))
                    Text("AOLONGLASS", color = Color.White.copy(alpha = .7f), fontSize = 12.sp, letterSpacing = 3.sp)
                    Text("Your watch-face studio.", color = Color.White, fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold)
                    Text("Import · Preview · Organize", color = Color.White.copy(alpha = .68f), fontSize = 14.sp)
                }
                item {
                    GlassPanel(mode, Modifier.fillMaxWidth()) {
                        Text("Appearance", color = Color.White.copy(alpha = .75f), fontSize = 13.sp)
                        Text(mode.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                        Text(mode.subtitle, color = Color.White.copy(alpha = .7f), fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassMode.values().forEach { option ->
                                val selected = option == mode
                                if (selected) {
                                    Button(onClick = { mode = option }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 13.dp, vertical = 7.dp)) {
                                        Text(option.title)
                                    }
                                } else {
                                    OutlinedButton(onClick = { mode = option }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 13.dp, vertical = 7.dp)) {
                                        Text(option.title, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    GlassPanel(mode, Modifier.fillMaxWidth()) {
                        Text("Watch-face library", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        Text("Bring in a ZIP pack to inspect its files and preview artwork.", color = Color.White.copy(alpha = .72f), fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, enabled = !busy) {
                            Text(if (busy) "Inspecting…" else "Import watch-face ZIP")
                        }
                        OutlinedButton(onClick = { photoPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) }) {
                            Text("Import photo face", color = Color.White)
                        }
                        Text("ZIP inspection and photo preparation are local only · no Bluetooth transfer yet", color = Color.White.copy(alpha = .58f), fontSize = 11.sp)
                    }
                }
                error?.let { message ->
                    item {
                        GlassPanel(mode, Modifier.fillMaxWidth()) {
                            Text("Import couldn't be read", color = Color(0xFFFFB4AB), fontWeight = FontWeight.SemiBold)
                            Text(message, color = Color.White)
                        }
                    }
                }
                report?.let { pack ->
                    item {
                        GlassPanel(mode, Modifier.fillMaxWidth()) {
                            Text("Archive inspected", color = Color(0xFFB7F0CF), fontWeight = FontWeight.SemiBold)
                            Text(pack.fileName, color = Color.White, fontSize = 20.sp)
                            Text("${pack.entries.size} files · ${pack.expandedBytes / 1024} KB expanded", color = Color.White.copy(alpha = .7f))
                            val bitmap = remember(pack.previewBytes) {
                                pack.previewBytes?.let(::decodePreview)
                            }
                            if (bitmap != null) {
                                Spacer(Modifier.height(8.dp))
                                Image(bitmap, contentDescription = "First image found in the imported archive", modifier = Modifier.fillMaxWidth().height(190.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Images: ${pack.imageEntries.size} · Config files: ${pack.configEntries.size}", color = Color.White)
                            pack.savedCopyName?.let { Text("Saved in this app: $it", color = Color(0xFFB7F0CF), fontSize = 12.sp) }
                            pack.warnings.forEach { warning ->
                                Text("• $warning", color = Color(0xFFFFD9A8), fontSize = 12.sp)
                            }
                        }
                    }
                }
                photoReport?.let { photo ->
                    item {
                        GlassPanel(mode, Modifier.fillMaxWidth()) {
                            Text("Photo face prepared", color = Color(0xFFB7F0CF), fontWeight = FontWeight.SemiBold)
                            Text(photo.savedName, color = Color.White, fontSize = 18.sp)
                            val photoBitmap = remember(photo.previewBytes) { decodePreview(photo.previewBytes) }
                            if (photoBitmap != null) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        photoBitmap,
                                        contentDescription = "Square photo watch-face preview",
                                        modifier = Modifier.size(220.dp)
                                    )
                                }
                            }
                            Text(
                                "Prepared as a centered 360 × 360 JPEG and saved on this phone. Watch compatibility and transfer are not verified.",
                                color = Color.White.copy(alpha = .72f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                item {
                    GlassPanel(mode, Modifier.fillMaxWidth()) {
                        Text("Saved on this phone", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                        Text("${savedPacks.size} imported archive(s) in app-private storage", color = Color.White.copy(alpha = .68f), fontSize = 12.sp)
                        Text("Photo faces: ${savedPhotos.size}", color = Color.White.copy(alpha = .7f), fontSize = 12.sp)
                        savedPhotos.take(5).forEach { photoName -> Text("▧  $photoName", color = Color.White, fontSize = 13.sp) }
                        if (savedPacks.isEmpty()) {
                            Text("Your imported packs will appear here.", color = Color.White.copy(alpha = .7f), fontSize = 13.sp)
                        } else {
                            savedPacks.take(8).forEach { packName ->
                                Text("▱  $packName", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
                item {
                    GlassPanel(mode, Modifier.fillMaxWidth()) {
                        Text("Device compatibility", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                        Text("The Aolon GTR Ultra's exact watch-face upload format and transport still need verification. This build deliberately does not write to the watch.", color = Color.White.copy(alpha = .72f), fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun GlassPanel(mode: GlassMode, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val fill = when (mode) {
        GlassMode.FROSTED -> Color(0xA82B3033)
        GlassMode.CLEAR -> Color(0x4DFFFFFF)
        GlassMode.BLUR -> Color(0xB85B4537)
    }
    val outline = when (mode) {
        GlassMode.CLEAR -> Color.White.copy(alpha = .48f)
        else -> Color.White.copy(alpha = .20f)
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = fill),
        border = androidx.compose.foundation.BorderStroke(1.dp, outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            content = { content() }
        )
    }
}

private fun decodePreview(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}
