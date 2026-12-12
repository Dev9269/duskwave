package com.jainam.duskwave.desktop

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

class DesktopOutputLimiterTest {

    private fun rms(samples: FloatArray): Double =
        sqrt(samples.sumOf { (it * it).toDouble() } / samples.size)

    @Test
    fun boostedPeaksStayBelowFullScale() {
        val samples = FloatArray(4_096) { index -> if (index % 2 == 0) 0.8f else -0.8f }
        DesktopOutputLimiter().process(samples, samples.size, gain = 2f, channels = 2, sampleRate = 48_000)

        val peak = samples.maxOf { abs(it) }
        assertTrue(peak <= 0.981f, "peak was $peak")
        assertTrue(samples.none { it.isNaN() })
    }

    @Test
    fun quietMaterialIsActuallyLouder() {
        val samples = FloatArray(4_096) { index ->
            val frame = index / 2
            (0.2 * sin(2.0 * PI * 440.0 * frame / 48_000.0)).toFloat()
        }
        val before = rms(samples)

        DesktopOutputLimiter().process(samples, samples.size, gain = 2f, channels = 2, sampleRate = 48_000)
        val after = rms(samples)

        assertTrue(after > before * 1.95, "RMS went from $before to $after")
        assertTrue(samples.maxOf { abs(it) } <= 0.401f)
    }

    @Test
    fun gainRecoversAfterATransient() {
        val limiter = DesktopOutputLimiter()
        val loud = FloatArray(480) { if (it % 2 == 0) 1f else -1f }
        limiter.process(loud, loud.size, gain = 2f, channels = 2, sampleRate = 48_000)

        val quiet = FloatArray(48_000) { if (it % 2 == 0) 0.1f else -0.1f }
        limiter.process(quiet, quiet.size, gain = 2f, channels = 2, sampleRate = 48_000)

        val first = abs(quiet[0])
        val last = abs(quiet[quiet.lastIndex - 1])
        assertTrue(last > first * 1.6f, "held at $first but only reached $last")
        assertTrue(last <= 0.2001f)
    }
}
