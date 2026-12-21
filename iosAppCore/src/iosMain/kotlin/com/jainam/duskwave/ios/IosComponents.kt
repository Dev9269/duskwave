package com.jainam.duskwave.ios

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

internal enum class MoodGlyphKind { Bolt, Ovals, Waves, Focus, Sparkle, Moon }

internal data class DsMood(
    val id: String,
    val label: String,
    val bright: Color,
    val dark: Color,
    val glyph: MoodGlyphKind,
    val glyphTint: Color,
)

internal val DsHomeMoods = listOf(
    DsMood("energy", "Energy", Color(0xFF2ECB44), Color(0xFF17A02E), MoodGlyphKind.Bolt, Color(0xFFF7D83C)),
    DsMood("relax", "Relax", Color(0xFF4DBBF5), Color(0xFF2F97D4), MoodGlyphKind.Ovals, Color.White),
    DsMood("blue", "Feeling Blue", Color(0xFF2D50E3), Color(0xFF1D38B5), MoodGlyphKind.Waves, Color(0xFF9BEAFF)),
    DsMood("focus", "Focus", Color(0xFF7E7E82), Color(0xFF4E4E52), MoodGlyphKind.Focus, Color.White),
    DsMood("party", "Party", Color(0xFF8E5CF3), Color(0xFF5A3BB5), MoodGlyphKind.Sparkle, Color(0xFFFFE066)),
    DsMood("sleep", "Sleep", Color(0xFF5647DB), Color(0xFF2E268D), MoodGlyphKind.Moon, Color.White),
)

internal val DsExploreMoods = listOf(
    DsMood("chill", "Chill", Color(0xFF8FB6F0), Color(0xFF5C6D85), MoodGlyphKind.Ovals, Color.White),
    DsMood("commute", "Commute", Color(0xFFE3B300), Color(0xFF75622B), MoodGlyphKind.Waves, Color.White),
    DsMood("energize", "Energize", Color(0xFFE5CC6C), Color(0xFF776C47), MoodGlyphKind.Bolt, Color.White),
    DsMood("feelgood", "Feel good", Color(0xFF8FE4A3), Color(0xFF52775E), MoodGlyphKind.Sparkle, Color.White),
    DsMood("focus", "Focus", Color(0xFFADADAD), Color(0xFF646464), MoodGlyphKind.Focus, Color.White),
    DsMood("gaming", "Gaming", Color(0xFF5C5C5C), Color(0xFF383838), MoodGlyphKind.Focus, Color.White),
    DsMood("party", "Party", Color(0xFFA37BF7), Color(0xFF5B4A8B), MoodGlyphKind.Sparkle, Color.White),
    DsMood("romance", "Romance", Color(0xFFC60A0A), Color(0xFF7A2F2F), MoodGlyphKind.Moon, Color.White),
    DsMood("sad", "Sad", Color(0xFF7E7E7E), Color(0xFF545454), MoodGlyphKind.Waves, Color.White),
    DsMood("sleep", "Sleep", Color(0xFF7854F2), Color(0xFF473B86), MoodGlyphKind.Moon, Color.White),
)

