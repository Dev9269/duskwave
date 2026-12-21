package com.jainam.duskwave.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerTimeControlStatusPlaying
import platform.AVFoundation.addPeriodicTimeObserverForInterval
import platform.AVFoundation.currentItem
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.removeTimeObserver
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.timeControlStatus
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSBundle
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.lastPathComponent
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.darwin.NSObject
import kotlin.math.max

fun MainViewController() = ComposeUIViewController { DuskwaveIosApp() }

private data class IosTrack(
    val id: String,
    val title: String,
    val artist: String,
    val path: String,
    val durationSec: Double = 0.0,
)

@OptIn(ExperimentalForeignApi::class)
private class IosPlayerController {
    private val player = AVPlayer()
    private var timeObserver: Any? = null
    private var endObserver: Any? = null

    var tracks: List<IosTrack> = emptyList()
    var index: Int = -1
    var isPlaying: Boolean = false
    var positionSec: Double = 0.0
    var durationSec: Double = 0.0
    var onState: (() -> Unit)? = null

    val current: IosTrack? get() = tracks.getOrNull(index)

    fun configureAudioSession() {
        val session = AVAudioSession.sharedInstance()
        try { session.setCategory(AVAudioSessionCategoryPlayback, error = null) } catch (_: Throwable) {}
        try { session.setActive(true, error = null) } catch (_: Throwable) {}
        setupRemoteCommands()
    }

    fun setQueue(newTracks: List<IosTrack>, startIndex: Int) {
        tracks = newTracks
        playIndex(startIndex)
    }

    fun playIndex(i: Int) {
        val track = tracks.getOrNull(i) ?: return
        index = i
        val url = NSURL.fileURLWithPath(track.path)
        val item = AVPlayerItem(uRL = url)
        player.replaceCurrentItemWithPlayerItem(item)
        observe(item)
        player.play()
        isPlaying = true
        durationSec = track.durationSec
        updateNowPlaying()
        onState?.invoke()
    }

    fun togglePlayPause() {
        if (player.timeControlStatus == AVPlayerTimeControlStatusPlaying) {
            player.pause(); isPlaying = false
        } else {
            if (player.currentItem == null) current?.let { playIndex(index) } else { player.play(); isPlaying = true }
        }
        updateNowPlaying()
        onState?.invoke()
    }

    fun next() { if (index + 1 < tracks.size) playIndex(index + 1) }
    fun prev() {
        if (positionSec > 3.0) seekTo(0.0) else if (index > 0) playIndex(index - 1)
    }

    fun seekTo(seconds: Double) {
        val time = CMTimeMakeWithSeconds(seconds, preferredTimescale = 1000)
        player.seekToTime(time)
        positionSec = seconds
        updateNowPlaying()
        onState?.invoke()
    }

