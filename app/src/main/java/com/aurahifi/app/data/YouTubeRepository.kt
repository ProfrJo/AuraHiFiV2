package com.aurahifi.app.data

import android.text.Html
import com.aurahifi.app.model.YouTubeVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Uses the official YouTube Data API. No extraction, caching or downloading of audiovisual content. */
class YouTubeRepository {
    suspend fun search(query: String, apiKey: String): List<YouTubeVideo> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Introduce un artista o canción" }
        require(apiKey.isNotBlank()) { "Configura tu clave de YouTube Data API en Ajustes" }
        val url = "https://www.googleapis.com/youtube/v3/search" +
            "?part=snippet&type=video&videoEmbeddable=true&maxResults=25" +
            "&q=${WebApi.encode(query.trim())}&key=${WebApi.encode(apiKey.trim())}"
        val obj = JSONObject(WebApi.json(url))
        val rows = obj.optJSONArray("items") ?: JSONArray()
        buildList {
            for (i in 0 until rows.length()) {
                val item = rows.optJSONObject(i) ?: continue
                val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
                if (!id.matches(Regex("[a-zA-Z0-9_-]{11}"))) continue
                val snippet = item.optJSONObject("snippet") ?: continue
                val thumbnails = snippet.optJSONObject("thumbnails")
                val thumb = listOf("high", "medium", "default")
                    .firstNotNullOfOrNull { thumbnails?.optJSONObject(it)?.optString("url")?.takeIf(String::isNotBlank) }
                    .orEmpty()
                add(YouTubeVideo(
                    id = id,
                    title = unescape(snippet.optString("title")),
                    channel = unescape(snippet.optString("channelTitle")),
                    thumbnail = thumb,
                ))
            }
        }
    }

    private fun unescape(source: String): String =
        Html.fromHtml(source, Html.FROM_HTML_MODE_LEGACY).toString()
}
