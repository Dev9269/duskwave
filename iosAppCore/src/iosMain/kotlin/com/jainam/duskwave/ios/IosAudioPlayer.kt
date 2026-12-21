package com.jainam.duskwave.ios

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
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

@OptIn(ExperimentalForeignApi::class)
internal class IosAudioPlayer {

    private val player = AVPlayer()
    private var timeObserver: Any? = null
    private var endObserver: Any? = null

    private var tracks: List<IosTrack> = emptyList()
    private var order: MutableList<Int> = mutableListOf()
    private var orderPos: Int = 0

    var isPlaying: Boolean = false
        private set
    var positionSec: Double = 0.0
        private set
    var durationSec: Double = 0.0
        private set
    var shuffle: Boolean = false
        private set
    var repeatMode: RepeatMode = RepeatMode.OFF
        private set

    var onTick: (() -> Unit)? = null
    var onTrackChanged: ((IosTrack) -> Unit)? = null

    val current: IosTrack? get() = order.getOrNull(orderPos)?.let { tracks.getOrNull(it) }
    val queueSize: Int get() = order.size
    val queuePosition: Int get() = orderPos
    val queueTracks: List<IosTrack> get() = order.mapNotNull { tracks.getOrNull(it) }

    fun configureAudioSession() {
        val session = AVAudioSession.sharedInstance()
        runCatching { session.setCategory(AVAudioSessionCategoryPlayback, error = null) }
        runCatching { session.setActive(true, error = null) }
        setupRemoteCommands()
    }

    fun setTracks(newTracks: List<IosTrack>) {
        tracks = newTracks
        if (current == null) {
            order = newTracks.indices.toMutableList()
            orderPos = 0
        }
    }

    fun play(track: IosTrack) {
        val index = tracks.indexOfFirst { it.id == track.id }
        if (index < 0) return
        if (shuffle) {
            order = (tracks.indices - index).shuffled().toMutableList()
            order.add(0, index)
        } else {
            order = tracks.indices.toMutableList()
        }
        orderPos = order.indexOf(index).coerceAtLeast(0)
        playCurrent()
    }

    fun playQueue(tracksNow: List<IosTrack>, startIndex: Int) {
        if (tracksNow.isEmpty()) return
        tracks = tracksNow
        val safeStart = startIndex.coerceIn(0, tracksNow.lastIndex)
        order = if (shuffle) {
            val rest = (tracksNow.indices - safeStart).shuffled()
            (listOf(safeStart) + rest).toMutableList()
        } else {
            tracksNow.indices.toMutableList()
        }
        orderPos = 0
        playCurrent()
    }

    fun playAtQueuePosition(position: Int) {
        if (position !in order.indices) return
        orderPos = position
        playCurrent()
    }

    fun togglePlayPause() {
        if (player.timeControlStatus == AVPlayerTimeControlStatusPlaying) {
            player.pause()
            isPlaying = false
        } else {
            if (player.currentItem == null) {
                current?.let { play(it) } ?: return
            } else {
                player.play()
                isPlaying = true
            }
        }
        updateNowPlaying()
        onTick?.invoke()
    }

    fun next(fromEnd: Boolean = false) {
        if (fromEnd && repeatMode == RepeatMode.ONE) {
            seekTo(0.0)
            player.play()
            isPlaying = true
            return
        }
        if (orderPos + 1 < order.size) {
            orderPos += 1
            playCurrent()
            return
        }
        when (repeatMode) {
            RepeatMode.ALL -> {
                orderPos = 0
                playCurrent()
            }
            else -> {
                player.pause()
                isPlaying = false
                updateNowPlaying()
                onTick?.invoke()
            }
        }
    }

    fun previous() {
        if (positionSec > 3.0) {
            seekTo(0.0)
            return
        }
        if (orderPos > 0) {
            orderPos -= 1
            playCurrent()
        } else {
            seekTo(0.0)
        }
    }

    fun seekTo(seconds: Double) {
        val target = seconds.coerceAtLeast(0.0)
        player.seekToTime(CMTimeMakeWithSeconds(target, preferredTimescale = 1000))
        positionSec = target
        updateNowPlaying()
        onTick?.invoke()
    }

