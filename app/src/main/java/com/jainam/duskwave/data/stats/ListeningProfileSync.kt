package com.jainam.duskwave.data.stats

import android.content.Context
import android.content.SharedPreferences
import com.jainam.duskwave.BuildConfig
import com.jainam.duskwave.R
import com.jainam.duskwave.data.DebugLog
import com.jainam.duskwave.data.Http
import com.jainam.duskwave.data.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Year
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * The opt-in server copy of the listening profile.
 *
 * Replay itself is still computed and kept on the device. When the listener
 * turns **Sync listening profile** on, this sends one small aggregate card to
 * the Duskwave server (`POST /api/listening/profile`): a random install id,
 * the name they chose, milliseconds listened this calendar year and all time,
 * and the names of their top artist and song. No play history, account, email
 * or advertising id is ever sent.
 *
 * Off by default. Turning it off calls `DELETE /api/listening/profile/{id}` so
 * the stored card is removed with the permission; if the device is offline the
 * delete is remembered and retried on the next app start.
 */
object ListeningProfileSync {

    private const val PREFS = "duskwave_listening_profile"
    private const val KEY_INSTALL_ID = "install_id"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"
    private const val KEY_LAST_PAYLOAD = "last_payload"
    private const val KEY_PENDING_DELETE = "pending_delete"
    private const val TAG = "ListeningProfileSync"

    /** Minimum gap between automatic uploads; name changes and turning sync on send immediately. */
    private const val SYNC_INTERVAL_MS = 6 * 60 * 60 * 1000L
    private const val TIMEOUT_SEC = 15L
    private const val MAX_NAME = 40
    private const val MAX_TEXT = 120

    private val JSON = "application/json".toMediaType()
    private val mutex = Mutex()

    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var fallbackName: String = "Duskwave listener"

    /** Call once from Application.onCreate after [AppSettings.init]. */
    fun init(context: Context) {
        val app = context.applicationContext
        prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fallbackName = app.getString(R.string.default_replay_holder)
    }

    /**
     * Uploads the current aggregate card if syncing is on and due (or [force]
     * is true, which name edits and the toggle use). Safe to call from any
     * thread and as often as the Replay page opens; the work runs on IO and a
     * successful upload is throttled to once every [SYNC_INTERVAL_MS].
     */
    suspend fun syncIfEnabled(force: Boolean = false) {
        val store = prefs ?: return
        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (!AppSettings.listeningProfileSync.value) {
                    if (store.getBoolean(KEY_PENDING_DELETE, false)) flushDeleteLocked(store)
                    return@withContext
                }
                val base = serverBase() ?: return@withContext
                val now = System.currentTimeMillis()
                val last = store.getLong(KEY_LAST_SYNC_MS, 0L)
                if (!force && last > 0L && now - last in 0 until SYNC_INTERVAL_MS) return@withContext

                val year = Year.now().value
                val thisYear = ListeningStats.summary(ReplayPeriod.THIS_YEAR)
                val allTime = ListeningStats.summary(ReplayPeriod.ALL_TIME)
                val name = (AppSettings.listenerName.value.trim().ifBlank { fallbackName })
                    .take(MAX_NAME)
                val topArtist = (thisYear.artists.firstOrNull()?.title
                    ?: allTime.artists.firstOrNull()?.title).orEmpty().take(MAX_TEXT)
                val topSong = (thisYear.songs.firstOrNull()?.song?.title
                    ?: allTime.songs.firstOrNull()?.song?.title).orEmpty().take(MAX_TEXT)
                val id = installId(store)
                val payload = buildJsonObject {
                    put("id", id)
                    put("name", name)
                    put("year", year)
                    put("yearMs", clampMs(thisYear.totalMs))
                    put("allTimeMs", clampMs(allTime.totalMs))
                    put("topArtist", topArtist)
                    put("topSong", topSong)
                }.toString()

                if (!force && payload == store.getString(KEY_LAST_PAYLOAD, null)) {
                    store.edit().putLong(KEY_LAST_SYNC_MS, now).apply()
                    return@withContext
                }
                val request = Request.Builder()
                    .url("$base/api/listening/profile")
                    .post(payload.toRequestBody(JSON))
                    .build()
                val ok = runCatching {
                    // transportClient carries no ambient WebDAV Basic credential:
                    // the sync server must never receive another service's login.
                    Http.transportClient.newCall(request).also { it.timeout().timeout(TIMEOUT_SEC, TimeUnit.SECONDS) }
                        .execute().use { response ->
                            if (!response.isSuccessful) {
                                DebugLog.w(TAG, "profile sync refused: HTTP ${response.code}")
                            }
                            response.isSuccessful
                        }
                }.onFailure { DebugLog.d(TAG, "profile sync failed: ${it.message}") }.getOrDefault(false)
                if (ok) {
                    store.edit()
                        .putLong(KEY_LAST_SYNC_MS, now)
                        .putString(KEY_LAST_PAYLOAD, payload)
                        .putBoolean(KEY_PENDING_DELETE, false)
                        .apply()
                }
            }
        }
    }

    /**
     * Forgets the server copy for this install's id. Called when the listener
     * turns sync off. If the request cannot be made, the retry flag is stored
     * and [syncIfEnabled] finishes the job on the next app start.
     */
    suspend fun forgetRemote() {
        val store = prefs ?: return
        mutex.withLock {
            withContext(Dispatchers.IO) {
                store.edit().putBoolean(KEY_PENDING_DELETE, true).apply()
                flushDeleteLocked(store)
            }
        }
    }

    private fun flushDeleteLocked(store: SharedPreferences) {
        val base = serverBase() ?: return
        val id = store.getString(KEY_INSTALL_ID, null) ?: run {
            store.edit().putBoolean(KEY_PENDING_DELETE, false).apply()
            return
        }
        val request = Request.Builder()
            .url("$base/api/listening/profile/$id")
            .delete()
            .build()
        val ok = runCatching {
            Http.transportClient.newCall(request).also { it.timeout().timeout(TIMEOUT_SEC, TimeUnit.SECONDS) }
                .execute().use { response ->
                    if (!response.isSuccessful && response.code != 404) {
                        DebugLog.w(TAG, "profile delete refused: HTTP ${response.code}")
                    }
                    response.isSuccessful || response.code == 404
                }
        }.onFailure { DebugLog.d(TAG, "profile delete failed: ${it.message}") }.getOrDefault(false)
        if (ok) {
            // Forget the install id too, so turning sync back on later starts
            // with a fresh id rather than reusing the deleted profile's.
            store.edit()
                .putBoolean(KEY_PENDING_DELETE, false)
                .remove(KEY_INSTALL_ID)
                .remove(KEY_LAST_SYNC_MS)
                .remove(KEY_LAST_PAYLOAD)
                .apply()
        }
    }

    private fun installId(store: SharedPreferences): String {
        store.getString(KEY_INSTALL_ID, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val fresh = UUID.randomUUID().toString()
        store.edit().putString(KEY_INSTALL_ID, fresh).apply()
        return fresh
    }

    /** Official Duskwave server only; requires HTTPS so the card is never sent in the clear. */
    private fun serverBase(): String? {
        val base = BuildConfig.LISTEN_TOGETHER_SERVER.trim().trimEnd('/')
        if (!base.startsWith("https://")) {
            DebugLog.d(TAG, "no HTTPS server configured for profile sync")
            return null
        }
        return base
    }

    private fun clampMs(value: Long): Long = value.coerceIn(0L, MAX_MS)

    /** A century of continuous listening; mirrors the server's own validation bound. */
    private const val MAX_MS = 100L * 365 * 24 * 60 * 60 * 1000
}
