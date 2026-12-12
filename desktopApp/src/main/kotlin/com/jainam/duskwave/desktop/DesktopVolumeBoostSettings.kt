package com.jainam.duskwave.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.pow

/**
 * A listener's answer to a quiet laptop: raise the whole output, then let the limiter catch the
 * peaks that would otherwise clip.
 *
 * Kept separate from [DesktopEqualizerSettings] because it is an output-stage control, not part of
 * the tone curve — turning it off must leave the EQ's sound exactly as it was.
 */
internal object DesktopVolumeBoostSettings {

    private val persistence = DesktopPersistence()

    private val _enabled = MutableStateFlow(persistence.boolean(KEY_ENABLED, false))
    private val _amountDb = MutableStateFlow(persistence.int(KEY_AMOUNT_DB, DEFAULT_DB).coerceIn(0, MAX_DB))

    val enabled: StateFlow<Boolean> = _enabled
    val amountDb: StateFlow<Int> = _amountDb

    fun setEnabled(value: Boolean) {
        persistence.saveBoolean(KEY_ENABLED, value)
        _enabled.value = value
    }

    fun setAmountDb(value: Int) {
        val amount = value.coerceIn(0, MAX_DB)
        persistence.saveInt(KEY_AMOUNT_DB, amount)
        _amountDb.value = amount
    }

    /** Linear gain for the current amount; 1 when the feature is off. */
    fun linearGain(): Float =
        if (!_enabled.value || _amountDb.value == 0) 1f
        else 10.0.pow(_amountDb.value / 20.0).toFloat()

    internal const val DEFAULT_DB = 6
    internal const val MAX_DB = 12
    internal const val KEY_ENABLED = "volume_boost_enabled"
    internal const val KEY_AMOUNT_DB = "volume_boost_amount_db"
}