    fun toggleShuffle() {
        shuffle = !shuffle
        val currentTrack = current ?: return
        val currentIndex = tracks.indexOfFirst { it.id == currentTrack.id }
        if (currentIndex < 0) return
        order = if (shuffle) {
            val rest = (tracks.indices - currentIndex).shuffled()
            (listOf(currentIndex) + rest).toMutableList()
        } else {
            tracks.indices.toMutableList()
        }
        orderPos = order.indexOf(currentIndex).coerceAtLeast(0)
        onTick?.invoke()
    }

    fun cycleRepeat() {
        repeatMode = when (repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        onTick?.invoke()
    }

    private fun playCurrent() {
        val track = current ?: return
        val url = if (track.path.startsWith("http://") || track.path.startsWith("https://")) {
            NSURL.URLWithString(track.path)
        } else {
            NSURL.fileURLWithPath(track.path)
        } ?: return
        val item = AVPlayerItem(uRL = url)
        player.replaceCurrentItemWithPlayerItem(item)
        observe(item)
        durationSec = track.durationSec
        positionSec = 0.0
        player.play()
        isPlaying = true
        updateNowPlaying()
        onTrackChanged?.invoke(track)
        onTick?.invoke()
    }

    fun playRemote(track: IosTrack, streamUrl: String) {
        val resolved = track.copy(path = streamUrl)
        val existing = tracks.indexOfFirst { it.id == track.id }
        tracks = if (existing >= 0) {
            tracks.toMutableList().also { it[existing] = resolved }
        } else {
            tracks + resolved
        }
        val index = tracks.indexOfFirst { it.id == track.id }
        if (index < 0) return
        if (shuffle) {
            order = (tracks.indices - index).shuffled().toMutableList()
            order.add(0, index)
        } else {
            order = tracks.indices.toMutableList()
        }
        orderPos = order.indexOf(index).coerceAtLeast(0)
        val url = NSURL.URLWithString(streamUrl) ?: return
        val item = AVPlayerItem(uRL = url)
        player.replaceCurrentItemWithPlayerItem(item)
        observe(item)
        durationSec = resolved.durationSec
        positionSec = 0.0
        player.play()
        isPlaying = true
        updateNowPlaying()
        onTrackChanged?.invoke(resolved)
        onTick?.invoke()
    }

    private fun observe(item: AVPlayerItem) {
        timeObserver?.let { player.removeTimeObserver(it) }
        endObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }

        val interval = CMTimeMakeWithSeconds(0.5, preferredTimescale = 1000)
        timeObserver = player.addPeriodicTimeObserverForInterval(interval, queue = null) { time ->
            positionSec = CMTimeGetSeconds(time)
            val d = CMTimeGetSeconds(item.duration)
            if (d.isFinite() && d > 0) durationSec = d
            updateNowPlaying()
            onTick?.invoke()
        }

        endObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = null,
        ) { _ ->
            isPlaying = false
            next(fromEnd = true)
        }
    }

    private fun setupRemoteCommands() {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        center.playCommand.addTargetWithHandler { _ ->
            player.play(); isPlaying = true; updateNowPlaying(); onTick?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.pauseCommand.addTargetWithHandler { _ ->
            player.pause(); isPlaying = false; updateNowPlaying(); onTick?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.togglePlayPauseCommand.addTargetWithHandler { _ ->
            togglePlayPause()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.nextTrackCommand.addTargetWithHandler { _ ->
            next()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.previousTrackCommand.addTargetWithHandler { _ ->
            previous()
            MPRemoteCommandHandlerStatusSuccess
        }
        center.changePlaybackPositionCommand.addTargetWithHandler { event ->
            val position = (event as? platform.MediaPlayer.MPChangePlaybackPositionCommandEvent)?.positionTime
            if (position != null) seekTo(position)
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private fun updateNowPlaying() {
        val track = current ?: return
        val info = mutableMapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to track.title,
            MPMediaItemPropertyArtist to track.artist,
            MPMediaItemPropertyPlaybackDuration to durationSec,
            MPNowPlayingInfoPropertyElapsedPlaybackTime to positionSec,
            MPNowPlayingInfoPropertyPlaybackRate to if (isPlaying) 1.0 else 0.0,
        )
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
    }
}
