package com.jainam.duskwave.desktop

import kotlin.math.abs
import kotlin.math.exp

/**
 * The last stage before the speakers: raises quiet material without letting a boosted peak run
 * past full scale and clip.
 *
 * It is a feed-forward peak limiter, not a compressor: gain is pulled down the instant a frame
 * would cross [threshold], then released slowly so the level does not pump. That keeps a boosted
 * track louder than the same track at 100% while a hard 16-bit/float converter still receives
 * legal samples.
 */
internal class DesktopOutputLimiter(
    private val threshold: Float = 0.98f,
    private val releaseSeconds: Double = 0.12,
) {

    /** Linear gain reduction currently applied; 1 means the limiter is not touching the signal. */
    private var reduction = 1f

    /** Called when the output line is opened, flushed or switched, so old peaks do not linger. */
    fun reset() {
        reduction = 1f
    }

    /**
     * Scales [count] interleaved floats by [gain] in place, holding peaks at [threshold].
     *
     * [channels] is used to make one gain decision per frame instead of per sample, so a loud left
     * channel cannot pull the right channel down on a different schedule.
     */
    fun process(samples: FloatArray, count: Int, gain: Float, channels: Int, sampleRate: Int) {
        if (count <= 0 || channels <= 0 || sampleRate <= 0 || gain <= 0f) return
        val frames = count / channels
        if (frames <= 0) return

        val release = 1.0 - exp(-1.0 / (releaseSeconds * sampleRate))
        var current = reduction

        for (frame in 0 until frames) {
            val base = frame * channels
            var peak = 0f
            for (channel in 0 until channels) {
                val value = samples[base + channel] * gain
                val magnitude = abs(value)
                if (magnitude > peak) peak = magnitude
            }

            val target = if (peak > threshold) threshold / peak else 1f
            if (target < current) {
                // Instant attack: the frame that would clip is the frame that gets the new gain.
                current = target
            } else {
                current += ((target - current) * release).toFloat()
            }

            for (channel in 0 until channels) {
                val index = base + channel
                samples[index] = (samples[index] * gain * current).coerceIn(-1f, 1f)
            }
        }

        reduction = current
    }
}
