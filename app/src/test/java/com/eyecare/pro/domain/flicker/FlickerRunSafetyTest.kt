package com.eyecare.pro.domain.flicker

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlickerRunSafetyTest {
    @Test
    fun doesNotStopBeforeTenSeconds() {
        assertFalse(FlickerRunSafety.shouldStop(1_000L, 1_000L + 9_999_999_999L))
    }

    @Test
    fun stopsAtExactlyTenSeconds() {
        assertTrue(FlickerRunSafety.shouldStop(1_000L, 1_000L + 10_000_000_000L))
    }

    @Test
    fun stopsAfterTenSeconds() {
        assertTrue(FlickerRunSafety.shouldStop(0L, 10_000_000_001L))
    }

    @Test
    fun ignoresInvalidOrReversedTimestamps() {
        assertFalse(FlickerRunSafety.shouldStop(-1L, 20_000_000_000L))
        assertFalse(FlickerRunSafety.shouldStop(20L, 19L))
    }
}