    private fun observe(item: AVPlayerItem) {
        timeObserver?.let { player.removeTimeObserver(it) }
        endObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        val interval = CMTimeMakeWithSeconds(0.5, preferredTimescale = 1000)
        timeObserver = player.addPeriodicTimeObserverForInterval(interval, queue = null) { time ->
            positionSec = CMTimeGetSeconds(time)
            val d = CMTimeGetSeconds(item.duration)
            if (!d.isNaN() && d.isFinite() && d > 0) durationSec = d
            updateNowPlaying()
            onState?.invoke()
        }
        endObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = null
        ) { _ -> next() }
    }

    private fun setupRemoteCommands() {
        val cc = MPRemoteCommandCenter.sharedCommandCenter()
        cc.playCommand.addTargetWithHandler { _ -> player.play(); isPlaying = true; updateNowPlaying(); onState?.invoke(); MPRemoteCommandHandlerStatusSuccess }
        cc.pauseCommand.addTargetWithHandler { _ -> player.pause(); isPlaying = false; updateNowPlaying(); onState?.invoke(); MPRemoteCommandHandlerStatusSuccess }
        cc.nextTrackCommand.addTargetWithHandler { _ -> next(); MPRemoteCommandHandlerStatusSuccess }
        cc.previousTrackCommand.addTargetWithHandler { _ -> prev(); MPRemoteCommandHandlerStatusSuccess }
        cc.changePlaybackPositionCommand.addTargetWithHandler { event ->
            val e = event as? platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
            if (e != null) seekTo(e.positionTime)
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private fun updateNowPlaying() {
        val t = current ?: return
        val info = mutableMapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to t.title,
            MPMediaItemPropertyArtist to t.artist,
            MPMediaItemPropertyPlaybackDuration to durationSec,
            MPNowPlayingInfoPropertyElapsedPlaybackTime to positionSec,
            MPNowPlayingInfoPropertyPlaybackRate to if (isPlaying) 1.0 else 0.0,
        )
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentsMusicDir(): String {
    val fm = NSFileManager.defaultManager
    val docs = fm.URLsForDirectory(NSDocumentDirectory, inDomains = NSUserDomainMask).firstOrNull() as? NSURL
    val base = docs?.path ?: (NSFileManager.defaultManager.currentDirectoryPath)
    val music = "$base/DuskwaveMusic"
    if (!fm.fileExistsAtPath(music)) {
        fm.createDirectoryAtPath(music, withIntermediateDirectories = true, attributes = null, error = null)
    }
    return music
}

@OptIn(ExperimentalForeignApi::class)
private fun scanLibrary(): List<IosTrack> {
    val fm = NSFileManager.defaultManager
    val dir = documentsMusicDir()
    val files = (fm.contentsOfDirectoryAtPath(dir, error = null) ?: emptyList<Any?>())
        .mapNotNull { it as? String }
        .filter { it.lowercase().endsWith(".mp3") || it.lowercase().endsWith(".m4a") || it.lowercase().endsWith(".wav") || it.lowercase().endsWith(".aac") || it.lowercase().endsWith(".flac") }
        .sorted()
    return files.mapIndexed { idx, name ->
        val path = "$dir/$name"
        val title = name.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim().ifBlank { name }
        IosTrack(
            id = "local-$idx-${name.hashCode()}",
            title = title,
            artist = "Local file",
            path = path,
        )
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun presentDocumentPicker(onPicked: (List<String>) -> Unit) {
    val types = listOf(UTTypeAudio)
    val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
    picker.allowsMultipleSelection = true
    val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
            val musicDir = documentsMusicDir()
            val fm = NSFileManager.defaultManager
            val imported = mutableListOf<String>()
            didPickDocumentsAtURLs.forEach { u ->
                val url = u as? NSURL ?: return@forEach
                val name = url.lastPathComponent ?: "track-${imported.size}.m4a"
                val dest = "$musicDir/$name"
                if (fm.fileExistsAtPath(dest)) {
                    try { fm.removeItemAtPath(dest, error = null) } catch (_: Throwable) {}
                }
                try {
                    url.startAccessingSecurityScopedResource()
                    fm.copyItemAtPath(url.path ?: return@forEach, toPath = dest, error = null)
                } catch (_: Throwable) {
                } finally {
                    try { url.stopAccessingSecurityScopedResource() } catch (_: Throwable) {}
                }
                if (fm.fileExistsAtPath(dest)) imported.add(dest)
            }
            onPicked(imported)
        }
    }
    picker.delegate = delegate
    // Keep delegate alive by attaching to picker via associated object not available; store globally.
    PickerDelegateHolder.delegate = delegate
    val root = UIApplication.sharedApplication.keyWindow?.rootViewController
    root?.presentViewController(picker, animated = true, completion = null)
}

private object PickerDelegateHolder {
    var delegate: Any? = null
}

@Composable
private fun DuskwaveIosApp() {
    val controller = remember { IosPlayerController().also { it.configureAudioSession() } }
    var tracks by remember { mutableStateOf(scanLibrary()) }
    var tick by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("Import audio files to start listening.") }

    controller.onState = { tick++ }

    fun refresh() { tracks = scanLibrary() }

    LaunchedEffect(Unit) {
        refresh()
        if (tracks.isNotEmpty()) status = "${tracks.size} local tracks ready."
    }

    val colors = darkColorScheme(
        primary = Color(0xFFFF8B5E),
        background = Color(0xFF120D0B),
        surface = Color(0xFF1D1512),
        onBackground = Color(0xFFF5EDEA),
        onSurface = Color(0xFFF5EDEA)
    )

    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A100D), Color(0xFF120D0B), Color(0xFF0C0908))))
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFFFF8B5E), Color(0xFFB84B2E)))),
                            contentAlignment = Alignment.Center
                        ) { Text("D", color = Color(0xFF120D0B), fontWeight = FontWeight.Black) }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Duskwave", color = colors.onBackground, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            Text("iOS local MVP", color = colors.primary, fontSize = 13.sp)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF201512)), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            val current = controller.current
                            Text(current?.title ?: "Nothing playing", color = colors.onBackground, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(current?.artist ?: "Import local audio from Files", color = colors.onBackground.copy(alpha = 0.7f), fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                            val dur = max(controller.durationSec, 0.0)
                            val pos = max(controller.positionSec, 0.0)
                            LinearProgressIndicator(
                                progress = { if (dur > 0) (pos / dur).toFloat().coerceIn(0f, 1f) else 0f },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = colors.primary,
                                trackColor = Color.White.copy(alpha = 0.12f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("${formatTime(pos)} / ${formatTime(dur)}", color = colors.onBackground.copy(alpha = 0.7f), fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { controller.prev(); tick++ }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B1D19))) { Text("Prev") }
                                Button(onClick = { controller.togglePlayPause(); tick++ }, colors = ButtonDefaults.buttonColors(containerColor = colors.primary)) {
                                    Text(if (controller.isPlaying) "Pause" else "Play", color = Color(0xFF120D0B), fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { controller.next(); tick++ }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B1D19))) { Text("Next") }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Local library", color = colors.onBackground, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Button(onClick = {
                            presentDocumentPicker { imported ->
                                refresh()
                                status = if (imported.isNotEmpty()) "Imported ${imported.size} file(s)." else "No files imported."
                            }
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B1D19))) {
                            Text("Import")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(status, color = colors.onBackground.copy(alpha = 0.65f), fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))

                    if (tracks.isEmpty()) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Text("No local tracks yet.\nTap Import to add .mp3/.m4a/.wav files.", color = colors.onBackground.copy(alpha = 0.7f))
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(tracks) { i, track ->
                                val selected = controller.current?.path == track.path
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        controller.setQueue(tracks, i)
                                        status = "Playing ${track.title}"
                                        tick++
                                    },
                                    colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF3A211A) else Color(0xFF181110)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${i + 1}", color = colors.primary, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(track.title, color = colors.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(track.artist, color = colors.onBackground.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1)
                                        }
                                        if (selected) Text(if (controller.isPlaying) "Playing" else "Paused", color = colors.primary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Phase 1-3 MVP: local import + AVPlayer + Now Playing + lock-screen controls.", color = colors.onBackground.copy(alpha = 0.45f), fontSize = 11.sp)
                }
            }
        }
    }
}

private fun formatTime(seconds: Double): String {
    if (!seconds.isFinite() || seconds <= 0) return "0:00"
    val total = seconds.toInt()
    val m = total / 60
    val s = total % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
