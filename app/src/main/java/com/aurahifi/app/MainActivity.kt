package com.aurahifi.app

import android.Manifest
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aurahifi.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

// Palette follows the selected light/dark mode; all important controls use high contrast.
private val Night: Color
    @Composable get() = MaterialTheme.colorScheme.background
private val CardBg: Color
    @Composable get() = MaterialTheme.colorScheme.surface
private val Lilac: Color
    @Composable get() = MaterialTheme.colorScheme.primary
private val Muted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

private val auraDarkColors = darkColorScheme(
    primary = Color(0xFFD7BBFF), onPrimary = Color(0xFF221637),
    background = Color(0xFF121A30), onBackground = Color(0xFFF8FAFF),
    surface = Color(0xFF252E49), onSurface = Color(0xFFF8FAFF),
    surfaceVariant = Color(0xFF303B59), onSurfaceVariant = Color(0xFFD2DDF4),
    secondary = Color(0xFF83E1F2), outline = Color(0xFFABB7D6),
    outlineVariant = Color(0xFF4C587A),
    secondaryContainer = Color(0xFF393451), onSecondaryContainer = Color.White
)
private val auraLightColors = lightColorScheme(
    primary = Color(0xFF6542C2), onPrimary = Color.White,
    background = Color(0xFFF6F7FF), onBackground = Color(0xFF1A2138),
    surface = Color.White, onSurface = Color(0xFF1A2138),
    surfaceVariant = Color(0xFFEDEBFF), onSurfaceVariant = Color(0xFF495674),
    secondary = Color(0xFF117A99), outline = Color(0xFF646B89),
    outlineVariant = Color(0xFFD5D9EA),
    secondaryContainer = Color(0xFFE9E4FF), onSecondaryContainer = Color(0xFF352262)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AuraViewModel = viewModel()
            val lightMode by vm.lightMode.collectAsStateWithLifecycle()
            MaterialTheme(colorScheme = if (lightMode) auraLightColors else auraDarkColors) {
                AuraApp(vm)
            }
        }
    }
}

private enum class Screen(val label: String) { HOME("Inicio"), YOUTUBE("YouTube"), SEARCH("Explorar"), LIBRARY("Música"), STUDIO("Ajustes") }

