package com.jainam.duskwave.ios

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import org.jetbrains.skia.Image as SkiaImage
import platform.Foundation.*
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Online music catalogue for the iOS app, backed by the public JioSaavn
 * catalogue endpoints that the Android app also uses. Results carry a direct
 * 320/96 kbps AAC stream URL so AVPlayer can start playback immediately and
 * keep advancing through the queue without another network round-trip.
 */
internal object IosCatalog {
    private const val SAAVN_BASE = "https://www.jiosaavn.com/api.php"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

    private val json = Json { isLenient = true }
    private val remoteArtCache = mutableMapOf<String, ImageBitmap>()

    suspend fun searchSongs(query: String): List<IosTrack> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val url = "$SAAVN_BASE?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=android" +
            "&q=${encodeQuery(trimmed)}&p=1&n=25"
        val body = saavnGet(url) ?: return emptyList()
        return parseSaavnItems(body, "results", 25)
    }

    suspend fun trendingSongs(): List<IosTrack> = coroutineScope {
        val queries = listOf("latest hindi songs", "top english songs", "punjabi top songs")
        val jobs = queries.map { q -> async { searchSongs(q).take(10) } }
        jobs.awaitAll().flatten().distinctBy { it.id }.take(24)
    }

    suspend fun moodSongs(title: String): List<IosTrack> = searchSongs(moodQuery(title))

    suspend fun radio(seed: IosTrack): List<IosTrack> {
        val artist = seed.artist.substringBefore(",").trim()
        val queries = mutableListOf<String>()
        if (artist.isNotBlank() && artist != "JioSaavn" && artist != "YouTube Music") {
            queries += "$artist songs"
        }
        if (seed.title.isNotBlank()) queries += "${seed.title} songs"
        for (q in queries) {
            val results = searchSongs(q).filter { it.id != seed.id }.take(12)
            if (results.isNotEmpty()) return results
        }
        return emptyList()
    }

    suspend fun resolveTrack(track: IosTrack): IosTrack? {
        if (track.path.startsWith("http://") || track.path.startsWith("https://")) return track
        val stream = resolveStream(track.videoId ?: track.id) ?: return null
        return track.copy(path = stream)
    }

    suspend fun resolveStream(songId: String): String? {
        val id = songId.substringAfterLast(':').trim()
        if (id.isBlank()) return null
        val url = "$SAAVN_BASE?__call=song.getDetails&_format=json&_marker=0&api_version=4&ctx=android" +
            "&pids=${encodeQuery(id)}"
        val body = saavnGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return null
        val song = (root[id] as? JsonObject)
            ?: root.items("songs").firstOrNull()
            ?: (root.values.firstOrNull { it is JsonObject } as? JsonObject)
            ?: return null
        val more = song.obj("more_info")
        return saavnStreamUrl(more.str("encrypted_media_url"), more.bool("320kbps"))
    }

    suspend fun loadRemoteArtwork(url: String?): ImageBitmap? {
        if (url.isNullOrBlank()) return null
        remoteArtCache[url]?.let { return it }
        val bytes = httpGetBytes(url) ?: return null
        if (bytes.isEmpty()) return null
        val bitmap = runCatching { SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull() ?: return null
        remoteArtCache[url] = bitmap
        return bitmap
    }

    // ------------------------------------------------------------------
    // JioSaavn response parsing
    // ------------------------------------------------------------------

    private fun parseSaavnItems(body: String, key: String, limit: Int): List<IosTrack> {
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return emptyList()
        return root.items(key)
            .mapNotNull { parseSaavnItem(it) }
            .distinctBy { it.id }
            .take(limit)
    }

    private fun parseSaavnItem(item: JsonObject): IosTrack? {
        val id = item.str("id")
        if (id.isBlank()) return null
        val title = decodeHtmlEntities(item.str("title"))
        if (title.isBlank()) return null
        val more = item.obj("more_info")
        val artist = saavnArtists(more)
        val album = decodeHtmlEntities(more.str("album")).ifBlank { "JioSaavn" }
        val duration = more.str("duration").toDoubleOrNull() ?: 0.0
        val image = saavnArtworkUrl(decodeHtmlEntities(item.str("image")).ifBlank { more.str("image") })
        val encrypted = more.str("encrypted_media_url").ifBlank { more.str("encrypted_media_path") }
        val stream = saavnStreamUrl(encrypted, more.bool("320kbps"))
        return IosTrack(
            id = "saavn:$id",
            path = stream ?: "remote:saavn:$id",
            title = title,
            artist = artist,
            album = album,
            durationSec = duration,
            artwork = null,
            artworkUrl = image.takeIf { it.isNotBlank() },
            videoId = id,
            source = "saavn",
        )
    }

    private fun saavnArtists(more: JsonObject?): String {
        val artistMap = more.obj("artistMap")
        val names = mutableListOf<String>()
        for (key in listOf("primary_artists", "featured_artists")) {
            for (artist in artistMap.items(key)) {
                val name = decodeHtmlEntities(artist.str("name"))
                if (name.isNotBlank() && name !in names) names += name
            }
        }
        if (names.isNotEmpty()) return names.take(2).joinToString(", ")
        val music = decodeHtmlEntities(more.str("music"))
        if (music.isNotBlank()) return music
        return "JioSaavn"
    }

    private fun saavnArtworkUrl(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace("-150x150.", "-500x500.")
            .replace("-50x50.", "-500x500.")
            .replace("150x150.", "500x500.")
    }

    private fun saavnStreamUrl(encryptedUrl: String, supports320: Boolean): String? {
        if (encryptedUrl.isBlank()) return null
        val decrypted = runCatching { SaavnDes.decrypt(encryptedUrl) }.getOrNull()?.trim().orEmpty()
        if (decrypted.isBlank() || !decrypted.startsWith("http")) return null
        val rendition = renditionRegex.find(decrypted) ?: return decrypted
        if (!supports320) return decrypted
        val extension = rendition.groupValues[2]
        return decrypted.replaceRange(rendition.range, "_320.$extension")
    }

    private val renditionRegex = Regex("_(48|96|160|320)\\.(mp4|aac|mp3)(?=[?#]|$)", RegexOption.IGNORE_CASE)

    private fun moodQuery(title: String): String = when (title.trim().lowercase()) {
        "energy", "energize" -> "energetic songs"
        "relax" -> "relaxing songs"
        "feeling blue", "sad" -> "sad songs"
        "focus" -> "focus instrumental music"
        "party" -> "party songs"
        "sleep" -> "sleep music"
        "chill" -> "chill songs"
        "commute" -> "road trip songs"
        "feel good" -> "feel good songs"
        "gaming" -> "gaming music"
        "romance" -> "romantic songs"
        else -> "$title songs"
    }

    // ------------------------------------------------------------------
    // HTTP
    // ------------------------------------------------------------------

    private suspend fun saavnGet(url: String): String? = httpGet(
        url,
        mapOf(
            "Accept" to "application/json",
            "Accept-Language" to "en-IN,en;q=0.9",
            "Cookie" to "explicit_content=1",
        ),
    )

    private suspend fun httpGet(url: String, headers: Map<String, String> = emptyMap()): String? {
        val bytes = httpGetBytes(url, headers) ?: return null
        return bytes.decodeToString()
    }

    private suspend fun httpGetBytes(url: String, headers: Map<String, String> = emptyMap()): ByteArray? =
        suspendCoroutine { cont ->
            val nsUrl = NSURL.URLWithString(url)
            if (nsUrl == null) {
                cont.resume(null)
                return@suspendCoroutine
            }
            val request = NSMutableURLRequest(uRL = nsUrl)
            request.timeoutInterval = 15.0
            request.HTTPMethod = "GET"
            request.setValue(USER_AGENT, forHTTPHeaderField = "User-Agent")
            for ((key, value) in headers) {
                request.setValue(value, forHTTPHeaderField = key)
            }
            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, _, error ->
                if (error != null || data == null) {
                    cont.resume(null)
                } else {
                    cont.resume(data.toByteArrayCompat())
                }
            }
            task.resume()
        }

    @OptIn(ExperimentalForeignApi::class)
    private fun NSData.toByteArrayCompat(): ByteArray {
        val size = length.toInt()
        if (size <= 0) return ByteArray(0)
        val out = ByteArray(size)
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length)
        }
        return out
    }

    private fun encodeQuery(value: String): String {
        val bytes = value.encodeToByteArray()
        val sb = StringBuilder()
        for (b in bytes) {
            val v = b.toInt() and 0xff
            val c = v.toChar()
            if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
                sb.append(c)
            } else {
                sb.append('%')
                sb.append("0123456789ABCDEF"[v shr 4])
                sb.append("0123456789ABCDEF"[v and 0x0f])
            }
        }
        return sb.toString()
    }
}

