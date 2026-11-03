package com.aurahifi.app.model

enum class SourceType { LOCAL, AUDIUS, JAMENDO, RADIO }

enum class StreamQuality(val display: String, val jamendoCode: String) {
    MAXIMA("Máxima disponible", "flac"),
    EQUILIBRADA("Equilibrada · VBR", "mp32"),
    AHORRO("Ahorro de datos · 96 kbps", "mp31")
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val url: String,
    val artwork: String? = null,
    val durationMs: Long = 0L,
    val source: SourceType,
    val quality: String = "Calidad de la fuente",
    val canDownload: Boolean = false,
    val downloadUrl: String? = null,
    val sourceTrackId: String? = null,
    val isDownloaded: Boolean = false
)

data class LyricLine(val timeMs: Long, val text: String)

data class LyricsResult(val lines: List<LyricLine> = emptyList(), val plain: String? = null) {
    val hasContent get() = lines.isNotEmpty() || !plain.isNullOrBlank()
}