@Composable
private fun AuraApp(vm: AuraViewModel = viewModel()) {
    val locals by vm.local.collectAsStateWithLifecycle()
    val found by vm.results.collectAsStateWithLifecycle()
    val radios by vm.radios.collectAsStateWithLifecycle()
    val fav by vm.favorites.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val isWorking by vm.working.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val clientId by vm.clientId.collectAsStateWithLifecycle()
    val quality by vm.quality.collectAsStateWithLifecycle()
    val youtubeApiKey by vm.youtubeApiKey.collectAsStateWithLifecycle()
    val lightMode by vm.lightMode.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Screen.HOME) }
    var radioMode by rememberSaveable { mutableStateOf(false) }
    var fullPlayer by remember { mutableStateOf(false) }
    var downloadTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var permitted by remember { mutableStateOf(vm.hasAudioPermission()) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted
        if (granted) vm.refreshLocal()
    }
    val askPermission = {
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE
        permissions.launch(p)
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            snackbar.showSnackbar(message!!)
            vm.clearMessage()
        }
    }
    LaunchedEffect(tab) {
        if (tab == Screen.LIBRARY && permitted) vm.refreshLocal()
    }

    Scaffold(
        containerColor = Night,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(Night).statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(Lilac, Color(0xFF697AEF)))), Alignment.Center) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("AURA", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge, letterSpacing = 2.sp)
                    Text("Tu música. Tu sonido.", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { tab = Screen.STUDIO }) {
                    Icon(Icons.Rounded.Tune, "Ajustes", tint = Lilac)
                }
            }
        },
        bottomBar = {
            Column(Modifier.background(Night)) {
                if (now != null) {
                    MiniPlayer(now!!, playing,
                        open = { fullPlayer = true }, toggle = { vm.togglePlayback() },
                        next = { vm.next() })
                }
                NavigationBar(containerColor = CardBg, tonalElevation = 5.dp) {
                    Screen.entries.forEach { page ->
                        val icon = when(page) {
                            Screen.HOME -> Icons.Rounded.Home
                            Screen.YOUTUBE -> Icons.Rounded.SmartDisplay
                            Screen.SEARCH -> Icons.Rounded.Search
                            Screen.LIBRARY -> Icons.Rounded.LibraryMusic
                            Screen.STUDIO -> Icons.Rounded.Equalizer
                        }
                        NavigationBarItem(
                            selected = tab == page, onClick = { tab = page },
                            icon = { Icon(icon, page.label) }, label = { Text(page.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary, indicatorColor = Lilac,
                                unselectedIconColor = Muted, unselectedTextColor = Muted,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
            when(tab) {
                Screen.YOUTUBE -> YouTubeScreen(vm, onSettings = { tab = Screen.STUDIO })
                Screen.HOME -> HomeScreen(locals, found, fav, permitted, askPermission,
                    play = { song, songs -> vm.play(song, songs) },
                    onSearch = { tab = Screen.YOUTUBE },
                    onFavorite = { vm.toggleFavorite(it) },
                    isFavorite = { vm.isFavorite(it) }, download = { downloadTrack = it })
                Screen.SEARCH -> Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !radioMode, onClick = { radioMode = false },
                            label = { Text("Canciones") },
                            leadingIcon = { Icon(Icons.Rounded.MusicNote, null, Modifier.size(16.dp)) })
                        FilterChip(selected = radioMode, onClick = {
                            radioMode = true
                            if (radios.isEmpty()) vm.searchRadio()
                        }, label = { Text("Radio") },
                            leadingIcon = { Icon(Icons.Rounded.Radio, null, Modifier.size(16.dp)) })
                    }
                    if (radioMode) {
                        RadioScreen(radios, isWorking, vm::searchRadio, vm::play)
                    } else {
                        SearchScreen(locals, found, isWorking,
                            search = vm::search, play = vm::play,
                            onFavorite = vm::toggleFavorite, isFavorite = vm::isFavorite,
                            download = { downloadTrack = it }, clientId = clientId,
                            onJamendoSettings = { tab = Screen.STUDIO })
                    }
                }
                Screen.LIBRARY -> LibraryScreen(locals, fav, permitted, askPermission,
                    refresh = vm::refreshLocal, play = vm::play,
                    onFavorite = vm::toggleFavorite, isFavorite = vm::isFavorite)
                Screen.STUDIO -> StudioScreen(quality, vm::updateQuality, clientId, vm::updateClientId,
                    youtubeApiKey, vm::updateYoutubeApiKey, lightMode, vm::updateLightMode, vm::testJamendo,
                    songCount = locals.size, favoriteCount = fav.size)
            }
        }
    }
    if (fullPlayer && now != null) {
        NowPlayingDialog(vm, onClose = { fullPlayer = false },
            onDownload = { downloadTrack = it }, onFavorite = vm::toggleFavorite,
            isFavorite = vm::isFavorite)
    }
    downloadTrack?.let { track ->
        DownloadDialog(track = track, close = { downloadTrack = null },
            confirm = { format -> vm.download(track, format); downloadTrack = null })
    }
}

@Composable
private fun HomeScreen(
    local: List<MusicTrack>, results: List<MusicTrack>, favorites: List<MusicTrack>,
    granted: Boolean, request: () -> Unit, play: (MusicTrack, List<MusicTrack>) -> Unit,
    onSearch: () -> Unit, onFavorite: (MusicTrack) -> Unit,
    isFavorite: (MusicTrack) -> Boolean, download: (MusicTrack) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Tu universo musical", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Una biblioteca. Todas tus fuentes.", color = Muted)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(24.dp)) {
                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF483575), Color(0xFF192641), Color(0xFF172A33)))).padding(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Icon(Icons.Rounded.Headphones, null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Text("Tus canciones favoritas en un solo lugar", color = Color.White,
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("YouTube, música local, Jamendo, radio y letras sincronizadas.", color = Color(0xFFEAE3FF))
                        Button(onClick = onSearch, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF291748))) {
                            Text("Explorar YouTube"); Spacer(Modifier.width(5.dp)); Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        if (!granted) item { AccessCard(request) }
        if (favorites.isNotEmpty()) {
            item { HeaderText("Tus favoritos", "Canciones que elegiste") }
            items(favorites.take(5), key = { "fav:${it.id}" }) { song ->
                TrackRow(song, isFavorite(song),
                    play = { play(song, favorites) }, favorite = { onFavorite(song) },
                    download = if (song.canDownload) ({ download(song) }) else null)
            }
        }
        if (local.isNotEmpty()) {
            item { HeaderText("En tu dispositivo", "Tus archivos, sin conexión") }
            items(local.take(6), key = { "local:${it.id}" }) { song ->
                TrackRow(song, isFavorite(song), { play(song, local) }, { onFavorite(song) })
            }
        }
        if (results.isNotEmpty()) {
            item { HeaderText("Explora música gratuita", "Audius y Jamendo cuando esté conectado") }
            items(results.take(8), key = { "online:${it.id}" }) { song ->
                TrackRow(song, isFavorite(song), { play(song, results) }, { onFavorite(song) },
                    download = if (song.canDownload) ({ download(song) }) else null)
            }
        }
        item { Text("Contenido en línea sujeto a la disponibilidad y permisos de cada fuente.", style = MaterialTheme.typography.bodySmall, color = Muted) }
    }
}

