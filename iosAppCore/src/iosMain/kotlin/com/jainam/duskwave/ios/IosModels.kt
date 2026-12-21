package com.jainam.duskwave.ios

import androidx.compose.ui.graphics.ImageBitmap

internal data class IosTrack(
    val id: String,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Double,
    val artwork: ImageBitmap? = null,
    val artworkUrl: String? = null,
    val videoId: String? = null,
    val source: String = "local",
) {
    val isRemote: Boolean get() = source != "local" || videoId != null
    val subtitle: String
        get() = listOf(artist, album)
            .filter { it.isNotBlank() && it != "Unknown artist" && it != "Local library" }
            .joinToString(" • ")
            .ifBlank { artist.ifBlank { if (isRemote) "JioSaavn" else "Local file" } }
}

internal enum class RepeatMode { OFF, ALL, ONE }

internal fun formatTime(seconds: Double): String {
    if (!seconds.isFinite() || seconds <= 0.0) return "0:00"
    val total = seconds.toInt()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    else "$m:${s.toString().padStart(2, '0')}"
}