// ---------------------------------------------------------------------------
// JSON helpers
// ---------------------------------------------------------------------------

private fun JsonObject?.str(key: String): String =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

private fun JsonObject?.bool(key: String): Boolean {
    val primitive = this?.get(key) as? JsonPrimitive ?: return false
    return primitive.booleanOrNull ?: primitive.contentOrNull.equals("true", ignoreCase = true)
}

private fun JsonObject?.obj(key: String): JsonObject? = this?.get(key) as? JsonObject

private fun JsonObject?.items(key: String): List<JsonObject> =
    (this?.get(key) as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()

// ---------------------------------------------------------------------------
// HTML entity decoding for JioSaavn titles / album names
// ---------------------------------------------------------------------------

private val htmlEntityRegex = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);")

private fun decodeHtmlEntities(input: String): String {
    if (!input.contains('&')) return input
    return htmlEntityRegex.replace(input) { match ->
        val entity = match.groupValues[1]
        when {
            entity.startsWith("#x", ignoreCase = true) ->
                entity.substring(2).toIntOrNull(16)?.let(::codePointToString) ?: match.value
            entity.startsWith("#") ->
                entity.substring(1).toIntOrNull()?.let(::codePointToString) ?: match.value
            else -> when (entity.lowercase()) {
                "quot" -> "\""
                "amp" -> "&"
                "apos" -> "'"
                "lt" -> "<"
                "gt" -> ">"
                "nbsp" -> " "
                else -> match.value
            }
        }
    }
}

