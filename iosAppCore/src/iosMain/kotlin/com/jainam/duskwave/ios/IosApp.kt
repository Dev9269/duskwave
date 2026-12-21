package com.jainam.duskwave.ios

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import platform.Foundation.NSProcessInfo

private val Ember = Color(0xFFFF8B5E)
private val EmberDeep = Color(0xFFB84B2E)
private val Night = Color(0xFF0C0908)
private val NightSoft = Color(0xFF120D0B)
private val Panel = Color(0xFF1B1310)
private val PanelRaised = Color(0xFF241813)
private val Bone = Color(0xFFF5EDEA)
private val Muted = Color(0xFFB9A8A0)

@Composable
fun DuskwaveIosApp() {
    val player = remember { IosAudioPlayer().also { it.configureAudioSession() } }
    var tracks by remember { mutableStateOf(emptyList<IosTrack>()) }
    var favorites by remember { mutableStateOf(emptySet<String>()) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var showPlayer by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("") }
    var currentArtwork by remember { mutableStateOf<ImageBitmap?>(null) }

    fun refresh() {
        val loaded = scanLibrary()
        tracks = loaded
        player.setTracks(loaded)
        status = if (loaded.isEmpty()) "No local tracks yet." else "${loaded.size} local tracks"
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
        // Simulator/CI launch hook. Unset in normal use.
        val env = NSProcessInfo.processInfo.environment
        (env["DUSKWAVE_TAB"] as? String)?.toIntOrNull()?.let { tab = it.coerceIn(0, 2) }
        (env["DUSKWAVE_QUERY"] as? String)?.let { query = it }
        if ((env["DUSKWAVE_AUTOPLAY"] as? String) == "1" && tracks.isNotEmpty()) {
            player.playQueue(tracks, 0)
            showPlayer = true
            tick += 1
        }
    }

    // Snapshot read: player callbacks bump `tick` so the whole screen re-reads playback state.
    @Suppress("UNUSED_VARIABLE")
    val revision = tick

    val colors = darkColorScheme(
        primary = Ember,
        background = NightSoft,
        surface = Panel,
        onBackground = Bone,
        onSurface = Bone,
    )

    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize(), color = NightSoft) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1D120E), NightSoft, Night)))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Header(
                        status = status,
                        onImport = {
                            presentDocumentPicker { imported ->
                                refresh()
                                status = if (imported.isNotEmpty()) "Imported ${imported.size} file(s)" else "No files imported"
                            }
                        }
                    )

                    Spacer(Modifier.height(12.dp))
                    Tabs(selected = tab, onSelect = { tab = it })

                    Spacer(Modifier.height(10.dp))
                    when (tab) {
                        0 -> TrackList(
                            tracks = tracks,
                            favorites = favorites,
                            onPlay = { list, index -> player.playQueue(list, index); tick += 1 },
                            onFavorite = {
                                favorites = if (it in favorites) favorites - it else favorites + it
                                saveFavorites(favorites)
                            },
                            emptyText = "Import audio files from Files to build your library.",
                        )
                        1 -> TrackList(
                            tracks = tracks.filter { it.id in favorites },
                            favorites = favorites,
                            onPlay = { list, index -> player.playQueue(list, index); tick += 1 },
                            onFavorite = {
                                favorites = if (it in favorites) favorites - it else favorites + it
                                saveFavorites(favorites)
                            },
                            emptyText = "No favorites yet. Tap the heart on a track.",
                        )
                        else -> {
                            SearchField(query) { query = it }
                            Spacer(Modifier.height(8.dp))
                            val results = tracks.filter {
                                query.isBlank() ||
                                    it.title.contains(query, ignoreCase = true) ||
                                    it.artist.contains(query, ignoreCase = true) ||
                                    it.album.contains(query, ignoreCase = true)
                            }
                            TrackList(
                                tracks = results,
                                favorites = favorites,
                                onPlay = { list, index -> player.playQueue(list, index); tick += 1 },
                                onFavorite = {
                                    favorites = if (it in favorites) favorites - it else favorites + it
                                    saveFavorites(favorites)
                                },
                                emptyText = if (tracks.isEmpty()) "No tracks imported yet." else "No matches.",
                            )
                        }
                    }

                    MiniPlayer(
                        track = player.current,
                        isPlaying = player.isPlaying,
                        positionSec = player.positionSec,
                        durationSec = player.durationSec,
                        onOpen = { showPlayer = true },
                        onToggle = { player.togglePlayPause(); tick += 1 },
                        onNext = { player.next(); tick += 1 },
                    )
                }

                if (showPlayer && player.current != null) {
                    NowPlaying(
                        track = player.current!!,
                        artwork = currentArtwork,
                        isPlaying = player.isPlaying,
                        positionSec = player.positionSec,
                        durationSec = player.durationSec,
                        shuffle = player.shuffle,
                        repeatMode = player.repeatMode,
                        isFavorite = player.current!!.id in favorites,
                        onClose = { showPlayer = false },
                        onToggle = { player.togglePlayPause(); tick += 1 },
                        onNext = { player.next(); tick += 1 },
                        onPrevious = { player.previous(); tick += 1 },
                        onSeek = { player.seekTo(it); tick += 1 },
                        onShuffle = { player.toggleShuffle(); tick += 1 },
                        onRepeat = { player.cycleRepeat(); tick += 1 },
                        onFavorite = {
                            val id = player.current?.id ?: return@NowPlaying
                            favorites = if (id in favorites) favorites - id else favorites + id
                            saveFavorites(favorites)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(status: String, onImport: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(46.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Ember, EmberDeep))),
            contentAlignment = Alignment.Center,
        ) {
            Text("D", color = Night, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Duskwave", color = Bone, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onImport,
            colors = ButtonDefaults.buttonColors(containerColor = PanelRaised, contentColor = Bone),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Import") }
    }
}

@Composable
private fun Tabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf("Library", "Favorites", "Search").forEachIndexed { index, label ->
            val active = selected == index
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(if (active) PanelRaised else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) Ember else Muted,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) Text("Search tracks, artists, albums", color = Muted, fontSize = 13.sp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(color = Bone, fontSize = 14.sp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
    }
}

@Composable
private fun ColumnScope.TrackList(
    tracks: List<IosTrack>,
    favorites: Set<String>,
    onPlay: (List<IosTrack>, Int) -> Unit,
    onFavorite: (String) -> Unit,
    emptyText: String,
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Text(emptyText, color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TrackRow(
                track = track,
                isFavorite = track.id in favorites,
                onClick = { onPlay(tracks, index) },
                onFavorite = { onFavorite(track.id) },
            )
        }
    }
}

