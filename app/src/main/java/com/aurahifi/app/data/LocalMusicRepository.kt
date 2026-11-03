package com.aurahifi.app.data

import android.content.ContentUris
import android.os.Environment
import android.net.Uri
import java.io.File
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import android.Manifest
import com.aurahifi.app.model.MusicTrack
import com.aurahifi.app.model.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMusicRepository(private val context: Context) {
    fun hasPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                   else Manifest.permission.READ_EXTERNAL_STORAGE
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
    suspend fun scan(): List<MusicTrack> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val cols = mutableListOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.MIME_TYPE
        )
        if (Build.VERSION.SDK_INT >= 29) cols.add(MediaStore.Audio.Media.RELATIVE_PATH)
        val output = mutableListOf<MusicTrack>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols.toTypedArray(),
            "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
            "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val idxTitle = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val idxArtist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val idxAlbum = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val idxDuration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val idxAlbumId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val idxMime = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val idxPath = if (Build.VERSION.SDK_INT >= 29) cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idxId)
                val albumId = cursor.getLong(idxAlbumId)
                val path = if (idxPath >= 0) (cursor.getString(idxPath) ?: "") else ""
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                output += MusicTrack(
                    id = "local:$id", title = cursor.getString(idxTitle) ?: "Sin título",
                    artist = cursor.getString(idxArtist)?.takeIf { it != "<unknown>" } ?: "Artista desconocido",
                    album = cursor.getString(idxAlbum) ?: "",
                    url = uri.toString(),
                    artwork = if (albumId > 0) "content://media/external/audio/albumart/$albumId" else null,
                    durationMs = cursor.getLong(idxDuration), source = SourceType.LOCAL,
                    quality = cursor.getString(idxMime) ?: "Archivo local",
                    isDownloaded = path.contains("AuraHiFi", ignoreCase = true)
                )
            }
        }
        // Android 8/9: include files saved into this app's own external music directory.
        if (Build.VERSION.SDK_INT < 29) {
            val folder = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "AuraHiFi")
            folder.listFiles()?.filter { it.isFile }?.forEach { file ->
                val ext = file.extension.lowercase()
                if (ext in listOf("mp3", "flac", "ogg", "wav", "m4a")) {
                    output += MusicTrack(
                        id = "download:${file.absolutePath.hashCode()}",
                        title = file.nameWithoutExtension.substringAfter(" - ", file.nameWithoutExtension),
                        artist = file.nameWithoutExtension.substringBefore(" - ", "Artista desconocido"),
                        url = Uri.fromFile(file).toString(), source = SourceType.LOCAL,
                        quality = ext.uppercase(), isDownloaded = true
                    )
                }
            }
        }
        output
    }
}
