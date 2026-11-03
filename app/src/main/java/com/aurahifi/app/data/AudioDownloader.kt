package com.aurahifi.app.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.aurahifi.app.model.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

/** Only invoke for source-reported permitted download URLs, never streaming links. */
class AudioDownloader(private val context: Context) {
    suspend fun save(track: MusicTrack, permittedUrl: String, preferredFormat: String): String =
        withContext(Dispatchers.IO) {
            require(permittedUrl.startsWith("https://")) { "La descarga requiere HTTPS" }
            val connection = (URL(permittedUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000; readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AuraHiFi/0.1 (authorized file download)")
            }
            var insertedUri: android.net.Uri? = null
            try {
                if (connection.responseCode !in 200..299) error("La fuente respondió ${connection.responseCode}")
                if (connection.url.protocol != "https") error("La redirección no usa HTTPS")
                val mediaType = connection.contentType?.substringBefore(';')?.lowercase()?.trim() ?: ""
                // No JSON, HTML, or error pages masquerading as audio.
                val format = when {
                    mediaType.contains("flac") -> "flac" to "audio/flac"
                    mediaType.contains("ogg") -> "ogg" to "audio/ogg"
                    mediaType.contains("wav") || mediaType.contains("wave") -> "wav" to "audio/wav"
                    mediaType.contains("mpeg") || mediaType.contains("mp3") -> "mp3" to "audio/mpeg"
                    mediaType.contains("mp4") || mediaType.contains("aac") -> "m4a" to "audio/mp4"
                    mediaType == "application/octet-stream" || mediaType.isBlank() -> {
                        val ext = preferredFormat.takeIf { it in setOf("flac", "ogg", "mp3", "wav", "m4a") }
                            ?: error("Formato de archivo no identificable")
                        ext to when (ext) {
                            "flac" -> "audio/flac"; "ogg" -> "audio/ogg"; "wav" -> "audio/wav"
                            "m4a" -> "audio/mp4"; else -> "audio/mpeg"
                        }
                    }
                    else -> error("La fuente no entregó un archivo de audio ($mediaType)")
                }
                val name = "${track.artist} - ${track.title}"
                    .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").take(105).ifBlank { "Audio" }
                val filename = "$name.${format.first}"
                if (Build.VERSION.SDK_INT >= 29) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, format.second)
                        put(MediaStore.Audio.Media.TITLE, track.title)
                        put(MediaStore.Audio.Media.ARTIST, track.artist)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/AuraHiFi")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values
                    ) ?: error("No se pudo crear el archivo")
                    insertedUri = uri
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        connection.inputStream.use { input -> input.copyTo(out) }
                    } ?: error("No se pudo escribir en almacenamiento")
                    context.contentResolver.update(uri, ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }, null, null)
                } else {
                    // Android 8/9: app-owned storage (does not require unsafe global write permission).
                    val root = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "AuraHiFi")
                    if (!root.exists() && !root.mkdirs()) error("No se creó la carpeta")
                    val file = File(root, filename)
                    connection.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                }
                "Archivo guardado: $filename"
            } catch (e: Exception) {
                insertedUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
                throw e
            } finally { connection.disconnect() }
        }
}
