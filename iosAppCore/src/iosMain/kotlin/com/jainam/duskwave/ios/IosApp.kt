package com.jainam.duskwave.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import platform.Foundation.NSProcessInfo

@Composable
fun DuskwaveIosApp() {
    val player = remember { IosAudioPlayer().also { it.configureAudioSession() } }
    var tracks by remember { mutableStateOf(emptyList<IosTrack>()) }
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
        // Simulator/CI launch hooks. Unset in normal use.
        val env = NSProcessInfo.processInfo.environment
        (env["DUSKWAVE_TAB"] as? String)?.toIntOrNull()?.let { tab = it.coerceIn(0, 4) }
        (env["DUSKWAVE_QUERY"] as? String)?.let { query = it }
        if ((env["DUSKWAVE_AUTOPLAY"] as? String) == "1" && tracks.isNotEmpty()) {
            player.playQueue(tracks, 0)
            showPlayer = true
            tick += 1
        }
    }

    // Snapshot read: player callbacks bump `tick` so the app re-reads playback state.
    @Suppress("UNUSED_VARIABLE")
    val revision = tick

    val current = player.current
    val barsHidden = tab == 4 && searchFocused

    val openImport: () -> Unit = {
        presentDocumentPicker {
            refresh()
        }
    }
    val play: (List<IosTrack>, Int) -> Unit = { list, index ->
        if (list.isNotEmpty()) {
            player.playQueue(list, index)
            tick += 1
        }
    }
    val toggle: () -> Unit = {
        player.togglePlayPause()
        tick += 1
    }
    val next: () -> Unit = {
        player.next()
        tick += 1
    }
    val previous: () -> Unit = {
        player.previous()
        tick += 1
    }
    val openProfile: () -> Unit = {
        focusManager.clearFocus()
        searchFocused = false
        tab = 3
    }
    val playMood: (DsMood) -> Unit = { _ ->
        if (tracks.isEmpty()) openImport() else play(tracks, 0)
    }
    val selectTab: (Int) -> Unit = { selected ->
        focusManager.clearFocus()
        searchFocused = false
        tab = selected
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
                        bottomInset = 16.dp,
                        onPlay = play,
                        onOpenTab = selectTab,
                        onMood = playMood,
                        onImport = openImport,
                        onProfile = openProfile,
                    )
                    1 -> ExploreScreen(
                        tracks = tracks,
                        bottomInset = 16.dp,
                        onPlay = play,
                        onMood = playMood,
                        onProfile = openProfile,
                    )
                    2 -> RadioScreen(
                        tracks = tracks,
                        bottomInset = 16.dp,
                        onRadioPlay = { list ->
                            if (list.isEmpty()) openImport() else play(list, 0)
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
                onSeek = { target ->
                    player.seekTo(target)
                    tick += 1
                },
                onShuffle = {
                    player.toggleShuffle()
                    tick += 1
                },
                onRepeat = {
                    player.cycleRepeat()
                    tick += 1
                },
                onFavorite = { toggleFavorite(current.id) },
                onQueueJump = { index ->
                    player.playAtQueuePosition(index)
                    tick += 1
                },
            )
        }
    }
}
