package com.jainam.duskwave.ios

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.AVFoundation.AVMetadataCommonKeyAlbumName
import platform.AVFoundation.AVMetadataCommonKeyArtist
import platform.AVFoundation.AVMetadataCommonKeyArtwork
import platform.AVFoundation.AVMetadataCommonKeyTitle
import platform.AVFoundation.AVMetadataItem
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.commonKey
import platform.AVFoundation.commonMetadata
import platform.AVFoundation.duration
import platform.AVFoundation.stringValue
import platform.AVFoundation.value
import platform.CoreMedia.CMTimeGetSeconds
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSURL
import platform.Foundation.lastPathComponent
import platform.Foundation.NSNumber

private const val FAVORITES_KEY = "duskwave.ios.favorites"

@OptIn(ExperimentalForeignApi::class)
internal fun documentsMusicDir(): String {
    val fm = NSFileManager.defaultManager
    val docs = fm.URLsForDirectory(NSDocumentDirectory, inDomains = NSUserDomainMask)
        .firstOrNull() as? NSURL
    val base = docs?.path ?: fm.currentDirectoryPath
    val music = "$base/DuskwaveMusic"
    if (!fm.fileExistsAtPath(music)) {
        fm.createDirectoryAtPath(
            path = music,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
    }
    return music
}

private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "aif", "aiff", "flac", "caf", "mp4")

@OptIn(ExperimentalForeignApi::class)
internal fun scanLibrary(): List<IosTrack> {
    val fm = NSFileManager.defaultManager
    val dir = documentsMusicDir()
    val files = (fm.contentsOfDirectoryAtPath(dir, error = null) ?: emptyList<Any?>())
        .mapNotNull { it as? String }
        .filter { name -> name.substringAfterLast('.', "").lowercase() in audioExtensions }
        .sortedBy { it.lowercase() }

    return files.map { name ->
        val path = "$dir/$name"
        readTrack(path)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun readTrack(path: String): IosTrack {
    val fallbackTitle = path.substringAfterLast('/')
        .substringBeforeLast('.')
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
        .ifBlank { "Untitled" }

    val asset = AVURLAsset(uRL = NSURL.fileURLWithPath(path), options = null)
    val metadata = asset.commonMetadata.filterIsInstance<AVMetadataItem>()
    fun meta(key: String): String? = metadata
        .firstOrNull { it.commonKey == key }
        ?.stringValue
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

    val duration = CMTimeGetSeconds(asset.duration).let { if (it.isFinite() && it > 0) it else 0.0 }
    return IosTrack(
        id = path,
        path = path,
        title = meta(AVMetadataCommonKeyTitle) ?: fallbackTitle,
        artist = meta(AVMetadataCommonKeyArtist) ?: "Unknown artist",
        album = meta(AVMetadataCommonKeyAlbumName) ?: "Local library",
        durationSec = duration,
    )
}

@OptIn(ExperimentalForeignApi::class)
internal fun loadArtwork(path: String): ImageBitmap? {
    return runCatching {
        val asset = AVURLAsset(uRL = NSURL.fileURLWithPath(path), options = null)
        val item = asset.commonMetadata
            .filterIsInstance<AVMetadataItem>()
            .firstOrNull { it.commonKey == AVMetadataCommonKeyArtwork }
            ?: return null
        val data = item.value as? NSData ?: return null
        val bytes = data.toByteArray()
        if (bytes.isEmpty()) return null
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size <= 0) return ByteArray(0)
    val out = ByteArray(size)
    out.usePinned { pinned ->
        platform.posix.memcpy(pinned.addressOf(0), bytes, length)
    }
    return out
}

internal fun loadFavorites(): Set<String> {
    val stored = NSUserDefaults.standardUserDefaults.stringArrayForKey(FAVORITES_KEY)
        ?: emptyList<Any?>()
    return stored.mapNotNull { it as? String }.toSet()
}

internal fun saveFavorites(favorites: Set<String>) {
    NSUserDefaults.standardUserDefaults.setObject(favorites.toList(), forKey = FAVORITES_KEY)
}