@Composable
private fun TrackRow(track: IosTrack, isFavorite: Boolean, onClick: () -> Unit, onFavorite: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(track, 48.dp, 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, color = Bone, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (track.album.isBlank() || track.album == "Local library") track.artist else "${track.artist} · ${track.album}",
                    color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                tint = if (isFavorite) Ember else Muted,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onFavorite)
                    .padding(8.dp)
                    .size(22.dp),
            )
        }
    }
}

@Composable
private fun Artwork(track: IosTrack, size: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, track.id) {
        value = loadArtwork(track.path)
    }
    val shape = RoundedCornerShape(radius)
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(shape),
        )
    } else {
        Box(
            modifier = Modifier.size(size).clip(shape)
                .background(Brush.linearGradient(listOf(PanelRaised, EmberDeep))),
            contentAlignment = Alignment.Center,
        ) {
            Text(track.title.take(1).uppercase(), color = Bone, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MiniPlayer(
    track: IosTrack?,
    isPlaying: Boolean,
    positionSec: Double,
    durationSec: Double,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    if (track == null) return
    Spacer(Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = PanelRaised),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column {
            val fraction = if (durationSec > 0) (positionSec / durationSec).toFloat().coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Ember,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(track, 42.dp, 9.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = Bone, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Ember)
                        .clickable(onClick = onToggle)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Night,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = Bone,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onNext)
                        .padding(8.dp)
                        .size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun NowPlaying(
    track: IosTrack,
    artwork: ImageBitmap?,
    isPlaying: Boolean,
    positionSec: Double,
    durationSec: Double,
    shuffle: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Double) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onFavorite: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF241511), NightSoft, Night))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Close player",
                    tint = Bone,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .padding(8.dp)
                        .size(28.dp),
                )
                Spacer(Modifier.weight(1f))
                Text("NOW PLAYING", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                    tint = if (isFavorite) Ember else Muted,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onFavorite)
                        .padding(8.dp)
                        .size(24.dp),
                )
            }

            Spacer(Modifier.weight(0.6f))
            if (artwork != null) {
                Image(
                    bitmap = artwork, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(300.dp).clip(RoundedCornerShape(24.dp)),
                )
            } else {
                Box(
                    modifier = Modifier.size(300.dp).clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(PanelRaised, EmberDeep))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(track.title.take(1).uppercase(), color = Bone, fontSize = 84.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.weight(0.45f))

            Text(track.title, color = Bone, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(track.artist, color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Spacer(Modifier.height(18.dp))
            val maxSec = max(durationSec, 1.0)
            Slider(
                value = positionSec.toFloat().coerceIn(0f, maxSec.toFloat()),
                onValueChange = { onSeek(it.toDouble()) },
                valueRange = 0f..maxSec.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Ember,
                    activeTrackColor = Ember,
                    inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionSec), color = Muted, fontSize = 11.sp)
                Text(formatTime(durationSec), color = Muted, fontSize = 11.sp)
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (shuffle) Ember else Muted,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onShuffle)
                        .padding(10.dp)
                        .size(22.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = Bone,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onPrevious)
                        .padding(10.dp)
                        .size(28.dp),
                )
                Box(
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(Ember).clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Night,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = Bone,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onNext)
                        .padding(10.dp)
                        .size(28.dp),
                )
                Icon(
                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatMode == RepeatMode.OFF) Muted else Ember,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onRepeat)
                        .padding(10.dp)
                        .size(22.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                when (repeatMode) {
                    RepeatMode.OFF -> "Repeat off"
                    RepeatMode.ALL -> "Repeat all"
                    RepeatMode.ONE -> "Repeat one"
                },
                color = Muted, fontSize = 11.sp,
            )
            Spacer(Modifier.weight(0.25f))
        }
    }
}
