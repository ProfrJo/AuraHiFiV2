package com.aurahifi.app

import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aurahifi.app.model.YouTubeVideo

private val YoutubeRed = Color(0xFFEF3340)

@Composable
fun YouTubeScreen(vm: AuraViewModel, onSettings: () -> Unit) {
    val context = LocalContext.current
    val videos by vm.youtubeVideos.collectAsStateWithLifecycle()
    val working by vm.youtubeWorking.collectAsStateWithLifecycle()
    val error by vm.youtubeError.collectAsStateWithLifecycle()
    val key by vm.youtubeApiKey.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var link by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<YouTubeVideo?>(null) }
    var invalidLink by remember { mutableStateOf(false) }

    fun openExternalSearch() {
        if (query.isNotBlank()) {
            val url = "https://www.youtube.com/results?search_query=" + Uri.encode(query.trim())
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
    fun openLink() {
        val id = extractVideoId(link)
        invalidLink = id == null
        if (id != null) {
            vm.pauseForYoutube()
            selected = YouTubeVideo(id, "Video de YouTube", "YouTube", "")
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.SmartDisplay, "YouTube", tint = YoutubeRed, modifier = Modifier.size(33.dp))
            Column {
                Text("YouTube", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Artistas y canciones que ya conoces", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Buscar música conocida", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                    placeholder = { Text("Artista, canción, álbum…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (key.isNotBlank()) vm.searchYoutube(query) else openExternalSearch()
                    })
                )
                Button(
                    enabled = query.isNotBlank() && !working,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { if (key.isNotBlank()) vm.searchYoutube(query) else openExternalSearch() },
                    colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White)
                ) {
                    Icon(if (key.isBlank()) Icons.Rounded.OpenInNew else Icons.Rounded.Search, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (key.isBlank()) "Buscar en YouTube" else "Buscar dentro de AURA")
                }
                if (key.isBlank()) {
                    Text(
                        "La búsqueda interna requiere una clave gratuita de YouTube Data API. Sin ella, abrimos los resultados en YouTube; puedes pegar aquí el enlace para verlo en AURA.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Settings, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Configurar búsqueda interna")
                    }
                }
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reproducir un enlace", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = link, onValueChange = { link = it; invalidLink = false },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Link, null) },
                    placeholder = { Text("Pega un enlace de YouTube") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { openLink() }),
                    isError = invalidLink
                )
                if (invalidLink) Text("Necesitamos un enlace válido a un video de YouTube.", color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = { openLink() }, enabled = link.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(8.dp)); Text("Abrir reproductor")
                }
            }
        }
        if (working) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        if (videos.isNotEmpty()) {
            Text("Resultados de YouTube", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(bottom = 20.dp)) {
                videos.forEach { video ->
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                            .clickable { vm.pauseForYoutube(); selected = video }.padding(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(model = video.thumbnail, contentDescription = "Portada de ${video.title}",
                            modifier = Modifier.size(width = 112.dp, height = 70.dp), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(video.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text(video.channel, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, style = MaterialTheme.typography.bodySmall)
                            Text("Ver en YouTube", color = YoutubeRed, style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Rounded.PlayCircle, "Ver", tint = YoutubeRed)
                    }
                }
            }
        } else if (!working) {
            Text("YouTube utiliza su reproductor oficial: los videos deben permanecer visibles y no admiten descarga ni audio aislado desde AURA.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    selected?.let { video ->
        YoutubePlayerDialog(video, onDismiss = { selected = null })
    }
}

/** Supported canonical links: youtube.com/watch, /shorts/, /embed/, /live/, youtu.be and 11-character IDs. */
internal fun extractVideoId(raw: String): String? {
    val input = raw.trim()
    if (input.matches(Regex("[a-zA-Z0-9_-]{11}"))) return input
    return runCatching {
        val uri = Uri.parse(input)
        val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.")
        val id = when (host) {
            "youtu.be" -> uri.pathSegments.firstOrNull()
            "youtube.com", "music.youtube.com", "youtube-nocookie.com" -> when {
                uri.path == "/watch" -> uri.getQueryParameter("v")
                uri.pathSegments.firstOrNull() in setOf("shorts", "embed", "live") -> uri.pathSegments.getOrNull(1)
                else -> null
            }
            else -> null
        }
        id?.takeIf { it.matches(Regex("[a-zA-Z0-9_-]{11}")) }
    }.getOrNull()
}

@Composable
private fun YoutubePlayerDialog(video: YouTubeVideo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background, RoundedCornerShape(22.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SmartDisplay, "YouTube", tint = YoutubeRed)
                Spacer(Modifier.width(8.dp))
                Text("YouTube · reproductor oficial", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Cerrar") }
            }
            // The official iframe remains fully visible; no audio-only extraction or hidden playback.
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(230.dp),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        setBackgroundColor(android.graphics.Color.BLACK)
                        val html = """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1" />
                            <style>html,body{margin:0;padding:0;background:#000;width:100%;height:100%;overflow:hidden}
                            iframe{border:0;width:100%;height:100%}</style></head><body>
                            <iframe src="https://www.youtube.com/embed/${video.id}?playsinline=1" 
                              referrerpolicy="strict-origin-when-cross-origin"
                              allow="encrypted-media; accelerometer; gyroscope" allowfullscreen></iframe>
                            </body></html>""".trimIndent()
                        // App-owned HTTPS origin supplies Referer for YouTube's embedded player requirements.
                        loadDataWithBaseURL("https://appassets.androidplatform.net/", html, "text/html", "UTF-8", null)
                    }
                },
                onRelease = { web ->
                    web.stopLoading()
                    web.loadUrl("about:blank")
                    web.destroy()
                }
            )
            Text(video.title, maxLines = 2, fontWeight = FontWeight.SemiBold)
            Text("El control de calidad y la reproducción pertenecen a YouTube. Si el video no admite inserción, ábrelo en YouTube.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.watchUrl))) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White)
            ) {
                Icon(Icons.Rounded.OpenInNew, null)
                Spacer(Modifier.width(8.dp)); Text("Abrir en YouTube")
            }
        }
    }
}
