package com.jainam.duskwave.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionAuthorizationTest {

    @Test
    fun `own app and system media controllers are allowed`() {
        assertTrue(isControllerAllowed("com.jainam.duskwave", "com.jainam.duskwave", false, false, false))
        assertTrue(isControllerAllowed("com.android.systemui", "com.jainam.duskwave", false, false, false))
        assertTrue(isControllerAllowed("com.google.android.projection.gearhead", "com.jainam.duskwave", false, false, false))
    }

    @Test
    fun `automotive and trusted controllers keep working`() {
        assertTrue(isControllerAllowed("vendor.car", "com.jainam.duskwave", false, true, false))
        assertTrue(isControllerAllowed("vendor.companion", "com.jainam.duskwave", false, false, true))
        assertTrue(isControllerAllowed("vendor.trusted", "com.jainam.duskwave", true, false, false))
    }

    @Test
    fun `an unknown third-party app is rejected`() {
        assertFalse(isControllerAllowed("com.example.malware", "com.jainam.duskwave", false, false, false))
    }
}
