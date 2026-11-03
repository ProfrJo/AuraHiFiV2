package com.aurahifi.app

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aurahifi.app.data.AudioDownloader
import com.aurahifi.app.data.FavoritesStore
import com.aurahifi.app.data.LocalMusicRepository
import com.aurahifi.app.data.LyricsRepository
import com.aurahifi.app.data.OnlineSources
import com.aurahifi.app.data.YouTubeRepository
import com.aurahifi.app.model.YouTubeVideo
import com.aurahifi.app.model.LyricsResult
import com.aurahifi.app.model.MusicTrack
import com.aurahifi.app.model.SourceType
import com.aurahifi.app.model.StreamQuality
import com.aurahifi.app.playback.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuraViewModel(app: Application) : AndroidViewModel(app) {
    private val context = app.applicationContext
    private val localRepo = LocalMusicRepository(context)
    private val network = OnlineSources()
    private val youtubeRepo = YouTubeRepository()
    private val lyricsRepo = LyricsRepository()
    private val downloader = AudioDownloader(context)
    private val favoriteRepo = FavoritesStore(context)
    private val settings = context.getSharedPreferences("aura_settings", 0)

    private val _local = MutableStateFlow<List<MusicTrack>>(emptyList())
    val local = _local.asStateFlow()
    private val _results = MutableStateFlow<List<MusicTrack>>(emptyList())
    val results = _results.asStateFlow()
    private val _radios = MutableStateFlow<List<MusicTrack>>(emptyList())
    val radios = _radios.asStateFlow()
    private val _favorites = MutableStateFlow(favoriteRepo.load())
    val favorites = _favorites.asStateFlow()
    private val _now = MutableStateFlow<MusicTrack?>(null)
    val now = _now.asStateFlow()
    private val _playing = MutableStateFlow(false)
    val playing = _playing.asStateFlow()
    private val _position = MutableStateFlow(0L)
    val position = _position.asStateFlow()
    private val _duration = MutableStateFlow(0L)
    val duration = _duration.asStateFlow()
    private val _lyrics = MutableStateFlow(LyricsResult())
    val lyrics = _lyrics.asStateFlow()
    private val _loadingLyrics = MutableStateFlow(false)
    val loadingLyrics = _loadingLyrics.asStateFlow()
    private val _working = MutableStateFlow(false)
    val working = _working.asStateFlow()
    private val _downloadBusy = MutableStateFlow(false)
    val downloadBusy = _downloadBusy.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _clientId = MutableStateFlow(settings.getString("jamendo_client_id", "") ?: "")
    val clientId = _clientId.asStateFlow()
    private val _youtubeApiKey = MutableStateFlow(settings.getString("youtube_api_key", "") ?: "")
    val youtubeApiKey = _youtubeApiKey.asStateFlow()
    private val _youtubeVideos = MutableStateFlow<List<YouTubeVideo>>(emptyList())
    val youtubeVideos = _youtubeVideos.asStateFlow()
    private val _youtubeWorking = MutableStateFlow(false)
    val youtubeWorking = _youtubeWorking.asStateFlow()
    private val _youtubeError = MutableStateFlow<String?>(null)
    val youtubeError = _youtubeError.asStateFlow()
    private val _lightMode = MutableStateFlow(settings.getBoolean("light_mode", true))
    val lightMode = _lightMode.asStateFlow()
    private val _quality = MutableStateFlow(
        runCatching { StreamQuality.valueOf(settings.getString("quality", "MAXIMA") ?: "MAXIMA") }
            .getOrDefault(StreamQuality.MAXIMA)
    )
    val quality = _quality.asStateFlow()

    private var controller: MediaController? = null
    private val controllerFuture = MediaController.Builder(
        context, SessionToken(context, ComponentName(context, PlaybackService::class.java))
    ).buildAsync()
    private val queueTracks = mutableMapOf<String, MusicTrack>()
    private var lyricsJob: Job? = null
    private var pendingPlay: Pair<MusicTrack, List<MusicTrack>>? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            _playing.value = player.isPlaying
            val id = player.currentMediaItem?.mediaId
            val track = queueTracks[id]
            if (track != null && _now.value?.id != track.id) activate(track)
            updatePosition()
        }
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _message.value = "No se pudo reproducir este audio: ${error.errorCodeName}"
        }
    }

    init {
        controllerFuture.addListener({
            runCatching {
                val ready = controllerFuture.get()
                controller = ready
                ready.addListener(listener)
                updatePosition()
                pendingPlay?.let { (song, tracks) -> play(song, tracks) }
                pendingPlay = null
            }.onFailure { _message.value = "El motor de audio no se conectó: ${it.message}" }
        }, ContextCompat.getMainExecutor(context))
        viewModelScope.launch {
            while (isActive) {
                updatePosition()
                delay(550)
            }
        }
        if (localRepo.hasPermission()) refreshLocal()
        loadRecommendations()
    }

    fun hasAudioPermission() = localRepo.hasPermission()

    fun refreshLocal() {
        viewModelScope.launch {
            runCatching { localRepo.scan() }
                .onSuccess { _local.value = it }
                .onFailure { _message.value = "No se pudo leer la música local: ${it.message}" }
        }
    }

    fun updateClientId(id: String) {
        val clean = id.trim()
        _clientId.value = clean
        settings.edit().putString("jamendo_client_id", clean).apply()
        _message.value = if (clean.isBlank()) "Jamendo desactivado" else "Jamendo configurado. Busca música para probar."
    }

    fun updateYoutubeApiKey(key: String) {
        val clean = key.trim()
        _youtubeApiKey.value = clean
        settings.edit().putString("youtube_api_key", clean).apply()
        _youtubeError.value = null
        _message.value = if (clean.isBlank()) "Búsqueda interna de YouTube desactivada" else "Clave de YouTube guardada. Prueba una búsqueda."
    }

    fun updateLightMode(enabled: Boolean) {
        _lightMode.value = enabled
        settings.edit().putBoolean("light_mode", enabled).apply()
    }

    fun searchYoutube(query: String) {
        if (query.isBlank()) {
            _youtubeVideos.value = emptyList()
            _youtubeError.value = "Escribe una canción o artista"
            return
        }
        viewModelScope.launch {
            _youtubeWorking.value = true
            _youtubeError.value = null
            try {
                _youtubeVideos.value = youtubeRepo.search(query, _youtubeApiKey.value)
                if (_youtubeVideos.value.isEmpty()) _youtubeError.value = "Sin videos compatibles con el reproductor insertado"
            } catch (e: Exception) {
                _youtubeError.value = "No se pudo buscar en YouTube: ${e.message ?: "comprueba la clave y la conexión"}"
            } finally {
                _youtubeWorking.value = false
            }
        }
    }

    /** YouTube stays visible in its official player. Do not mix its audio with Media3. */
    fun pauseForYoutube() { controller?.pause() }

    fun testJamendo() {
        if (_clientId.value.isBlank()) {
            _message.value = "Introduce primero tu client_id gratuito de Jamendo"
            return
        }
        viewModelScope.launch {
            _working.value = true
            runCatching { network.jamendoSearch("rock", _clientId.value, _quality.value) }
                .onSuccess {
                    _message.value = if (it.isEmpty()) "Jamendo respondió, pero no devolvió canciones" else
                        "Jamendo conectado: ${it.size} canciones de prueba disponibles. Ve a Buscar."
                    if (it.isNotEmpty()) _results.value = it
                }.onFailure { _message.value = "Jamendo no respondió: ${it.message}" }
            _working.value = false
        }
    }

    fun updateQuality(quality: StreamQuality) {
        _quality.value = quality
        settings.edit().putString("quality", quality.name).apply()
        _message.value = "Calidad preferida: ${quality.display}"
    }

    fun search(query: String) {
        if (query.isBlank()) { _results.value = emptyList(); return }
        viewModelScope.launch {
            _working.value = true
            try {
                val a = async { runCatching { network.audiusSearch(query) } }
                val j = async {
                    if (_clientId.value.isBlank()) Result.success<List<MusicTrack>>(emptyList())
                    else runCatching { network.jamendoSearch(query, _clientId.value, _quality.value) }
                }
                val aud = a.await(); val jam = j.await()
                _results.value = aud.getOrDefault(emptyList()) + jam.getOrDefault(emptyList())
                if (aud.isFailure && jam.isFailure) _message.value = "Sin conexión a los catálogos: ${aud.exceptionOrNull()?.message}"
                else if (_results.value.isEmpty()) _message.value = "No se encontraron canciones. Prueba otra búsqueda."
                else if (jam.isFailure) _message.value = "Jamendo: ${jam.exceptionOrNull()?.message}"
            } finally { _working.value = false }
        }
    }

    fun loadRecommendations() {
        viewModelScope.launch {
            runCatching { network.audiusSearch("") }
                .onSuccess { if (_results.value.isEmpty()) _results.value = it }
        }
    }

    fun searchRadio(query: String = "") {
        viewModelScope.launch {
            _working.value = true
            runCatching { network.radioSearch(query) }
                .onSuccess { _radios.value = it }
                .onFailure { _message.value = "No se pudieron cargar las emisoras: ${it.message}" }
            _working.value = false
        }
    }

    fun isFavorite(track: MusicTrack) = _favorites.value.any { it.id == track.id }
    fun toggleFavorite(track: MusicTrack) {
        _favorites.value = if (isFavorite(track)) _favorites.value.filterNot { it.id == track.id }
                           else _favorites.value + track
        favoriteRepo.save(_favorites.value)
    }

    private fun toMediaItem(track: MusicTrack): MediaItem {
        val builder = MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
        if (track.album.isNotBlank()) builder.setAlbumTitle(track.album)
        track.artwork?.let { if (it.startsWith("https://") || it.startsWith("content://"))
            builder.setArtworkUri(android.net.Uri.parse(it)) }
        return MediaItem.Builder().setMediaId(track.id)
            .setUri(android.net.Uri.parse(track.url))
            .setMediaMetadata(builder.build()).build()
    }

    fun play(track: MusicTrack, sourceList: List<MusicTrack> = listOf(track)) {
        val player = controller
        if (player == null) { pendingPlay = track to sourceList; return }
        // Queue only playable entries and keep order. Enables skip-forward/back.
        val list = sourceList.filter { it.url.isNotBlank() }.ifEmpty { listOf(track) }
        queueTracks.clear()
        list.forEach { queueTracks[it.id] = it }
        val index = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.setMediaItems(list.map { toMediaItem(it) }, index, 0L)
        player.prepare()
        player.play()
        activate(track)
    }

    private fun activate(track: MusicTrack) {
        _now.value = track
        _lyrics.value = LyricsResult()
        lyricsJob?.cancel()
        if (track.source != SourceType.RADIO) {
            lyricsJob = viewModelScope.launch {
                _loadingLyrics.value = true
                runCatching { lyricsRepo.find(track) }
                    .onSuccess { if (_now.value?.id == track.id) _lyrics.value = it }
                _loadingLyrics.value = false
            }
        } else _loadingLyrics.value = false
    }

    fun togglePlayback() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }
    fun next() { controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() } }
    fun previous() {
        controller?.let { if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem() else it.seekTo(0) }
    }
    fun seekTo(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0)) }

    private fun updatePosition() {
        val c = controller ?: return
        _playing.value = c.isPlaying
        _position.value = c.currentPosition.coerceAtLeast(0L)
        _duration.value = c.duration.takeIf { it > 0 && it < 86_400_000L }
            ?: (_now.value?.durationMs ?: 0L)
    }

    fun download(track: MusicTrack, format: String) {
        if (!track.canDownload || track.source !in setOf(SourceType.JAMENDO, SourceType.AUDIUS)) {
            _message.value = "Esta canción no ofrece una descarga autorizada"
            return
        }
        if (_downloadBusy.value) return
        viewModelScope.launch {
            _downloadBusy.value = true
            try {
                val url = when (track.source) {
                    SourceType.JAMENDO -> network.jamendoDownloadUrl(
                        track.sourceTrackId ?: error("Falta el ID"), _clientId.value, format
                    )
                    SourceType.AUDIUS -> track.downloadUrl
                        ?: error("Audius no habilitó el archivo para descargar")
                    else -> error("Fuente no compatible")
                }
                // Audited source permission + HTTPS mandatory; no stream URL extraction.
                val ext = when (format) {
                    "mp31", "mp32" -> "mp3"
                    "original" -> "mp3"
                    else -> format
                }
                _message.value = downloader.save(track, url, ext)
                refreshLocal()
            } catch (e: Exception) {
                _message.value = "No se descargó: ${e.message}"
            } finally { _downloadBusy.value = false }
        }
    }

    fun clearMessage() { _message.value = null }

    override fun onCleared() {
        lyricsJob?.cancel()
        controller?.removeListener(listener)
        // Releases the controller whether its asynchronous connection has finished or not.
        MediaController.releaseFuture(controllerFuture)
        super.onCleared()
    }
}
