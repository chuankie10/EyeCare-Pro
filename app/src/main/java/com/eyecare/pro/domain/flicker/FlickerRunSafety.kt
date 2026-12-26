package com.eyecare.pro.domain.flicker

/**
 * Conservative app-level cap for a visual flicker exposure.
 *
 * This is a software safety limit, not a clinical protocol or a guarantee
 * that a display emits the requested optical frequency.
 */
object FlickerRunSafety {
    const val MAX_STIMULUS_DURATION_NANOS: Long = 10_000_000_000L

    fun shouldStop(startNanos: Long, nowNanos: Long): Boolean {
        if (startNanos < 0L || nowNanos < 0L || nowNanos < startNanos) return false
        return nowNanos - startNanos >= MAX_STIMULUS_DURATION_NANOS
    }
}