@Composable
internal fun MoodGlyph(
    kind: MoodGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun p(x: Float, y: Float) = Offset(x * w, y * h)
        val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            MoodGlyphKind.Bolt -> {
                val path = Path().apply {
                    moveTo(0.58f * w, 0.10f * h)
                    lineTo(0.24f * w, 0.53f * h)
                    lineTo(0.48f * w, 0.53f * h)
                    lineTo(0.36f * w, 0.90f * h)
                    lineTo(0.74f * w, 0.46f * h)
                    lineTo(0.50f * w, 0.46f * h)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
            }
            MoodGlyphKind.Ovals -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(0.33f * w, 0.14f * h),
                    size = Size(0.34f * w, 0.13f * h),
                    style = stroke,
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(0.26f * w, 0.27f * h),
                    size = Size(0.48f * w, 0.16f * h),
                    style = stroke,
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(0.17f * w, 0.49f * h),
                    size = Size(0.66f * w, 0.28f * h),
                    style = stroke,
                )
            }
            MoodGlyphKind.Waves -> {
                for (y in listOf(0.28f, 0.50f, 0.72f)) {
                    val path = Path().apply {
                        moveTo(0.12f * w, y * h)
                        cubicTo(0.28f * w, (y - 0.10f) * h, 0.38f * w, (y + 0.10f) * h, 0.50f * w, y * h)
                        cubicTo(0.62f * w, (y - 0.10f) * h, 0.72f * w, (y + 0.10f) * h, 0.88f * w, y * h)
                    }
                    drawPath(path, color = tint, style = stroke)
                }
            }
            MoodGlyphKind.Focus -> {
                drawCircle(color = tint, radius = 0.30f * w, center = p(0.5f, 0.5f), style = stroke)
                drawCircle(color = tint, radius = 0.12f * w, center = p(0.5f, 0.5f), style = stroke)
                drawLine(tint, p(0.5f, 0.10f), p(0.5f, 0.24f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, p(0.5f, 0.76f), p(0.5f, 0.90f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, p(0.10f, 0.5f), p(0.24f, 0.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, p(0.76f, 0.5f), p(0.90f, 0.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            MoodGlyphKind.Sparkle -> {
                fun star(cx: Float, cy: Float, r: Float) {
                    val path = Path().apply {
                        moveTo(cx * w, (cy - r) * h)
                        lineTo((cx + r * 0.32f) * w, (cy - r * 0.32f) * h)
                        lineTo((cx + r) * w, cy * h)
                        lineTo((cx + r * 0.32f) * w, (cy + r * 0.32f) * h)
                        lineTo(cx * w, (cy + r) * h)
                        lineTo((cx - r * 0.32f) * w, (cy + r * 0.32f) * h)
                        lineTo((cx - r) * w, cy * h)
                        lineTo((cx - r * 0.32f) * w, (cy - r * 0.32f) * h)
                        close()
                    }
                    drawPath(path, color = tint, style = stroke)
                }
                star(0.42f, 0.40f, 0.24f)
                star(0.68f, 0.66f, 0.12f)
            }
            MoodGlyphKind.Moon -> {
                val path = Path().apply {
                    moveTo(0.64f * w, 0.14f * h)
                    cubicTo(0.34f * w, 0.24f * h, 0.22f * w, 0.66f * h, 0.56f * w, 0.86f * h)
                    cubicTo(0.38f * w, 0.64f * h, 0.40f * w, 0.34f * h, 0.64f * w, 0.14f * h)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
            }
        }
    }
}

@Composable
internal fun MoodShelfCard(mood: DsMood, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(mood.bright, mood.dark))),
            contentAlignment = Alignment.Center,
        ) {
            MoodGlyph(
                kind = mood.glyph,
                tint = mood.glyphTint,
                modifier = Modifier.size(94.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = mood.label,
            style = DsTitleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
internal fun MoodExploreCard(
    mood: DsMood,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    0f to mood.bright,
                    0.28f to mood.bright,
                    0.29f to mood.dark,
                    1f to mood.dark,
                ),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(
            text = mood.label,
            style = DsTitleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun MoodGrid(
    moods: List<DsMood>,
    onMoodClick: (DsMood) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        moods.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { mood ->
                    MoodExploreCard(
                        mood = mood,
                        onClick = { onMoodClick(mood) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun DsShelfTrackCard(
    track: IosTrack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        DsArtwork(track = track, size = 150.dp, radius = 12.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = track.title,
            style = DsTitleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            style = DsBodyMedium,
            color = DsOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

internal fun trackSubtitle(track: IosTrack): String =
    if (track.album.isBlank() || track.album == "Local library") track.artist
    else "${track.artist} · ${track.album}"

@Composable
internal fun DsTrackRow(
    track: IosTrack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artSize: Dp = 48.dp,
    artRadius: Dp = 7.dp,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 7.dp,
    titleStyle: TextStyle = DsTitleMedium,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DsArtwork(track = track, size = artSize, radius = artRadius)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = trackSubtitle(track),
                style = DsBodyMedium,
                color = DsOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
internal fun DsMiniPlayer(
    track: IosTrack,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 19.dp)
            .padding(bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(fill = DsGlassFillSoft)
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DsArtwork(track = track, size = 40.dp, radius = 8.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = DsTitleMedium,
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
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) DuskIcons.PlayerPause else DuskIcons.PlayerPlay,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = DuskIcons.PlayerNext,
                    contentDescription = "Next track",
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { scaleY = 0.85f },
                )
            }
        }
    }
}

internal data class DsTab(val label: String, val icon: ImageVector)

internal val DsTabs = listOf(
    DsTab("Home", DuskIcons.Home),
    DsTab("Explore", DuskIcons.TabExplore),
    DsTab("Radio", DuskIcons.TabRadio),
    DsTab("Library", DuskIcons.TabLibrary),
    DsTab("Search", DuskIcons.TabSearch),
)

@Composable
internal fun DsGlassNavBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 19.dp)
            .padding(bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(fill = DsGlassFill)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DsTabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val tint = if (selected) Color.White else Color.White.copy(alpha = 0.65f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (selected) Color.White.copy(alpha = 0.17f) else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(vertical = 6.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(27.dp),
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = tab.label,
                        style = DsTabLabel,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DsScrubber(
    positionSec: Double,
    durationSec: Double,
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxSec = max(durationSec, 0.001)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = (dragFraction ?: (positionSec / maxSec).toFloat()).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(maxSec) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(f * maxSec)
                }
            }
            .pointerInput(maxSec) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val f = dragFraction ?: 0f
                        dragFraction = null
                        onSeek(f * maxSec)
                    },
                    onDragCancel = { dragFraction = null },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackHeight = if (dragFraction != null) 7.dp.toPx() else 5.dp.toPx()
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = corner,
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.95f),
                    topLeft = Offset(0f, cy - trackHeight / 2f),
                    size = Size(size.width * fraction, trackHeight),
                    cornerRadius = corner,
                )
            }
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(size.width * fraction, cy),
            )
        }
    }
}

@Composable
internal fun DsDivider(modifier: Modifier = Modifier, startPadding: Dp = 0.dp) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding)
            .height(0.5.dp)
            .background(Color.White.copy(alpha = 0.09f)),
    )
}

@Composable
internal fun DsEmptyPrompt(
    title: String,
    body: String,
    buttonText: String,
    onButton: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = DsTitleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = DsBodyMedium,
            color = DsOnSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        DsPillButton(text = buttonText, onClick = onButton)
    }
}
