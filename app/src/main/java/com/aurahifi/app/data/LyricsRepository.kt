package com.aurahifi.app.data

import com.aurahifi.app.model.LyricLine
import com.aurahifi.app.model.LyricsResult
import com.aurahifi.app.model.MusicTrack
import com.aurahifi.app.model.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** Minimal LRC parser; no copyright-protected lyrics are bundled in the app. */
object LrcParser {
    private val stamps = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    fun parse(lrc: String): List<LyricLine> = buildList {
        lrc.lineSequence().forEach { raw ->
            val matches = stamps.findAll(raw).toList()
            val words = raw.replace(stamps, "").trim()
            if (words.isBlank()) return@forEach
            matches.forEach { m ->
                val ms = m.groupValues[3].let { fract ->
                    when (fract.length) {
                        1 -> fract.toLong() * 100L
                        2 -> fract.toLong() * 10L
                        3 -> fract.toLong()
                        else -> 0L
                    }
                }
                val time = m.groupValues[1].toLong() * 60_000L +
                    m.groupValues[2].toLong() * 1000L + ms
                add(LyricLine(time, words))
            }
        }
    }.sortedBy { it.timeMs }
}

class LyricsRepository {
    private val cache = mutableMapOf<String, LyricsResult>()
    suspend fun find(track: MusicTrack): LyricsResult = withContext(Dispatchers.IO) {
        if (track.source == SourceType.RADIO || track.artist.isBlank() || track.artist == "Artista desconocido")
            return@withContext LyricsResult()
        val key = "${track.artist.lowercase()}/${track.title.lowercase()}"
        synchronized(cache) { cache[key] }?.let { return@withContext it }
        val url = "https://lrclib.net/api/search?track_name=${WebApi.encode(track.title)}" +
            "&artist_name=${WebApi.encode(track.artist)}"
        val results = JSONArray(WebApi.json(url))
        val candidates = (0 until results.length()).mapNotNull { results.optJSONObject(it) }
        val best = candidates
            .filter { it.optString("artistName").contains(track.artist, ignoreCase = true) }
            .minByOrNull { item ->
                if (track.durationMs > 0 && item.optLong("duration") > 0)
                    kotlin.math.abs(track.durationMs / 1000L - item.optLong("duration"))
                else 0L
            }
        val lyric = if (best == null) LyricsResult() else LyricsResult(
            lines = LrcParser.parse(best.optString("syncedLyrics", "")),
            plain = best.optString("plainLyrics", "").ifBlank { null }
        )
        synchronized(cache) { cache[key] = lyric }
        lyric
    }
}
