package com.jainam.duskwave.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.Foundation.NSProcessInfo

@Composable
fun DuskwaveIosApp() {
    val player = remember { IosAudioPlayer().also { it.configureAudioSession() } }
    val scope = rememberCoroutineScope()
    var tracks by remember { mutableStateOf(emptyList<IosTrack>()) }
    var trending by remember { mutableStateOf(emptyList<IosTrack>()) }
    var searchResults by remember { mutableStateOf(emptyList<IosTrack>()) }
    var searchLoading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(emptySet<String>()) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var showPlayer by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var currentArtwork by remember { mutableStateOf<ImageBitmap?>(null) }
    val focusManager = LocalFocusManager.current

    fun refresh() {
        val loaded = scanLibrary()
        tracks = loaded
        player.setTracks(loaded)
        tick += 1
    }

    fun playResolved(list: List<IosTrack>, index: Int) {
        if (list.isEmpty() || index !in list.indices) return
        val selected = list[index]
        if (!selected.isRemote) {
            player.playQueue(list, index)
            tick += 1
            return
        }
        status = "Loading ${selected.title}…"
        scope.launch {
            val url = runCatching { IosCatalog.resolveStream(selected.videoId ?: return@launch) }.getOrNull()
            if (url.isNullOrBlank()) {
                status = "Couldn't load this track. Check your connection."
                tick += 1
                return@launch
            }
            status = null
            val resolved = selected.copy(path = url)
            val resolvedList = list.toMutableList().also { it[index] = resolved }
            player.playQueue(resolvedList, index)
            // Prewarm radio queue for remote tracks.
            val related = runCatching { IosCatalog.radio(selected.videoId ?: "") }.getOrDefault(emptyList())
            if (related.isNotEmpty()) {
                val merged = (resolvedList + related).distinctBy { it.id }
                player.setTracks(merged)
            }
            tick += 1
        }
    }

    DisposableEffect(Unit) {
        player.onTick = { tick += 1 }
        player.onTrackChanged = { track ->
            currentArtwork = loadArtwork(track.path)
            tick += 1
        }
        onDispose {
            player.onTick = null
            player.onTrackChanged = null
        }
    }

    LaunchedEffect(Unit) {
        favorites = loadFavorites()
        refresh()
        trending = runCatching { IosCatalog.trendingSongs() }.getOrDefault(emptyList())
        val env = NSProcessInfo.processInfo.environment
        (env["DUSKWAVE_TAB"] as? String)?.toIntOrNull()?.let { tab = it.coerceIn(0, 4) }
        (env["DUSKWAVE_QUERY"] as? String)?.let { query = it }
        if ((env["DUSKWAVE_AUTOPLAY"] as? String) == "1" && tracks.isNotEmpty()) {
            player.playQueue(tracks, 0)
            showPlayer = true
            tick += 1
        }
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            searchLoading = false
            return@LaunchedEffect
        }
        searchLoading = true
        delay(350)
        if (query.trim() != q) return@LaunchedEffect
        val online = runCatching { IosCatalog.searchSongs(q) }.getOrDefault(emptyList())
        searchResults = online
        searchLoading = false
    }

    @Suppress("UNUSED_VARIABLE")
    val revision = tick

    val current = player.current
    val barsHidden = tab == 4 && searchFocused

    val openImport: () -> Unit = {
        presentDocumentPicker { refresh() }
    }
    val play: (List<IosTrack>, Int) -> Unit = { list, index -> playResolved(list, index) }
    val toggle: () -> Unit = { player.togglePlayPause(); tick += 1 }
    val next: () -> Unit = {
        val nextTrack = player.queueTracks.getOrNull(player.queuePosition + 1)
        if (nextTrack != null && nextTrack.isRemote && nextTrack.path.startsWith("remote:")) {
            playResolved(player.queueTracks, player.queuePosition + 1)
        } else {
            player.next(); tick += 1
        }
    }
    val previous: () -> Unit = { player.previous(); tick += 1 }
    val openProfile: () -> Unit = {
        focusManager.clearFocus(); searchFocused = false; tab = 3
    }
    val playMood: (DsMood) -> Unit = { mood ->
        scope.launch {
            status = "Finding ${mood.title} music…"
            val results = runCatching { IosCatalog.searchSongs(mood.title + " music") }.getOrDefault(emptyList())
            status = null
            if (results.isNotEmpty()) {
                playResolved(results, 0)
                showPlayer = true
            } else if (tracks.isNotEmpty()) {
                playResolved(tracks, 0)
            } else {
                status = "No results right now. Check your connection."
            }
        }
    }
    val selectTab: (Int) -> Unit = { selected ->
        focusManager.clearFocus(); searchFocused = false; tab = selected
    }
    val toggleFavorite: (String) -> Unit = { id ->
        favorites = if (id in favorites) favorites - id else favorites + id
        saveFavorites(favorites)
    }

    Box(modifier = Modifier.fillMaxSize().background(DsBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> HomeScreen(
                        tracks = tracks,
                        trending = trending,
                        bottomInset = 16.dp,
                        onPlay = play,
                        onOpenTab = selectTab,
                        onMood = playMood,
                        onImport = openImport,
                        onProfile = openProfile,
                    )
                    1 -> ExploreScreen(
                        tracks = tracks,
                        trending = trending,
                        bottomInset = 16.dp,
                        onPlay = play,
                        onMood = playMood,
                        onProfile = openProfile,
                    )
                    2 -> RadioScreen(
                        tracks = tracks,
                        trending = trending,
                        bottomInset = 16.dp,
                        onRadioPlay = { list ->
                            if (list.isEmpty()) {
                                scope.launch {
                                    val t = runCatching { IosCatalog.trendingSongs() }.getOrDefault(emptyList())
                                    if (t.isNotEmpty()) playResolved(t, 0) else status = "No connection for radio."
                                }
                            } else play(list, 0)
                        },
                        onImport = openImport,
                        onProfile = openProfile,
                    )
                    3 -> LibraryScreen(
                        tracks = tracks,
                        favorites = favorites,
                        bottomInset = 16.dp,
                        onPlay = play,
                        onImport = openImport,
                        onProfile = openProfile,
                    )
                    else -> SearchScreen(
                        tracks = tracks,
                        onlineResults = searchResults,
                        searchLoading = searchLoading,
                        query = query,
                        onQueryChange = { query = it },
                        bottomInset = 16.dp,
                        onPlay = { list, index ->
                            focusManager.clearFocus()
                            searchFocused = false
                            play(list, index)
                        },
                        onMood = playMood,
                        onImport = openImport,
                        onProfile = openProfile,
                        onFocusChange = { searchFocused = it },
                    )
                }

                if (status != null) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        androidx.compose.material3.Text(
                            text = status ?: "",
                            color = DsOnSurface,
                            modifier = Modifier
                                .background(DsSurfaceVariant, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (!barsHidden) {
                if (current != null) {
                    DsMiniPlayer(
                        track = current,
                        isPlaying = player.isPlaying,
                        onOpen = { showPlayer = true },
                        onToggle = toggle,
                        onNext = next,
                    )
                }
                DsGlassNavBar(
                    selectedIndex = tab,
                    onSelect = selectTab,
                )
            }
        }

        if (showPlayer && current != null) {
            NowPlayingScreen(
                track = current,
                artwork = currentArtwork,
                isPlaying = player.isPlaying,
                positionSec = player.positionSec,
                durationSec = player.durationSec,
                shuffle = player.shuffle,
                repeatMode = player.repeatMode,
                isFavorite = current.id in favorites,
                queue = player.queueTracks,
                queuePosition = player.queuePosition,
                onClose = { showPlayer = false },
                onToggle = toggle,
                onNext = next,
                onPrevious = previous,
                onSeek = { target -> player.seekTo(target); tick += 1 },
                onShuffle = { player.toggleShuffle(); tick += 1 },
                onRepeat = { player.cycleRepeat(); tick += 1 },
                onFavorite = { toggleFavorite(current.id) },
                onQueueJump = { index ->
                    val target = player.queueTracks.getOrNull(index)
                    if (target != null && target.isRemote && target.path.startsWith("remote:")) {
                        playResolved(player.queueTracks, index)
                    } else {
                        player.playAtQueuePosition(index); tick += 1
                    }
                },
            )
        }
    }
}
