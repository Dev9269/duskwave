package com.jainam.duskwave.data.listentogether

/**
 * The public invite URL for a party, and the only shape that is accepted back.
 *
 * Shared because both applications have to agree on it exactly: a link built on one and opened on
 * the other must resolve to the same code, and a link that is not this shape must be refused on
 * both rather than half-parsed into a join attempt.
 */
object JamInvite {

    // Default party host for invite links. A real deployment overrides it with
    // LISTEN_TOGETHER_SERVER at build time.
    const val ORIGIN = "https://jam.duskwave.example"

    // Where an invite is shared from. The page there opens the app or shows the code, so the
    // party host is an implementation detail the recipient never has to see.
    const val SITE_ORIGIN = "https://dev9269.github.io/duskwave"

    private const val INVITE_PAGE = "$SITE_ORIGIN/invite.html"

    /** How many characters a party code carries. */
    const val CODE_LENGTH = 6

    /** The normalized party code, for the public invite URL shape only. */
    fun parse(value: String?): String? {
        val text = value?.trim() ?: return null

        val hostedPrefix = "$ORIGIN/invite/"
        if (text.startsWith(hostedPrefix, ignoreCase = true)) {
            return normalizeCode(text.substring(hostedPrefix.length).substringBefore('?').substringBefore('#'))
        }

        // The link friends receive: .../invite.html?code=ABC123
        if (text.startsWith(INVITE_PAGE, ignoreCase = true)) {
            val query = text.substring(INVITE_PAGE.length).removePrefix("?").substringBefore('#')
            val raw = query.split('&').asSequence()
                .map { it.split('=', limit = 2) }
                .firstOrNull { it.size == 2 && it[0].equals("code", ignoreCase = true) }
                ?.get(1)
            return raw?.let(::normalizeCode)
        }

        // The path spelling, so a later page may route /invite/<CODE> without another app update.
        val pathPrefix = "$SITE_ORIGIN/invite/"
        if (text.startsWith(pathPrefix, ignoreCase = true)) {
            return normalizeCode(text.substring(pathPrefix.length).substringBefore('?').substringBefore('#'))
        }

        return null
    }

    /** The link to share: Duskwave's own page, not the party host's address. */
    fun shareUrl(code: String): String = "$INVITE_PAGE?code=${code.uppercase()}"

    /** The direct party-host URL, for clients that talk to the server themselves. */
    fun url(code: String): String = "$ORIGIN/invite/${code.uppercase()}"

    private fun normalizeCode(value: String): String? {
        val cleaned = value.trim()
        if (cleaned.length != CODE_LENGTH || !cleaned.all(Char::isLetterOrDigit)) return null
        return cleaned.uppercase()
    }
}
