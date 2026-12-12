package com.jainam.duskwave.data.listentogether

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * What counts as an invite. Anything that is not the public URL shape must be refused outright
 * rather than half-parsed: a join is an action taken on someone else's behalf.
 */
class JamInviteTest {

    @Test
    fun `it reads the code out of an invite url`() {
        assertEquals("ABC123", JamInvite.parse("${JamInvite.ORIGIN}/invite/ABC123"))
    }

    @Test
    fun `a code is normalised to upper case`() {
        assertEquals("ABC123", JamInvite.parse("${JamInvite.ORIGIN}/invite/abc123"))
    }

    @Test
    fun `the scheme and host may be in any case`() {
        // QR codes often carry URLs upper-cased; this used to fall through and
        // the desktop field kept the first six letters, "HTTPSB".
        assertEquals("ABC123", JamInvite.parse("HTTPS://BITCHORD-LISTEN-TOGETHER.ONRENDER.COM/INVITE/ABC123"))
        assertEquals("ABC123", JamInvite.parse("Https://Bitchord-Listen-Together.onrender.com/invite/abc123"))
    }

    @Test
    fun `query and fragment are ignored`() {
        assertEquals("ABC123", JamInvite.parse("${JamInvite.ORIGIN}/invite/ABC123?utm=x"))
        assertEquals("ABC123", JamInvite.parse("${JamInvite.ORIGIN}/invite/ABC123#top"))
    }

    @Test
    fun `another host is not an invite even with the same path`() {
        assertNull(JamInvite.parse("https://example.com/invite/ABC123"))
    }

    @Test
    fun `plain http is refused`() {
        assertNull(JamInvite.parse("http://bitchord-listen-together.onrender.com/invite/ABC123"))
    }

    @Test
    fun `a wrong-length code is refused`() {
        assertNull(JamInvite.parse("${JamInvite.ORIGIN}/invite/ABC12"))
        assertNull(JamInvite.parse("${JamInvite.ORIGIN}/invite/ABC1234"))
    }

    @Test
    fun `rubbish is refused rather than guessed at`() {
        assertNull(JamInvite.parse(null))
        assertNull(JamInvite.parse(""))
        assertNull(JamInvite.parse("ABC123"))
    }

    @Test
    fun `a built url round-trips`() {
        assertEquals("ZZ99QQ", JamInvite.parse(JamInvite.url("zz99qq")))
    }

    @Test
    fun `the shared link is Duskwave's own page, not the party host`() {
        val link = JamInvite.shareUrl("abc123")

        assertEquals("ABC123", JamInvite.parse(link))
        assertFalse(link.contains("bitchord", ignoreCase = true), link)
        assertEquals("https://dev9269.github.io/duskwave/invite.html?code=ABC123", link)
    }

    @Test
    fun `the invite page accepts its code in any query order`() {
        val base = "${JamInvite.SITE_ORIGIN}/invite.html"
        assertEquals("ABC123", JamInvite.parse("$base?code=abc123&utm=x"))
        assertEquals("ABC123", JamInvite.parse("$base?utm=x&code=ABC123#top"))
        assertEquals("ABC123", JamInvite.parse("$base?CODE=ABC123"))
    }

    @Test
    fun `the path spelling of the invite page also round-trips`() {
        assertEquals("ABC123", JamInvite.parse("${JamInvite.SITE_ORIGIN}/invite/abc123"))
    }

    @Test
    fun `the invite page still refuses a bad or missing code`() {
        val base = "${JamInvite.SITE_ORIGIN}/invite.html"
        assertNull(JamInvite.parse(base))
        assertNull(JamInvite.parse("$base?code=ABC12"))
        assertNull(JamInvite.parse("$base?other=ABC123"))
        assertNull(JamInvite.parse("http://dev9269.github.io/duskwave/invite.html?code=ABC123"))
    }
}