@Composable
private fun SearchScreen(
    local: List<MusicTrack>, results: List<MusicTrack>, loading: Boolean,
    search: (String) -> Unit, play: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit, isFavorite: (MusicTrack) -> Boolean,
    download: (MusicTrack) -> Unit, clientId: String, onJamendoSettings: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf("") }
    val localMatches = remember(text, local) { if (text.isBlank()) emptyList() else local.filter {
        it.title.contains(text, true) || it.artist.contains(text, true) }.take(35) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Explorar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(if (clientId.isNotBlank()) "Audius + Jamendo + biblioteca local"
             else "Audius + música local · Jamendo requiere una conexión", color = Muted,
             style = MaterialTheme.typography.bodySmall)
        if (clientId.isBlank()) {
            OutlinedButton(onClick = onJamendoSettings, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AddLink, null); Spacer(Modifier.width(8.dp))
                Text("Conectar Jamendo gratis")
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = text, onValueChange = { text = it }, singleLine = true,
            placeholder = { Text("Artista, canción o álbum") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = { IconButton(onClick = { search(text) }) { Icon(Icons.Rounded.ArrowForward, "Buscar") } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search(text) }),
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
        )
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 5.dp))
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            if (localMatches.isNotEmpty()) {
                item { HeaderText("En tu biblioteca") }
                items(localMatches, key = { "lib:${it.id}" }) { song ->
                    TrackRow(song, isFavorite(song), { play(song, localMatches) }, { onFavorite(song) })
                }
            }
            if (results.isNotEmpty()) {
                item { HeaderText(if (text.isBlank()) "Tendencias en Internet" else "Resultados en Internet") }
                items(results, key = { "web:${it.id}" }) { song ->
                    TrackRow(song, isFavorite(song), { play(song, results) }, { onFavorite(song) },
                        download = if (song.canDownload) ({ download(song) }) else null)
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    local: List<MusicTrack>, favorites: List<MusicTrack>, granted: Boolean,
    request: () -> Unit, refresh: () -> Unit,
    play: (MusicTrack, List<MusicTrack>) -> Unit, onFavorite: (MusicTrack) -> Unit,
    isFavorite: (MusicTrack) -> Boolean
) {
    var mode by rememberSaveable { mutableStateOf(0) }
    val list = when(mode) { 1 -> local.filter { it.isDownloaded }; 2 -> favorites; else -> local }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mi biblioteca", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = refresh) { Icon(Icons.Rounded.Refresh, "Actualizar") }
        }
        Text("${local.size} canciones locales · ${favorites.size} favoritas", color = Muted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todas", "Descargas", "Favoritos").forEachIndexed { index, title ->
                FilterChip(selected = mode == index, onClick = { mode = index }, label = { Text(title) })
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!granted) AccessCard(request)
        else if (list.isEmpty()) {
            EmptyState(if (mode == 1) "Aún no hay descargas" else if (mode == 2) "Aún no hay favoritos" else "No encontramos canciones locales")
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(list, key = { it.id }) { song ->
                TrackRow(song, isFavorite(song), { play(song, list) }, { onFavorite(song) })
            }
        }
    }
}