private fun codePointToString(codePoint: Int): String = when {
    codePoint < 0 || codePoint > 0x10FFFF -> ""
    codePoint <= 0xFFFF -> codePoint.toChar().toString()
    else -> {
        val v = codePoint - 0x10000
        "${(0xD800 + (v shr 10)).toChar()}${(0xDC00 + (v and 0x3FF)).toChar()}"
    }
}

// ---------------------------------------------------------------------------
// JioSaavn stream URL decryption (DES/ECB/PKCS5Padding, key "38346591")
// ---------------------------------------------------------------------------

private object SaavnDes {
    private val IP = intArrayOf(
        58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4,
        62, 54, 46, 38, 30, 22, 14, 6, 64, 56, 48, 40, 32, 24, 16, 8,
        57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3,
        61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7,
    )
    private val FP = intArrayOf(
        40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31,
        38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29,
        36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
        34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25,
    )
    private val E = intArrayOf(
        32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 9, 8, 9, 10, 11, 12, 13, 12, 13, 14, 15, 16, 17,
        16, 17, 18, 19, 20, 21, 20, 21, 22, 23, 24, 25, 24, 25, 26, 27, 28, 29, 28, 29, 30, 31, 32, 1,
    )
    private val P = intArrayOf(
        16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
        2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25,
    )
    private val PC1 = intArrayOf(
        57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18, 10, 2, 59, 51, 43, 35, 27, 19, 11, 3,
        60, 52, 44, 36, 63, 55, 47, 39, 31, 23, 15, 7, 62, 54, 46, 38, 30, 22, 14, 6,
        61, 53, 45, 37, 29, 21, 13, 5, 28, 20, 12, 4,
    )
    private val PC2 = intArrayOf(
        14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10, 23, 19, 12, 4, 26, 8, 16, 7, 27, 20, 13, 2,
        41, 52, 31, 37, 47, 55, 30, 40, 51, 45, 33, 48, 44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32,
    )
    private val SHIFTS = intArrayOf(1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
    private val SBOX = arrayOf(
        intArrayOf(
            14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
            0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
            4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
            15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13,
        ),
        intArrayOf(
            15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
            3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
            0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
            13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9,
        ),
        intArrayOf(
            10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
            13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
            13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
            1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12,
        ),
        intArrayOf(
            7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
            13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
            10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
            3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14,
        ),
        intArrayOf(
            2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
            14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
            4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
            11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3,
        ),
        intArrayOf(
            12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
            10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
            9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
            4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13,
        ),
        intArrayOf(
            4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
            13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
            1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
            6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12,
        ),
        intArrayOf(
            13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
            1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
            7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
            2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11,
        ),
    )

    fun decrypt(encryptedBase64: String): String {
        val cipher = base64Decode(encryptedBase64)
        if (cipher.isEmpty() || cipher.size % 8 != 0) return ""
        val keys = subkeys("38346591".encodeToByteArray())
        val plain = ByteArray(cipher.size)
        var offset = 0
        while (offset < cipher.size) {
            val block = cipher.copyOfRange(offset, offset + 8)
            desDecryptBlock(block, keys).copyInto(plain, offset)
            offset += 8
        }
        val pad = plain.last().toInt() and 0xff
        val end = if (pad in 1..8 && pad <= plain.size) plain.size - pad else plain.size
        return plain.decodeToString(0, end)
    }

    private fun subkeys(key: ByteArray): Array<IntArray> {
        val permuted = permute(toBits(key), PC1)
        var c = permuted.copyOfRange(0, 28)
        var d = permuted.copyOfRange(28, 56)
        val keys = Array(16) { IntArray(48) }
        for (round in 0 until 16) {
            val shift = SHIFTS[round]
            c = shiftLeft(c, shift)
            d = shiftLeft(d, shift)
            keys[round] = permute(c + d, PC2)
        }
        return keys
    }

    private fun shiftLeft(bits: IntArray, amount: Int): IntArray {
        val out = IntArray(bits.size)
        for (i in bits.indices) out[i] = bits[(i + amount) % bits.size]
        return out
    }

    private fun feistel(right: IntArray, key: IntArray): IntArray {
        val expanded = permute(right, E)
        val mixed = IntArray(48) { expanded[it] xor key[it] }
        val substituted = IntArray(32)
        for (box in 0 until 8) {
            val o = box * 6
            val row = (mixed[o] shl 1) or mixed[o + 5]
            val col = (mixed[o + 1] shl 3) or (mixed[o + 2] shl 2) or (mixed[o + 3] shl 1) or mixed[o + 4]
            val value = SBOX[box][row * 16 + col]
            substituted[box * 4] = (value ushr 3) and 1
            substituted[box * 4 + 1] = (value ushr 2) and 1
            substituted[box * 4 + 2] = (value ushr 1) and 1
            substituted[box * 4 + 3] = value and 1
        }
        return permute(substituted, P)
    }

    private fun desDecryptBlock(block: ByteArray, keys: Array<IntArray>): ByteArray {
        val bits = permute(toBits(block), IP)
        var left = bits.copyOfRange(0, 32)
        var right = bits.copyOfRange(32, 64)
        for (round in 15 downTo 0) {
            val f = feistel(right, keys[round])
            val newRight = IntArray(32) { left[it] xor f[it] }
            left = right
            right = newRight
        }
        return fromBits(permute(right + left, FP))
    }

    private fun permute(bits: IntArray, table: IntArray): IntArray {
        val out = IntArray(table.size)
        for (i in table.indices) out[i] = bits[table[i] - 1]
        return out
    }

    private fun toBits(bytes: ByteArray): IntArray {
        val bits = IntArray(bytes.size * 8)
        var k = 0
        for (byte in bytes) {
            val value = byte.toInt() and 0xff
            for (shift in 7 downTo 0) bits[k++] = (value ushr shift) and 1
        }
        return bits
    }

    private fun fromBits(bits: IntArray): ByteArray {
        val out = ByteArray(bits.size / 8)
        for (i in out.indices) {
            var value = 0
            for (j in 0 until 8) value = (value shl 1) or bits[i * 8 + j]
            out[i] = value.toByte()
        }
        return out
    }

    private fun base64Decode(input: String): ByteArray {
        val out = ByteArray(input.length * 3 / 4 + 3)
        var buffer = 0
        var bits = 0
        var count = 0
        for (ch in input) {
            if (ch == '=') break
            val value = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '+' -> 62
                '/' -> 63
                else -> -1
            }
            if (value < 0) continue
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out[count++] = ((buffer ushr bits) and 0xff).toByte()
            }
        }
        return out.copyOf(count)
    }
}
