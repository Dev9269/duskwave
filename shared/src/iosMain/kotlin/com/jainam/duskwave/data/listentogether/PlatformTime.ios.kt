package com.jainam.duskwave.data.listentogether

import kotlin.time.TimeSource

private val mark = TimeSource.Monotonic.markNow()
internal actual fun monotonicNowMs(): Long = mark.elapsedNow().inWholeMilliseconds
