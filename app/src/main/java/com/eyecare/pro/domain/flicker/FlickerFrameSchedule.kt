package com.eyecare.pro.domain.flicker

import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Frame-quantized schedule for a binary flicker stimulus.
 *
 * At least two display frames are allocated to each bright/dark half-cycle.
 * The returned frequency is an estimate derived from the reported refresh
 * rate, NOT a measurement of emitted light or a clinical CFF threshold.
 */
data class FlickerFrameSchedule(
    val framesPerHalfCycle: Int,
    val estimatedFrequencyHz: Float
) {
    companion object {
        fun create(
            refreshRateHz: Float?,
            requestedFrequencyHz: Float,
            appMaximumHz: Float = 30f
        ): FlickerFrameSchedule? {
            if (refreshRateHz == null || !refreshRateHz.isFinite() || refreshRateHz <= 0f) return null
            if (!requestedFrequencyHz.isFinite() || requestedFrequencyHz <= 0f) return null
            if (!appMaximumHz.isFinite() || appMaximumHz <= 0f) return null

            // Two frames per half-cycle avoids the one-frame-per-phase Nyquist edge.
            val maximum = minOf(appMaximumHz, refreshRateHz / 4f)
            if (maximum < 1f) return null

            val target = requestedFrequencyHz.coerceAtMost(maximum)
            val frames = (refreshRateHz / (2f * target)).roundToInt().coerceAtLeast(2)
            return FlickerFrameSchedule(
                framesPerHalfCycle = frames,
                estimatedFrequencyHz = refreshRateHz / (2f * frames)
            )
        }

        fun maximumSelectableHz(refreshRateHz: Float?, appMaximumHz: Float = 30f): Int? {
            if (refreshRateHz == null || !refreshRateHz.isFinite() || refreshRateHz <= 0f) return null
            if (!appMaximumHz.isFinite() || appMaximumHz <= 0f) return null
            val maximum = floor(minOf(appMaximumHz, refreshRateHz / 4f)).toInt()
            return maximum.takeIf { it >= 1 }
        }
    }
}
