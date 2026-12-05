package com.eyecare.pro.domain.cff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CffStimulusTimingTest {
    @Test fun computesHalfCycleForFiveHertz() {
        assertEquals(100_000_000L, CffStimulusTiming.halfCycleNanos(5f))
    }

    @Test fun computesHalfCycleForThirtyHertzWithoutMillisecondTruncation() {
        assertEquals(16_666_667L, CffStimulusTiming.halfCycleNanos(30f))
    }

    @Test fun sixtyHertzDisplayHasThirtyHertzTheoreticalAlternationLimit() {
        assertEquals(30f, CffStimulusTiming.maxAlternatingFrequencyHz(60f), 0.001f)
    }

    @Test fun ninetyHertzDisplayHasFortyFiveHertzTheoreticalAlternationLimit() {
        assertEquals(45f, CffStimulusTiming.maxAlternatingFrequencyHz(90f), 0.001f)
    }

    @Test fun appCapsTheoreticalLimitAtSixtyHertz() {
        assertEquals(60f, CffStimulusTiming.maxAlternatingFrequencyHz(144f), 0.001f)
    }

    @Test fun estimatesFrameIntervalFromReportedRefreshRate() {
        assertEquals(
            16_666_667L,
            CffStimulusTiming.expectedDisplayFrameIntervalNanos(60f)
        )
        assertEquals(
            11_111_111L,
            CffStimulusTiming.expectedDisplayFrameIntervalNanos(90f)
        )
    }

    @Test fun acceptsFrameIntervalAtRequestedHalfCycleAndNominalVsync() {
        assertTrue(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 16_666_667L,
                halfCycleNanos = 16_666_667L,
                expectedDisplayFrameIntervalNanos = 16_666_667L
            )
        )
    }

    @Test fun allowsModestFrameSchedulingJitterWithinRefreshBound() {
        assertTrue(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 20_000_000L,
                halfCycleNanos = 16_666_667L,
                expectedDisplayFrameIntervalNanos = 16_666_667L
            )
        )
    }

    @Test fun rejectsFrameGapThatCouldMissARequestedTransition() {
        assertFalse(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 33_333_334L,
                halfCycleNanos = 16_666_667L,
                expectedDisplayFrameIntervalNanos = 16_666_667L
            )
        )
    }

    @Test fun rejectsMissedVsyncOnSixtyHertzDisplayEvenAtLowTargetFrequency() {
        val halfCycleNanos = CffStimulusTiming.halfCycleNanos(12f)
        val expectedFrameIntervalNanos =
            CffStimulusTiming.expectedDisplayFrameIntervalNanos(60f)

        // 33.3 ms is below the old 1.25 x 12 Hz half-cycle bound,
        // but it spans two nominal 60 Hz frame intervals.
        assertFalse(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 33_333_334L,
                halfCycleNanos = halfCycleNanos,
                expectedDisplayFrameIntervalNanos = expectedFrameIntervalNanos
            )
        )
    }

    @Test fun rejectsMissedVsyncOnNinetyHertzDisplay() {
        assertFalse(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 22_222_222L,
                halfCycleNanos = CffStimulusTiming.halfCycleNanos(12f),
                expectedDisplayFrameIntervalNanos =
                    CffStimulusTiming.expectedDisplayFrameIntervalNanos(90f)
            )
        )
    }

    @Test fun rejectsNonPositiveFrameIntervalsOrRefreshEstimates() {
        assertFalse(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 0L,
                halfCycleNanos = 16_000_000L,
                expectedDisplayFrameIntervalNanos = 16_666_667L
            )
        )
        assertFalse(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = -1L,
                halfCycleNanos = 16_000_000L,
                expectedDisplayFrameIntervalNanos = 16_666_667L
            )
        )
        assertFalse(
            CffStimulusTiming.isFrameIntervalWithinTolerance(
                frameDeltaNanos = 1L,
                halfCycleNanos = 16_000_000L,
                expectedDisplayFrameIntervalNanos = 0L
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidReportedRefreshRateForFrameEstimate() {
        CffStimulusTiming.expectedDisplayFrameIntervalNanos(Float.NaN)
    }

    @Test fun carriesFractionalFrameIntervalsForward() {
        val first = CffStimulusTiming.advanceFramePhase(0L, 16_666_667L, 25_000_000L)
        assertFalse(first.shouldToggle)
        assertEquals(16_666_667L, first.remainderNanos)
        val second = CffStimulusTiming.advanceFramePhase(first.remainderNanos, 16_666_667L, 25_000_000L)
        assertTrue(second.shouldToggle)
        assertEquals(8_333_334L, second.remainderNanos)
        val third = CffStimulusTiming.advanceFramePhase(second.remainderNanos, 16_666_667L, 25_000_000L)
        assertTrue(third.shouldToggle)
        assertEquals(1L, third.remainderNanos)
    }

    @Test fun skippedFramesPreserveToggleParity() {
        val step = CffStimulusTiming.advanceFramePhase(0L, 50_000_000L, 20_000_000L)
        assertFalse(step.shouldToggle)
        assertEquals(2L, step.completedHalfCycles)
        assertEquals(10_000_000L, step.remainderNanos)
    }

    @Test fun fractionalFrameCadenceAveragesTwelveHertzOnSixtyHertzDisplay() {
        val halfCycleNanos = CffStimulusTiming.halfCycleNanos(12f)
        var remainderNanos = 0L
        var toggleCount = 0

        repeat(60) {
            val phase = CffStimulusTiming.advanceFramePhase(
                accumulatedNanos = remainderNanos,
                frameDeltaNanos = 16_666_667L,
                halfCycleNanos = halfCycleNanos
            )
            remainderNanos = phase.remainderNanos
            if (phase.shouldToggle) toggleCount += 1
        }

        // One second at 12 Hz contains 24 half-cycles (transitions).
        assertEquals(24, toggleCount)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsZeroFrequency() {
        CffStimulusTiming.halfCycleNanos(0f)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsNanFrequency() {
        CffStimulusTiming.halfCycleNanos(Float.NaN)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroDisplayRefreshRate() {
        CffStimulusTiming.maxAlternatingFrequencyHz(0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNanDisplayRefreshRate() {
        CffStimulusTiming.maxAlternatingFrequencyHz(Float.NaN)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsInvalidDisplayRefreshRate() {
        CffStimulusTiming.maxAlternatingFrequencyHz(Float.POSITIVE_INFINITY)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsTimeAccumulatorOverflow() {
        CffStimulusTiming.advanceFramePhase(Long.MAX_VALUE, 1L, 1L)
    }
}
