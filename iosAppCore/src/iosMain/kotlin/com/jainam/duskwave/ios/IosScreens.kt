package com.jainam.duskwave.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun DsTopProfileRow(onProfile: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        DsProfileButton(onClick = onProfile)
    }
}

// ---------------------------------------------------------------------------
// Home
// ---------------------------------------------------------------------------

@Composable
internal fun HomeScreen(
    tracks: List<IosTrack>,
    trending: List<IosTrack> = emptyList(),
    bottomInset: Dp,
    onPlay: (List<IosTrack>, Int) -> Unit,
    onOpenTab: (Int) -> Unit,
    onMood: (DsMood) -> Unit,
    onImport: () -> Unit,
    onProfile: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInset),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "duskwave",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.2).sp,
                    modifier = Modifier.weight(1f),
                )
                DsProfileButton(onClick = onProfile)
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
        item {
            DsSectionHeader(
                title = "Find Your Mood",
                onShowAll = { onOpenTab(1) },
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(DsHomeMoods, key = { it.id }) { mood ->
                    MoodShelfCard(mood = mood, onClick = { onMood(mood) })
                }
            }
        }
        item { Spacer(Modifier.height(26.dp)) }

        if (trending.isNotEmpty()) {
            item {
                DsSectionHeader(
                    title = "Trending now",
                    subtitle = "Popular on JioSaavn",
                )
            }
            item { Spacer(Modifier.height(6.dp)) }
            itemsIndexed(trending.take(12), key = { _, track -> "trend-${track.id}" }) { index, track ->
                DsTrackRow(
                    track = track,
                    onClick = { onPlay(trending, index) },
                )
            }
            item { Spacer(Modifier.height(18.dp)) }
        }

        if (tracks.isNotEmpty()) {
            val recent = tracks.take(8)
            item {
                DsSectionHeader(
                    title = "Recently Added",
                    subtitle = "Fresh from your library",
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(recent, key = { _, track -> track.id }) { index, track ->
                        DsShelfTrackCard(
                            track = track,
                            onClick = { onPlay(tracks, index) },
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(26.dp)) }
            item {
                DsSectionHeader(
                    title = "All Songs",
                    subtitle = "${tracks.size} tracks",
                )
            }
            item { Spacer(Modifier.height(6.dp)) }
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                DsTrackRow(
                    track = track,
                    onClick = { onPlay(tracks, index) },
                )
            }
        } else {
            item {
                DsEmptyPrompt(
                    title = "Bring your own music",
                    body = "Import audio files from Files to start listening. Everything stays on this device.",
                    buttonText = "Import files",
                    onButton = onImport,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Explore
// ---------------------------------------------------------------------------

@Composable
private fun AlbumCard(
    title: String,
    albumTracks: List<IosTrack>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            DsArtwork(
                track = albumTracks.first(),
                size = maxWidth,
                radius = 16.dp,
                iconFraction = 0.34f,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = DsTitleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${albumTracks.first().artist} · ${albumTracks.size} songs",
            style = DsBodyMedium,
            color = DsOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun AlbumGrid(
    albums: List<Pair<String, List<IosTrack>>>,
    onPlay: (List<IosTrack>, Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        albums.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { (title, albumTracks) ->
                    AlbumCard(
                        title = title,
                        albumTracks = albumTracks,
                        onClick = { onPlay(albumTracks, 0) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun ExploreScreen(
    tracks: List<IosTrack>,
    trending: List<IosTrack> = emptyList(),
    bottomInset: Dp,
    onPlay: (List<IosTrack>, Int) -> Unit,
    onMood: (DsMood) -> Unit,
    onProfile: () -> Unit,
) {
    val albums = remember(tracks) {
        tracks
            .groupBy { it.album.trim().ifBlank { "Local library" } }
            .map { (album, albumTracks) ->
                val title = if (album == "Local library") "Local files" else album
                title to albumTracks
            }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInset),
    ) {
        item {
            Text(
                text = "Explore",
                style = androidx.compose.material3.MaterialTheme.typography.displayLarge,
                color = DsOnSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 14.dp),
            )
        }
        item {
            MoodGrid(
                moods = DsExploreMoods,
                onMoodClick = onMood,
            )
        }
        if (trending.isNotEmpty()) {
            item { Spacer(Modifier.height(28.dp)) }
            item {
                DsSectionHeader(
                    title = "Trending now",
                    subtitle = "Popular on JioSaavn",
                )
            }
            item { Spacer(Modifier.height(6.dp)) }
            itemsIndexed(trending.take(10), key = { _, track -> "explore-trend-${track.id}" }) { index, track ->
                DsTrackRow(track = track, onClick = { onPlay(trending, index) })
            }
        }
        if (albums.isNotEmpty()) {
            item { Spacer(Modifier.height(28.dp)) }
            item {
                DsSectionHeader(
                    title = "Your albums",
                    subtitle = "${albums.size} albums",
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
            item { AlbumGrid(albums = albums, onPlay = onPlay) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

// ---------------------------------------------------------------------------
// Radio
// ---------------------------------------------------------------------------

@Composable
private fun StationCard(
    title: String,
    subtitle: String,
    colors: List<Color>,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(colors))
                .padding(14.dp),
        ) {
            Text(
                text = title,
                style = DsTitleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart).padding(end = 34.dp),
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.34f),
                modifier = Modifier.align(Alignment.BottomEnd).size(46.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = subtitle,
            style = DsBodyMedium,
            color = DsOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
internal fun RadioScreen(
    tracks: List<IosTrack>,
    trending: List<IosTrack> = emptyList(),
    bottomInset: Dp,
    onRadioPlay: (List<IosTrack>) -> Unit,
    onImport: () -> Unit,
    onProfile: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInset),
    ) {
        item {
            Text(
                text = "Radio",
                style = androidx.compose.material3.MaterialTheme.typography.displayLarge,
                color = DsOnSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 14.dp),
            )
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF4E1B8A),
                                Color(0xFF8A345D),
                                Color(0xFFC15B55),
                            ),
                        ),
                    )
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                Column {
                    Text(
                        text = "Radio, tuned to your library",
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2f).sp,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(12.dp))
                    DsPillButton(
                        text = if (tracks.isEmpty() && trending.isNotEmpty()) "Start radio" else "Shuffle all",
                        icon = DuskIcons.Shuffle,
                        onClick = {
                            if (tracks.isEmpty() && trending.isEmpty()) onImport()
                            else onRadioPlay(if (tracks.isEmpty()) emptyList() else tracks)
                        },
                    )
                }
            }
        }

        if (trending.isNotEmpty()) {
            item { Spacer(Modifier.height(28.dp)) }
            item {
                DsSectionHeader(
                    title = "Trending stations",
                    subtitle = "Start a radio from what is popular",
                )
            }
            item { Spacer(Modifier.height(6.dp)) }
            itemsIndexed(trending.take(8), key = { _, track -> "radio-trend-${track.id}" }) { index, track ->
                DsTrackRow(
                    track = track,
                    onClick = { onRadioPlay(trending.drop(index)) },
                )
            }
        }
        if (tracks.isEmpty() && trending.isEmpty()) {
            item {
                DsEmptyPrompt(
                    title = "No stations yet",
                    body = "Import a few songs and Duskwave turns them into personal radio stations on this device.",
                    buttonText = "Import files",
                    onButton = onImport,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        }
        if (tracks.isNotEmpty()) {
            item { Spacer(Modifier.height(28.dp)) }
            item {
                DsSectionHeader(
                    title = "Stations for you",
                    subtitle = "Built from your local library",
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StationCard(
                        title = "Library Radio",
                        subtitle = "${tracks.size} songs · shuffled",
                        colors = listOf(Color(0xFF6032C4), Color(0xFF2A1650)),
                        icon = DuskIcons.TabRadio,
                        onClick = { onRadioPlay(tracks) },
                        modifier = Modifier.weight(1f),
                    )
                    StationCard(
                        title = "Recently Added",
                        subtitle = "${minOf(10, tracks.size)} songs · shuffled",
                        colors = listOf(Color(0xFFB64472), Color(0xFF3E1B3A)),
                        icon = DuskIcons.Clock,
                        onClick = { onRadioPlay(tracks.take(10)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

// ---------------------------------------------------------------------------
// Library
// ---------------------------------------------------------------------------

@Composable
private fun LibraryTopPill(
    onClock: () -> Unit,
    onProfile: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(DsPillShape)
            .background(Color(0xFF121214))
            .border(0.75.dp, Color.White.copy(alpha = 0.09f), DsPillShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onClock),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = DuskIcons.Clock,
                contentDescription = "Recently added",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(DsSurfaceVariant)
                .clickable(onClick = onProfile),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Profile",
                tint = Color(0xFFC4C4C8),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DsLibraryRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.1.sp,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = DuskIcons.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF6E6E73),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun LibraryGridCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(DsSurfaceVariant)
                .border(0.5.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = DsTitleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = DsBodyMedium,
            color = DsOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
internal fun LibraryScreen(
    tracks: List<IosTrack>,
    favorites: Set<String>,
    bottomInset: Dp,
    onPlay: (List<IosTrack>, Int) -> Unit,
    onImport: () -> Unit,
    onProfile: () -> Unit,
) {
    var showLocalSongs by remember { mutableStateOf(false) }
    val favoriteTracks = remember(tracks, favorites) { tracks.filter { it.id in favorites } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInset),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                LibraryTopPill(
                    onClock = {
                        if (tracks.isEmpty()) onImport() else showLocalSongs = !showLocalSongs
                    },
                    onProfile = onProfile,
                )
            }
        }
        item {
            Text(
                text = "Library",
                style = androidx.compose.material3.MaterialTheme.typography.displayLarge,
                color = DsOnSurface,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        item {
            DsLibraryRow(
                icon = DuskIcons.Download,
                label = "Import Files",
                onClick = onImport,
            )
        }
        item { DsDivider(startPadding = 56.dp) }
        item {
            DsLibraryRow(
                icon = Icons.Rounded.Folder,
                label = "Local Music",
                onClick = {
                    if (tracks.isEmpty()) onImport() else showLocalSongs = !showLocalSongs
                },
            )
        }
        if (showLocalSongs && tracks.isNotEmpty()) {
            item { Spacer(Modifier.height(2.dp)) }
            itemsIndexed(tracks, key = { _, track -> "library-${track.id}" }) { index, track ->
                DsTrackRow(
                    track = track,
                    onClick = { onPlay(tracks, index) },
                    horizontalPadding = 18.dp,
                )
            }
            item { DsDivider(startPadding = 56.dp) }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            DsSectionHeader(title = "Playlists")
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LibraryGridCard(
                    icon = DuskIcons.PlayerPlay,
                    title = "All Songs",
                    subtitle = "${tracks.size} tracks",
                    onClick = {
                        if (tracks.isEmpty()) onImport() else onPlay(tracks, 0)
                    },
                    modifier = Modifier.width(150.dp),
                )
                LibraryGridCard(
                    icon = DuskIcons.Heart,
                    title = "Favorites",
                    subtitle = "${favorites.size} liked",
                    onClick = {
                        if (favoriteTracks.isNotEmpty()) onPlay(favoriteTracks, 0)
                    },
                    modifier = Modifier.width(150.dp),
                )
            }
        }
        item { Spacer(Modifier.height(34.dp)) }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (tracks.isEmpty()) {
                        "Import audio files from Files to start listening.\nYour music stays on this device."
                    } else {
                        "Your library lives on this device.\nImport more files anytime, or tap a song to play."
                    },
                    color = DsOnSurfaceVariant,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                DsPillButton(
                    text = if (tracks.isEmpty()) "Import files" else "Add music",
                    onClick = onImport,
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "iOS preview: JioSaavn streaming + local files. YouTube Music, account sign-in, Spotify import, Dolby/Atmos, and Listen Together are not in this build yet.",
                    color = DsOnSurfaceVariant.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

@Composable
private fun DsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(DsPillShape)
            .background(DsFieldFill)
            .border(0.75.dp, Color.White.copy(alpha = 0.10f), DsPillShape)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = DuskIcons.Search,
                contentDescription = "Search",
                tint = Color(0xFF9A9AA0),
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = "Search songs, artists, albums",
                        color = DsOnSurfaceVariant,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp,
                    ),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChange(it.isFocused) },
                )
            }
            if (value.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = Color(0xFF9A9AA0),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private fun searchSuggestions(
    tracks: List<IosTrack>,
    query: String,
    matches: List<IosTrack>,
): List<String> {
    val out = mutableListOf<String>()
    matches.map { it.title }.distinct().forEach { title ->
        if (out.size < 3 && !title.equals(query, ignoreCase = true)) out.add(title)
    }
    tracks.map { it.artist }
        .filter {
            it.isNotBlank() &&
                !it.equals("Unknown artist", ignoreCase = true) &&
                it.contains(query, ignoreCase = true)
        }
        .distinct()
        .forEach { artist ->
            if (out.size < 3) out.add("$artist songs")
        }
    if (out.isEmpty()) out.add(query)
    if (out.size < 3) out.add("$query songs")
    if (out.size < 3) out.add("$query mix")
    return out.distinct().take(3)
}

@Composable
private fun SuggestionRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = DuskIcons.Search,
            contentDescription = null,
            tint = DsOnSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.NorthEast,
            contentDescription = "Use suggestion",
            tint = DsOnSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun SearchScreen(
    tracks: List<IosTrack>,
    onlineResults: List<IosTrack> = emptyList(),
    searchLoading: Boolean = false,
    query: String,
    onQueryChange: (String) -> Unit,
    bottomInset: Dp,
    onPlay: (List<IosTrack>, Int) -> Unit,
    onMood: (DsMood) -> Unit,
    onImport: () -> Unit,
    onProfile: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val q = query.trim()
    val localMatches = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }
    val suggestions = remember(tracks, q, localMatches) {
        if (q.isEmpty()) emptyList() else searchSuggestions(tracks, q, localMatches)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DsSearchField(
                value = query,
                onValueChange = onQueryChange,
                onFocusChange = onFocusChange,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            DsProfileButton(onClick = onProfile)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomInset),
        ) {
            if (q.isEmpty()) {
                if (tracks.isEmpty()) {
                    item {
                        DsEmptyPrompt(
                            title = "Search your library",
                            body = "Import audio files to search songs, artists, and albums. Everything stays on this device.",
                            buttonText = "Import files",
                            onButton = onImport,
                            modifier = Modifier.padding(top = 44.dp),
                        )
                    }
                } else {
                    item {
                        DsSectionHeader(
                            title = "Browse",
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                    item {
                        MoodGrid(
                            moods = DsExploreMoods.take(6),
                            onMoodClick = onMood,
                        )
                    }
                    item { Spacer(Modifier.height(26.dp)) }
                    item {
                        DsSectionHeader(
                            title = "Songs",
                            subtitle = "${tracks.size} tracks",
                        )
                    }
                    item { Spacer(Modifier.height(6.dp)) }
                    itemsIndexed(tracks, key = { _, track -> "browse-${track.id}" }) { index, track ->
                        DsTrackRow(
                            track = track,
                            onClick = { onPlay(tracks, index) },
                        )
                    }
                }
            } else {
                itemsIndexed(suggestions, key = { index, _ -> "suggestion-$index" }) { _, suggestion ->
                    SuggestionRow(
                        text = suggestion,
                        onClick = { onQueryChange(suggestion) },
                    )
                }
                if (searchLoading) {
                    item {
                        Text(
                            text = "Searching JioSaavn…",
                            style = DsBodyMedium,
                            color = DsOnSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                        )
                    }
                }
                if (onlineResults.isNotEmpty()) {
                    item {
                        DsSectionHeader(title = "Top results", subtitle = "JioSaavn")
                    }
                    item { Spacer(Modifier.height(6.dp)) }
                    itemsIndexed(onlineResults, key = { _, track -> "online-${track.id}" }) { index, track ->
                        DsTrackRow(
                            track = track,
                            onClick = {
                                focusManager.clearFocus()
                                onFocusChange(false)
                                onPlay(onlineResults, index)
                            },
                            artSize = 52.dp,
                            artRadius = 8.dp,
                            horizontalPadding = 18.dp,
                            verticalPadding = 6.dp,
                        )
                    }
                }
                if (localMatches.isNotEmpty()) {
                    item { Spacer(Modifier.height(10.dp)) }
                    item { DsSectionHeader(title = "In your library", subtitle = "${localMatches.size} tracks") }
                    item { Spacer(Modifier.height(6.dp)) }
                    itemsIndexed(localMatches, key = { _, track -> "local-${track.id}" }) { index, track ->
                        DsTrackRow(
                            track = track,
                            onClick = {
                                focusManager.clearFocus()
                                onFocusChange(false)
                                onPlay(localMatches, index)
                            },
                            artSize = 52.dp,
                            artRadius = 8.dp,
                            horizontalPadding = 18.dp,
                            verticalPadding = 6.dp,
                        )
                    }
                }
                if (!searchLoading && onlineResults.isEmpty() && localMatches.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "No results found",
                                style = DsTitleMedium,
                                color = Color.White,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Try a different search, or check your connection for online results.",
                                style = DsBodyMedium,
                                color = DsOnSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
