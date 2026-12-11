package com.eyecare.pro.domain.flicker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlickerSamplingLimitsTest {
    @Test
    fun sixtyHzDisplayHasAtMostThirtyHzTheoreticalCeiling() {
        assertEquals(30, FlickerSamplingLimits.theoreticalNyquistCeilingHz(60f, 100f))
    }

    @Test
    fun ninetyHzDisplayHasAtMostFortyFiveHzTheoreticalCeiling() {
        assertEquals(45, FlickerSamplingLimits.theoreticalNyquistCeilingHz(90f, 100f))
    }

    @Test
    fun oneHundredTwentyHzDisplayHasAtMostSixtyHzTheoreticalCeiling() {
        assertEquals(60, FlickerSamplingLimits.theoreticalNyquistCeilingHz(120f, 100f))
    }

    @Test
    fun configuredMaximumCanOnlyLowerTheCeiling() {
        assertEquals(24, FlickerSamplingLimits.theoreticalNyquistCeilingHz(60f, 24.9f))
    }

    @Test
    fun fractionalRefreshRateIsRoundedDownConservatively() {
        assertEquals(44, FlickerSamplingLimits.theoreticalNyquistCeilingHz(89.9f, 100f))
    }

    @Test
    fun invalidRefreshRateReturnsNull() {
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(null, 60f))
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(0f, 60f))
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(-60f, 60f))
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(Float.NaN, 60f))
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(Float.POSITIVE_INFINITY, 60f))
    }

    @Test
    fun invalidConfiguredMaximumReturnsNull() {
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(120f, 0f))
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(120f, -1f))
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(120f, Float.NaN))
    }

    @Test
    fun lowRefreshRateThatCannotRepresentOneCycleReturnsNull() {
        assertNull(FlickerSamplingLimits.theoreticalNyquistCeilingHz(1f, 60f))
    }
}
