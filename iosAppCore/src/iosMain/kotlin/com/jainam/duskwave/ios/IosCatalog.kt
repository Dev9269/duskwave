package com.jainam.duskwave.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSThread
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

internal object IosCatalog {
    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.reallyaweso.me",
        "https://api.piped.private.coffee",
        "https://pipedapi.darkness.services",
    )

    suspend fun searchSongs(query: String): List<IosTrack> {
        val q = encode(query)
        for (base in pipedInstances) {
            val url = "$base/search?q=$q&filter=music_songs"
            val body = httpGet(url) ?: continue
            val items = parsePipedSearch(body)
            if (items.isNotEmpty()) return items
        }
        // fallback: general search
        for (base in pipedInstances) {
            val url = "$base/search?q=$q&filter=videos"
            val body = httpGet(url) ?: continue
            val items = parsePipedSearch(body)
            if (items.isNotEmpty()) return items
        }
        return emptyList()
    }

    suspend fun trendingSongs(): List<IosTrack> {
        for (base in pipedInstances) {
            val body = httpGet("$base/trending?region=US") ?: continue
            val items = parsePipedSearch(body)
            if (items.isNotEmpty()) return items.take(20)
        }
        return emptyList()
    }

    suspend fun resolveStream(videoId: String): String? {
        for (base in pipedInstances) {
            val body = httpGet("$base/streams/$videoId") ?: continue
            val url = parseBestAudioUrl(body)
            if (!url.isNullOrBlank()) return url
        }
        return null
    }

    suspend fun radio(videoId: String): List<IosTrack> {
        // Use Piped streams related/next for simple radio seeds.
        for (base in pipedInstances) {
            val body = httpGet("$base/streams/$videoId") ?: continue
            val related = parsePipedRelated(body)
            if (related.isNotEmpty()) return related
        }
        // Fallback: search by title-like seed is handled by caller.
        return emptyList()
    }

    private fun parsePipedSearch(json: String): List<IosTrack> {
        val items = mutableListOf<IosTrack>()
        // Split by object boundaries roughly.
        val objRegex = Regex("""\{[^{}]*"url"\s*:\s*"/watch\?v=[^{}]*\}""")
        for (m in objRegex.findAll(json)) {
            val o = m.value
            val videoId = jsonString(o, "url")?.substringAfter("v=")?.substringBefore("&") ?: continue
            if (videoId.isBlank()) continue
            val title = jsonString(o, "title") ?: continue
            val uploader = jsonString(o, "uploaderName") ?: jsonString(o, "uploader") ?: "YouTube Music"
            val duration = jsonLong(o, "duration")
            val thumb = jsonString(o, "thumbnail") ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            items += IosTrack(
                id = "yt:$videoId",
                path = "remote:$videoId",
                title = title,
                artist = cleanArtist(uploader),
                album = "YouTube Music",
                durationSec = duration?.toDouble() ?: 0.0,
                artwork = null,
                artworkUrl = thumb,
                videoId = videoId,
            )
            if (items.size >= 25) break
        }
        return items.distinctBy { it.videoId }
    }

    private fun parsePipedRelated(json: String): List<IosTrack> {
        // relatedStreams is an array; extract objects inside it.
        val relatedBlock = Regex(""""relatedStreams"\s*:\s*\[(.*?)]\s*,\s*"""", RegexOption.DOT_MATCHES_ALL)
            .find(json)?.groupValues?.getOrNull(1) ?: json
        return parsePipedSearch(relatedBlock)
    }

    private fun parseBestAudioUrl(json: String): String? {
        // audioStreams array entries contain url, mimeType, bitrate, quality
        val audioBlock = Regex(""""audioStreams"\s*:\s*\[(.*?)]""", RegexOption.DOT_MATCHES_ALL)
            .find(json)?.groupValues?.getOrNull(1) ?: return null
        val objRegex = Regex("""\{[^{}]*"url"\s*:\s*"https?://[^{}]*\}""")
        var bestUrl: String? = null
        var bestBitrate = -1L
        for (m in objRegex.findAll(audioBlock)) {
            val o = m.value
            val url = jsonString(o, "url") ?: continue
            val mime = jsonString(o, "mimeType") ?: ""
            val bitrate = jsonLong(o, "bitrate") ?: 0L
            // Prefer m4a/aac for AVPlayer compatibility.
            val score = (if (mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac")) 1000000L else 0L) + bitrate
            val bestScore = (if ((bestUrl ?: "").contains("mp4")) 1000000L else 0L) + bestBitrate
            if (bestUrl == null || score > bestScore) {
                bestUrl = url
                bestBitrate = bitrate
            }
        }
        return bestUrl
    }

    private fun cleanArtist(name: String): String {
        return name.removeSuffix(" - Topic").trim().ifBlank { "YouTube Music" }
    }

    private fun jsonString(obj: String, key: String): String? {
        val r = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""")
        val raw = r.find(obj)?.groupValues?.getOrNull(1) ?: return null
        return raw
            .replace("\\\"", "\"")
            .replace("\\/", "/")
            .replace("\\n", " ")
            .replace("\\r", " ")
            .replace("\\t", " ")
            .replace("\\\\", "\\")
            .trim()
    }

    private fun jsonLong(obj: String, key: String): Long? {
        val r = Regex(""""$key"\s*:\s*(-?\d+)""")
        return r.find(obj)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    private fun encode(value: String): String {
        val allowed = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_.~ ".toSet()
        val bytes = value.encodeToByteArray()
        val sb = StringBuilder()
        for (b in bytes) {
            val c = b.toInt().toChar()
            if (c in allowed) {
                sb.append(if (c == ' ') "%20" else c.toString())
            } else {
                val v = b.toInt() and 0xff
                sb.append('%')
                sb.append("0123456789ABCDEF"[v shr 4])
                sb.append("0123456789ABCDEF"[v and 0x0f])
            }
        }
        return sb.toString()
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun httpGet(url: String): String? = suspendCoroutine { cont ->
        val nsUrl = NSURL.URLWithString(url)
        if (nsUrl == null) {
            cont.resume(null)
            return@suspendCoroutine
        }
        val request = NSMutableURLRequest(uRL = nsUrl)
        request.setHTTPMethod("GET")
        request.setValue("application/json", forHTTPHeaderField = "Accept")
        request.setValue("Duskwave-iOS/1.0", forHTTPHeaderField = "User-Agent")
        request.timeoutInterval = 15.0
        val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, _, error ->
            if (error != null || data == null) {
                cont.resume(null)
            } else {
                cont.resume(data.toUtf8String())
            }
        }
        task.resume()
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun NSData.toUtf8String(): String {
        val len = length.toInt()
        if (len <= 0) return ""
        val bytes = ByteArray(len)
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes(), length)
        }
        return bytes.decodeToString()
    }
}
