package com.jainam.duskwave.data.listentogether

internal actual class PlatformLock {
    private val lock = Any()
    actual fun <T> withLock(block: () -> T): T = synchronized(lock, block)
}