@Composable
private fun RadioScreen(
    radios: List<MusicTrack>, loading: Boolean, search: (String) -> Unit,
    play: (MusicTrack, List<MusicTrack>) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Radio en vivo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Emisoras de todo el mundo", color = Muted)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Buscar emisora") }, leadingIcon = { Icon(Icons.Rounded.Radio, null) },
            trailingIcon = { IconButton(onClick = { search(query) }) { Icon(Icons.Rounded.Search, "Buscar radio") } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search(query) }), shape = RoundedCornerShape(16.dp))
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(radios, key = { it.id }) { song ->
                TrackRow(song, false, { play(song, radios) }, favorite = null)
            }
        }
    }
}

@Composable
private fun StudioScreen(
    quality: StreamQuality, changeQuality: (StreamQuality) -> Unit,
    clientId: String, saveClient: (String) -> Unit,
    youtubeKey: String, saveYoutubeKey: (String) -> Unit,
    lightMode: Boolean, setLightMode: (Boolean) -> Unit, testJamendo: () -> Unit,
    songCount: Int, favoriteCount: Int
) {
    var newId by rememberSaveable(clientId) { mutableStateOf(clientId) }
    var newYoutubeKey by rememberSaveable(youtubeKey) { mutableStateOf(youtubeKey) }
    var showYoutubeKey by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Ajustes de AURA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, null, tint = Lilac)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tema claro y colorido", fontWeight = FontWeight.Bold)
                    Text("Activa un diseño más luminoso y con controles visibles.",
                         color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = lightMode, onCheckedChange = setLightMode)
            }
        }
        Text("Tu música, bajo tus reglas.", color = Muted)
        SectionCard {
            Text("Calidad de streaming", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("La fuente debe ofrecer el formato solicitado. Audius y las radios administran sus calidades de forma independiente.", color = Muted, style = MaterialTheme.typography.bodySmall)
            StreamQuality.entries.forEach { q ->
                Row(Modifier.fillMaxWidth().clickable { changeQuality(q) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = q == quality, onClick = { changeQuality(q) })
                    Text(q.display)
                }
            }
        }
        SectionCard {
            Text("Conectar Jamendo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("El catálogo de Jamendo está desactivado hasta que introduzcas tu client_id gratuito. Solo toma un momento crear uno.",
                 color = Muted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://devportal.jamendo.com/")))
            }) { Text("Obtener clave gratuita de Jamendo"); Spacer(Modifier.width(6.dp)); Icon(Icons.Rounded.OpenInNew, null) }
            OutlinedTextField(value = newId, onValueChange = { newId = it },
                placeholder = { Text("Tu client_id") }, label = { Text("Identificador de Jamendo") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { saveClient(newId) }) { Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text("Guardar configuración") }
            OutlinedButton(onClick = testJamendo, enabled = clientId.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.WifiFind, null); Spacer(Modifier.width(8.dp)); Text("Probar conexión con Jamendo")
            }
        }
        SectionCard {
            Text("YouTube · búsqueda interna", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Con una clave de YouTube Data API podrás buscar artistas y abrir videos desde AURA. Sin clave puedes buscar en YouTube y pegar enlaces aquí. El reproductor oficial no permite descarga ni audio aislado.",
                color = Muted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.cloud.google.com/apis/library/youtube.googleapis.com")))
            }) { Text("Configurar YouTube Data API"); Spacer(Modifier.width(5.dp)); Icon(Icons.Rounded.OpenInNew, null) }
            OutlinedTextField(
                value = newYoutubeKey, onValueChange = { newYoutubeKey = it },
                label = { Text("Clave de YouTube Data API") },
                visualTransformation = if (showYoutubeKey) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showYoutubeKey = !showYoutubeKey }) {
                        Icon(if (showYoutubeKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            "Mostrar u ocultar clave")
                    }
                },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { saveYoutubeKey(newYoutubeKey) }) {
                Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text("Guardar clave de YouTube")
            }
            Text("Clave almacenada en este dispositivo. No publiques tus claves en GitHub ni en versiones compartidas.",
                color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        SectionCard {
            Text("Biblioteca personal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("$songCount pistas locales  ·  $favoriteCount favoritos", color = Muted)
            Text("Carátulas embebidas, letras de LRCLIB y reproducción Media3.", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        SectionCard {
            Text("Próximamente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Ecualizador paramétrico, análisis de salida USB Hi-Res, ReplayGain, playlists y descargas con múltiples tareas.", color = Muted, style = MaterialTheme.typography.bodySmall)
            Text("Esta versión no promete salida bit-perfect ni mejora artificial de calidad.", color = Lilac, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MiniPlayer(track: MusicTrack, playing: Boolean, open: () -> Unit, toggle: () -> Unit, next: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
        .clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.secondaryContainer).clickable { open() }.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Artwork(track, Modifier.size(46.dp), 9.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = toggle) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir / pausar") }
        IconButton(onClick = next) { Icon(Icons.Rounded.SkipNext, "Siguiente") }
    }
}

@Composable
private fun TrackRow(
    track: MusicTrack, favored: Boolean, play: () -> Unit, favorite: (() -> Unit)?, download: (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable { play() }.padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(track, Modifier.size(58.dp), 11.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.source.name.lowercase().replaceFirstChar { it.uppercase() }} · ${track.quality}", color = Lilac, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        if (download != null) IconButton(onClick = download, modifier = Modifier.size(35.dp)) {
            Icon(Icons.Rounded.Download, "Descargar", tint = Muted, modifier = Modifier.size(19.dp))
        }
        if (favorite != null) IconButton(onClick = favorite, modifier = Modifier.size(37.dp)) {
            Icon(if (favored) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (favored) "Quitar favorito" else "Guardar favorito", tint = if (favored) Lilac else Muted,
                modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun NowPlayingDialog(
    vm: AuraViewModel, onClose: () -> Unit,
    onDownload: (MusicTrack) -> Unit, onFavorite: (MusicTrack) -> Unit,
    isFavorite: (MusicTrack) -> Boolean
) {
    val track by vm.now.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val position by vm.position.collectAsStateWithLifecycle()
    val duration by vm.duration.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val loading by vm.loadingLyrics.collectAsStateWithLifecycle()
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var seeking by remember { mutableStateOf<Float?>(null) }
    val song = track ?: return
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, Night, Night)))
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Cerrar") }
                Text("REPRODUCIENDO AHORA", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f),
                    color = Muted, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onFavorite(song) }) {
                    Icon(if (isFavorite(song)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorito", tint = Lilac)
                }
            }
            Artwork(song, Modifier.fillMaxWidth().weight(if (showLyrics) .32f else .55f), 22.dp)
            Spacer(Modifier.height(17.dp))
            Text(song.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(song.artist, color = Lilac, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text("${song.source.name} · ${song.quality}", color = Muted, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(10.dp))
            if (duration > 0) {
                Slider(value = seeking ?: (position.toFloat() / duration.coerceAtLeast(1L)).coerceIn(0f, 1f),
                    onValueChange = { seeking = it },
                    onValueChangeFinished = { seeking?.let { vm.seekTo((it * duration).toLong()) }; seeking = null },
                    colors = SliderDefaults.colors(thumbColor = Lilac, activeTrackColor = Lilac))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(timeLabel(position), color = Muted, style = MaterialTheme.typography.labelSmall)
                    Text(timeLabel(duration), color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            } else Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = { vm.previous() }) { Icon(Icons.Rounded.SkipPrevious, "Anterior", modifier = Modifier.size(32.dp)) }
                FilledIconButton(onClick = { vm.togglePlayback() }, modifier = Modifier.size(68.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Lilac)) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir / pausar",
                        tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { vm.next() }) { Icon(Icons.Rounded.SkipNext, "Siguiente", modifier = Modifier.size(32.dp)) }
            }
            Spacer(Modifier.height(13.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { showLyrics = false }) {
                    Icon(Icons.Rounded.Album, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp)); Text("Portada", color = if (!showLyrics) Lilac else Muted)
                }
                TextButton(onClick = { showLyrics = true }) {
                    Icon(Icons.Rounded.Subject, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp)); Text("Letra", color = if (showLyrics) Lilac else Muted)
                }
                if (song.canDownload) TextButton(onClick = { onDownload(song) }) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp)); Text("Guardar")
                }
            }
            if (showLyrics) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (loading) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else if (!lyrics.hasContent) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("No hay letra disponible para esta grabación.", color = Muted)
                } else if (lyrics.lines.isNotEmpty()) {
                    val active = lyrics.lines.indexOfLast { it.timeMs <= position }.coerceAtLeast(0)
                    val scrollState = rememberLazyListState()
                    LaunchedEffect(active, song.id) { scrollState.animateScrollToItem(active) }
                    LazyColumn(state = scrollState, modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        items(lyrics.lines.size) { index ->
                            val line = lyrics.lines[index]
                            Text(line.text, modifier = Modifier.fillMaxWidth().clickable { vm.seekTo(line.timeMs) },
                                color = if (index == active) MaterialTheme.colorScheme.onBackground else Muted,
                                fontWeight = if (index == active) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.titleMedium)
                        }
                    }
                } else {
                    Text(lyrics.plain ?: "", modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            } else Spacer(Modifier.weight(.1f))
        }
    }
}

