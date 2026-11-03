package com.aurahifi.app.data

import com.aurahifi.app.model.MusicTrack
import com.aurahifi.app.model.SourceType
import com.aurahifi.app.model.StreamQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

internal object WebApi {
    fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")
    fun json(url: String, userAgent: String = "AuraHiFi/0.1 (personal Android audio player)"): String {
        require(url.startsWith("https://")) { "Solo se admiten APIs HTTPS" }
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (c.responseCode !in 200..299) {
                val details = c.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(250) }.orEmpty()
                val info = runCatching { JSONObject(details).optJSONObject("error")?.optString("message") }.getOrNull()
                error("Error HTTP ${c.responseCode}${if (info.isNullOrBlank()) "" else ": $info"}")
            }
            c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { c.disconnect() }
    }
}

class OnlineSources {
    suspend fun audiusSearch(query: String): List<MusicTrack> = withContext(Dispatchers.IO) {
        val base = "https://api.audius.co/v1/tracks/"
        val url = if (query.isBlank()) "${base}trending?limit=24"
                  else "${base}search?query=${WebApi.encode(query)}&limit=24"
        val tracks = JSONObject(WebApi.json(url)).optJSONArray("data") ?: JSONArray()
        buildList {
            for (i in 0 until tracks.length()) {
                val item = tracks.optJSONObject(i) ?: continue
                val id = item.optString("id")
                if (id.isBlank() || item.optBoolean("is_streamable", true).not()) continue
                val art = item.optJSONObject("artwork")
                val user = item.optJSONObject("user")
                add(MusicTrack(
                    id = "audius:$id", sourceTrackId = id,
                    title = item.optString("title", "Sin título"),
                    artist = user?.optString("name", "Artista independiente") ?: "Artista independiente",
                    url = "https://api.audius.co/v1/tracks/$id/stream",
                    artwork = art?.optString("1000x1000")?.takeIf { it.startsWith("http") }
                        ?: art?.optString("480x480")?.takeIf { it.startsWith("http") },
                    durationMs = item.optLong("duration", 0L) * 1000L,
                    source = SourceType.AUDIUS,
                    quality = "Streaming · Audius",
                    canDownload = item.optBoolean("downloadable", false),
                    downloadUrl = if (item.optBoolean("downloadable", false))
                        "https://api.audius.co/v1/tracks/$id/download" else null
                ))
            }
        }
    }

    /** Calls the documented Jamendo API. The user must enter their own client_id in Studio. */
    suspend fun jamendoSearch(query: String, clientId: String, quality: StreamQuality): List<MusicTrack> =
        withContext(Dispatchers.IO) {
            if (clientId.isBlank()) return@withContext emptyList()
            val search = if (query.isBlank()) "&order=popularity_week" else "&search=${WebApi.encode(query)}"
            val url = "https://api.jamendo.com/v3.0/tracks/?client_id=${WebApi.encode(clientId)}" +
                "&format=json&limit=24&imagesize=600&audioformat=${quality.jamendoCode}" +
                "&type=single+albumtrack$search"
            val obj = JSONObject(WebApi.json(url))
            val header = obj.optJSONObject("headers")
            if (header?.optString("status") == "failed") error(header.optString("error_message", "Jamendo rechazó la solicitud"))
            val tracks = obj.optJSONArray("results") ?: JSONArray()
            buildList {
                for (i in 0 until tracks.length()) {
                    val item = tracks.optJSONObject(i) ?: continue
                    val trackId = item.optString("id")
                    val stream = item.optString("audio")
                    if (trackId.isBlank() || !stream.startsWith("https://")) continue
                    val permitted = item.optBoolean("audiodownload_allowed", false) &&
                        item.optString("audiodownload").startsWith("https://")
                    add(MusicTrack(
                        id = "jamendo:$trackId", sourceTrackId = trackId,
                        title = item.optString("name", "Sin título"),
                        artist = item.optString("artist_name", "Artista independiente"),
                        album = item.optString("album_name", ""),
                        url = stream,
                        artwork = item.optString("image").takeIf { it.startsWith("https://") },
                        durationMs = item.optLong("duration", 0L) * 1000L,
                        source = SourceType.JAMENDO,
                        quality = "${quality.jamendoCode.uppercase()} · Jamendo",
                        canDownload = permitted,
                        // The URL below is a candidate; revalidation happens before saving.
                        downloadUrl = if (permitted) item.optString("audiodownload") else null
                    ))
                }
            }
        }

    /** Re-check permission and retrieve the exact format URL immediately before downloading. */
    suspend fun jamendoDownloadUrl(id: String, clientId: String, format: String): String =
        withContext(Dispatchers.IO) {
            require(format in setOf("flac", "ogg", "mp32", "mp31"))
            require(clientId.isNotBlank()) { "Configura el identificador de Jamendo" }
            val url = "https://api.jamendo.com/v3.0/tracks/?client_id=${WebApi.encode(clientId)}" +
                "&format=json&id=${WebApi.encode(id)}&audiodlformat=$format&limit=1"
            val row = JSONObject(WebApi.json(url)).optJSONArray("results")?.optJSONObject(0)
                ?: error("No se encontró la canción en Jamendo")
            if (!row.optBoolean("audiodownload_allowed", false))
                error("El artista no autoriza descargar esta canción")
            row.optString("audiodownload").takeIf { it.startsWith("https://") }
                ?: error("Formato no disponible para descargar")
        }

    suspend fun radioSearch(query: String): List<MusicTrack> = withContext(Dispatchers.IO) {
        val root = "https://de1.api.radio-browser.info/json/stations/search?limit=35&hidebroken=true&order=votes&reverse=true"
        val url = if (query.isBlank()) "$root&countrycode=MX" else "$root&name=${WebApi.encode(query)}"
        val array = JSONArray(WebApi.json(url))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val stream = item.optString("url_resolved").ifBlank { item.optString("url") }
                if (!stream.startsWith("http://") && !stream.startsWith("https://")) continue
                val id = item.optString("stationuuid").ifBlank { "$i" }
                add(MusicTrack(
                    id = "radio:$id", title = item.optString("name", "Radio"),
                    artist = listOf(item.optString("country"), item.optString("tags").substringBefore(','))
                        .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Radio en vivo" },
                    url = stream,
                    artwork = item.optString("favicon").takeIf { it.startsWith("https://") },
                    source = SourceType.RADIO,
                    quality = "${item.optString("codec")} · ${item.optInt("bitrate")} kbps"
                ))
            }
        }
    }
}
