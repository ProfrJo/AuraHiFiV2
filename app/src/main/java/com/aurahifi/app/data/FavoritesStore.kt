package com.aurahifi.app.data

import android.content.Context
import com.aurahifi.app.model.MusicTrack
import com.aurahifi.app.model.SourceType
import org.json.JSONArray
import org.json.JSONObject

class FavoritesStore(context: Context) {
    private val prefs = context.getSharedPreferences("aura_favorites", Context.MODE_PRIVATE)
    fun load(): List<MusicTrack> = runCatching {
        val raw = JSONArray(prefs.getString("songs", "[]") ?: "[]")
        (0 until raw.length()).mapNotNull { i ->
            val obj = raw.optJSONObject(i) ?: return@mapNotNull null
            val source = runCatching { SourceType.valueOf(obj.getString("source")) }.getOrNull()
                ?: return@mapNotNull null
            MusicTrack(
                id = obj.getString("id"), title = obj.getString("title"),
                artist = obj.getString("artist"), album = obj.optString("album"),
                url = obj.getString("url"), artwork = obj.optString("artwork").ifBlank { null },
                durationMs = obj.optLong("durationMs"), source = source,
                quality = obj.optString("quality"), canDownload = obj.optBoolean("canDownload"),
                downloadUrl = obj.optString("downloadUrl").ifBlank { null },
                sourceTrackId = obj.optString("sourceTrackId").ifBlank { null },
                isDownloaded = obj.optBoolean("isDownloaded")
            )
        }
    }.getOrElse { emptyList() }
    fun save(tracks: List<MusicTrack>) {
        val json = JSONArray()
        tracks.forEach { t ->
            json.put(JSONObject().apply {
                put("id", t.id); put("title", t.title); put("artist", t.artist)
                put("album", t.album); put("url", t.url); put("artwork", t.artwork ?: "")
                put("durationMs", t.durationMs); put("source", t.source.name)
                put("quality", t.quality); put("canDownload", t.canDownload)
                put("downloadUrl", t.downloadUrl ?: ""); put("sourceTrackId", t.sourceTrackId ?: "")
                put("isDownloaded", t.isDownloaded)
            })
        }
        prefs.edit().putString("songs", json.toString()).apply()
    }
}
