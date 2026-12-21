package com.jainam.duskwave.data.listentogether

import platform.Foundation.NSLock

internal actual class PlatformLock {
    private val lock = NSLock()
    actual fun <T> withLock(block: () -> T): T {
        lock.lock()
        try { return block() } finally { lock.unlock() }
    }
}
