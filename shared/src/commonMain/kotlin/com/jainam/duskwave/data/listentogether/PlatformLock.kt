package com.jainam.duskwave.data.listentogether

internal expect class PlatformLock() {
    fun <T> withLock(block: () -> T): T
}
