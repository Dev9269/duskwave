package com.jainam.duskwave.ios

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun PlayerCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    glyphSize: Dp = 24.dp,
    active: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (active) 0.26f else 0.12f))
            .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(glyphSize),
        )
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    slotSize: Dp,
    glyphSize: Dp,
    onClick: () -> Unit,
    scaleY: Float = 1f,
) {
    Box(
        modifier = Modifier
            .size(slotSize)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .size(glyphSize)
                .graphicsLayer { this.scaleY = scaleY },
        )
    }
}

@Composable
private fun PillSegment(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(58.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(percent = 50))
            .background(if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.62f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun NowPlayingBackdrop(
    artwork: ImageBitmap?,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (artwork != null) {
            Image(
                bitmap = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(46.dp)
                    .graphicsLayer {
                        alpha = 0.55f
                        scaleX = 1.12f
                        scaleY = 1.12f
                    },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF33221B),
                                Color(0xFF151011),
                                Color(0xFF000000),
                            ),
                        ),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Black.copy(alpha = 0.62f),
                            Color.Black.copy(alpha = 0.90f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun PlayerArtwork(
    track: IosTrack,
    artwork: ImageBitmap?,
    side: Dp,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(side)
            .shadow(
                elevation = 22.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF3B2A1E),
                        Color(0xFF1C1614),
                        Color(0xFF0D0E10),
                    ),
                ),
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (artwork != null) {
            Image(
                bitmap = artwork,
                contentDescription = "Album artwork for ${track.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = DuskIcons.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(side * 0.26f),
            )
        }
    }
}

@Composable
private fun QueuePanel(
    queue: List<IosTrack>,
    queuePosition: Int,
    onClose: () -> Unit,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF20D0D0F)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Up next",
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2f).sp,
                        color = Color.White,
                    )
                    Text(
                        text = "${queue.size} songs in queue",
                        style = DsBodyMedium,
                        color = DsOnSurfaceVariant,
                    )
                }
                PlayerCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close queue",
                    onClick = onClose,
                    glyphSize = 20.dp,
                )
            }
            Spacer(Modifier.height(12.dp))
            DsDivider()
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                itemsIndexed(queue, key = { index, track -> "queue-$index-${track.id}" }) { index, track ->
                    val current = index == queuePosition
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (current) Color.White.copy(alpha = 0.07f) else Color.Transparent)
                            .clickable { onJump(index) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DsArtwork(track = track, size = 46.dp, radius = 7.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = DsTitleMedium,
                                color = if (current) Color.White else Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist,
                                style = DsBodyMedium,
                                color = DsOnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (current) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = DuskIcons.PlayerPlay,
                                contentDescription = "Now playing",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NowPlayingScreen(
    track: IosTrack,
    artwork: ImageBitmap?,
    isPlaying: Boolean,
    positionSec: Double,
    durationSec: Double,
    shuffle: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    queue: List<IosTrack>,
    queuePosition: Int,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Double) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onFavorite: () -> Unit,
    onQueueJump: (Int) -> Unit,
) {
    var showQueue by remember { mutableStateOf(false) }
    var showLyricsNote by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        NowPlayingBackdrop(artwork = artwork)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val artSide = minOf(maxWidth - 60.dp, maxHeight * 0.43f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 30.dp)
                    .padding(top = 6.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerCircleButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close player",
                        onClick = onClose,
                        glyphSize = 26.dp,
                    )
                    Spacer(Modifier.weight(1f))
                    PlayerCircleButton(
                        icon = DuskIcons.Queue,
                        contentDescription = "Up next",
                        onClick = { showQueue = true },
                        glyphSize = 22.dp,
                    )
                }

                Spacer(Modifier.weight(0.42f))
                PlayerArtwork(track = track, artwork = artwork, side = artSide)
                Spacer(Modifier.weight(0.22f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2f).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = track.artist,
                            color = Color.White.copy(alpha = 0.60f),
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    PlayerCircleButton(
                        icon = if (isFavorite) DuskIcons.HeartFilled else DuskIcons.Heart,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        onClick = onFavorite,
                        size = 38.dp,
                        glyphSize = 20.dp,
                        active = isFavorite,
                    )
                }

                Spacer(Modifier.height(6.dp))
                DsScrubber(
                    positionSec = positionSec,
                    durationSec = durationSec,
                    onSeek = onSeek,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatTime(positionSec),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = formatTime(durationSec),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransportButton(
                        icon = DuskIcons.PlayerPrevious,
                        contentDescription = "Previous track",
                        slotSize = 56.dp,
                        glyphSize = 44.dp,
                        onClick = onPrevious,
                        scaleY = 0.85f,
                    )
                    TransportButton(
                        icon = if (isPlaying) DuskIcons.PlayerPause else DuskIcons.PlayerPlay,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        slotSize = 74.dp,
                        glyphSize = 72.dp,
                        onClick = onToggle,
                    )
                    TransportButton(
                        icon = DuskIcons.PlayerNext,
                        contentDescription = "Next track",
                        slotSize = 56.dp,
                        glyphSize = 44.dp,
                        onClick = onNext,
                        scaleY = 0.85f,
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLyricsNote = !showLyricsNote },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = DuskIcons.LyricsQuote,
                            contentDescription = "Lyrics",
                            tint = if (showLyricsNote) Color.White else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(DsPillShape)
                            .background(Color.Black.copy(alpha = 0.24f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.12f), DsPillShape)
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillSegment(
                            icon = DuskIcons.Shuffle,
                            contentDescription = if (shuffle) "Shuffle on" else "Shuffle off",
                            active = shuffle,
                            onClick = onShuffle,
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(Color.White.copy(alpha = 0.14f)),
                        )
                        PillSegment(
                            icon = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else DuskIcons.Repeat,
                            contentDescription = when (repeatMode) {
                                RepeatMode.OFF -> "Repeat off"
                                RepeatMode.ALL -> "Repeat all"
                                RepeatMode.ONE -> "Repeat one"
                            },
                            active = repeatMode != RepeatMode.OFF,
                            onClick = onRepeat,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showQueue = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = DuskIcons.Queue,
                            contentDescription = "Up next",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                if (showLyricsNote) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Lyrics aren't available for local files.",
                        color = DsOnSurfaceVariant,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (showQueue) {
            QueuePanel(
                queue = queue,
                queuePosition = queuePosition,
                onClose = { showQueue = false },
                onJump = { index ->
                    onQueueJump(index)
                    showQueue = false
                },
            )
        }
    }
}