@Composable
private fun DownloadDialog(track: MusicTrack, close: () -> Unit, confirm: (String) -> Unit) {
    val options = if (track.source == SourceType.JAMENDO) listOf(
        "flac" to "FLAC · sin pérdida (si existe)",
        "ogg" to "OGG · comprimido",
        "mp32" to "MP3 · calidad VBR",
        "mp31" to "MP3 · 96 kbps")
        else listOf("original" to "Archivo original autorizado por el artista")
    AlertDialog(onDismissRequest = close,
        title = { Text("Descargar canción") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("${track.title} · ${track.artist}", color = Muted)
                Text("Solo se ofrecen formatos autorizados por esta fuente.", color = Muted, style = MaterialTheme.typography.bodySmall)
                options.forEach { (code, name) ->
                    OutlinedButton(onClick = { confirm(code) }, modifier = Modifier.fillMaxWidth()) {
                        Text(name, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Cancelar") } })
}

@Composable
private fun AccessCard(onRequest: () -> Unit) {
    SectionCard {
        Icon(Icons.Rounded.FolderOpen, null, tint = Lilac)
        Text("Conecta tu biblioteca local", fontWeight = FontWeight.Bold)
        Text("Autoriza el acceso de lectura a las canciones de tu teléfono. No modificaremos tus archivos.", color = Muted)
        Button(onClick = onRequest) { Text("Permitir acceso a música") }
    }
}

@Composable
private fun HeaderText(main: String, sub: String? = null) {
    Column {
        Text(main, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (sub != null) Text(sub, color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardBg)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(35.dp), contentAlignment = Alignment.Center) { Text(text, color = Muted) }
}

@Composable
private fun Artwork(track: MusicTrack, modifier: Modifier = Modifier, radius: androidx.compose.ui.unit.Dp = 12.dp) {
    val context = LocalContext.current
    val model by produceState<Any?>(initialValue = track.artwork, key1 = track.id) {
        if (track.source == SourceType.LOCAL) {
            val embedded = withContext(Dispatchers.IO) {
                runCatching {
                    MediaMetadataRetriever().let { retriever ->
                        try {
                            retriever.setDataSource(context, Uri.parse(track.url))
                            retriever.embeddedPicture
                        } finally { retriever.release() }
                    }
                }.getOrNull()
            }
            value = embedded ?: track.artwork
        } else value = track.artwork
    }
    Box(modifier.clip(RoundedCornerShape(radius))
        .background(Brush.linearGradient(listOf(Color(0xFF73559D), Color(0xFF263A58)))),
        contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = .65f), modifier = Modifier.size(35.dp))
        if (model != null) AsyncImage(
            model = model, contentDescription = "Portada: ${track.title}", contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(radius))
        )
    }
}

private fun timeLabel(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
