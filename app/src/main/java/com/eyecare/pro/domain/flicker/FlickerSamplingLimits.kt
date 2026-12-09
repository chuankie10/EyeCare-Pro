package com.eyecare.pro.domain.flicker

/**
 * Computes only the theoretical Nyquist ceiling for a binary stimulus
 * scheduled against a display refresh rate.
 *
 * This is NOT a measurement of emitted optical flicker and must not be
 * presented as a clinical CFF/FFF threshold. Frame pacing, compositor
 * behavior, PWM, panel response and adaptive refresh can lower the usable
 * frequency substantially.
 */
object FlickerSamplingLimits {
    fun theoreticalNyquistCeilingHz(
        refreshRateHz: Float?,
        appConfiguredMaxHz: Float
    ): Int? {
        if (refreshRateHz == null || !refreshRateHz.isFinite() || refreshRateHz <= 0f) {
            return null
        }
        if (!appConfiguredMaxHz.isFinite() || appConfiguredMaxHz <= 0f) {
            return null
        }

        val nyquistCeiling = kotlin.math.floor(refreshRateHz / 2.0).toInt()
        val configuredCeiling = kotlin.math.floor(appConfiguredMaxHz.toDouble()).toInt()
        val result = minOf(nyquistCeiling, configuredCeiling)
        return result.takeIf { it >= 1 }
    }
}
