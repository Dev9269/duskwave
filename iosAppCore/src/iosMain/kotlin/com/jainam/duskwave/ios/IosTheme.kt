package com.jainam.duskwave.ios

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Duskwave Android dark palette, ported from ui/theme/Theme.kt.
internal val DsBackground = Color(0xFF000000)
internal val DsSurface = Color(0xFF0D0D0F)
internal val DsSurfaceVariant = Color(0xFF1C1C1E)
internal val DsOnSurface = Color(0xFFF5F5F7)
internal val DsOnSurfaceVariant = Color(0xFF8E8E93)
internal val DsOutline = Color(0xFF2C2C2E)
internal val DsGlassFill = Color(0xE0141416)
internal val DsGlassFillSoft = Color(0xCC161618)
internal val DsFieldFill = Color(0xFF141416)

// Android type scale. iOS resolves the default family to SF Pro, which is
// what the Android app asks for by name.
internal val DsDisplay = TextStyle(
    fontSize = 34.sp,
    lineHeight = 40.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.5f).sp,
    color = Color.White,
)
internal val DsHeadline = TextStyle(
    fontSize = 28.sp,
    lineHeight = 34.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.4f).sp,
    color = Color.White,
)
internal val DsTitleLarge = TextStyle(
    fontSize = 20.sp,
    lineHeight = 26.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.2f).sp,
    color = Color.White,
)
internal val DsTitleMedium = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.05.sp,
    color = Color.White,
)
internal val DsBodyLarge = TextStyle(
    fontSize = 16.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.2.sp,
    color = Color.White,
)
internal val DsBodyMedium = TextStyle(
    fontSize = 14.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.3.sp,
    color = Color.White,
)
internal val DsLabelMedium = TextStyle(
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.25.sp,
    color = Color.White,
)
internal val DsLabelSmall = TextStyle(
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.3.sp,
    color = Color.White,
)
internal val DsTabLabel = TextStyle(
    fontSize = 10.sp,
    lineHeight = 12.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.5.sp,
    color = Color.White,
)

internal val DsPillShape = RoundedCornerShape(percent = 50)

internal fun Modifier.glassSurface(
    shape: Shape = DsPillShape,
    fill: Color = DsGlassFill,
    elevation: Dp = 18.dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = Color.Black,
        spotColor = Color.Black,
    )
    .clip(shape)
    .background(fill, shape)
    .border(0.5.dp, Color.White.copy(alpha = 0.16f), shape)

internal object ArtworkCache {
    private val loaded = mutableMapOf<String, ImageBitmap?>()

    fun peek(path: String): ImageBitmap? = loaded[path]

    fun get(path: String): ImageBitmap? {
        if (loaded.containsKey(path)) return loaded[path]
        val bitmap = loadArtwork(path)
        loaded[path] = bitmap
        return bitmap
    }
}

private val artworkPalettes = listOf(
    listOf(Color(0xFF3B2A1E), Color(0xFF151416)),
    listOf(Color(0xFF1E2B3C), Color(0xFF121316)),
    listOf(Color(0xFF34213B), Color(0xFF151316)),
    listOf(Color(0xFF1E3329), Color(0xFF111416)),
    listOf(Color(0xFF3D2420), Color(0xFF161314)),
)

@Composable
internal fun DsArtwork(
    track: IosTrack,
    size: Dp,
    radius: Dp,
    modifier: Modifier = Modifier,
    iconFraction: Float = 0.30f,
) {
    val artKey = track.artworkUrl ?: track.path
    val bitmap by produceState<ImageBitmap?>(
        initialValue = track.artwork ?: ArtworkCache.peek(track.path),
        key1 = artKey,
    ) {
        if (value == null) {
            value = if (track.artworkUrl != null) {
                IosCatalog.loadRemoteArtwork(track.artworkUrl)
            } else {
                ArtworkCache.get(track.path)
            }
        }
    }
    val shape = RoundedCornerShape(radius)
    val palette = artworkPalettes[(track.title.hashCode() and 0x7fffffff) % artworkPalettes.size]
    val iconSize = (size.value * iconFraction).coerceIn(14f, 96f).dp
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(palette))
            .border(0.5.dp, Color.White.copy(alpha = 0.07f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(
                imageVector = DuskIcons.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.58f),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
internal fun DsProfileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(0xFF131315))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = "Profile",
            tint = Color(0xFFA8A8AD),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun DsPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(DsPillShape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = Color.Black,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.sp,
        )
    }
}

@Composable
internal fun DsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onShowAll: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DsOnSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DsOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onShowAll != null) {
            Text(
                text = "Show all",
                style = MaterialTheme.typography.titleSmall,
                color = DsOnSurface,
                modifier = Modifier
                    .clickable(onClick = onShowAll)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}
