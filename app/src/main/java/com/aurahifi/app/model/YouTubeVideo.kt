package com.aurahifi.app.model

/** Search metadata from the official YouTube Data API. Not a downloadable audio track. */
data class YouTubeVideo(
    val id: String,
    val title: String,
    val channel: String,
    val thumbnail: String,
) {
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$id"
}
