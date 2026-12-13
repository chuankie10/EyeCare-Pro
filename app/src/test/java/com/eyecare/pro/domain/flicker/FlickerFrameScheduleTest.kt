package com.eyecare.pro.domain.flicker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlickerFrameScheduleTest {
    @Test fun sixtyHzDisplayCapsAtFifteenHzWithTwoFramesPerHalfCycle() {
        assertEquals(15, FlickerFrameSchedule.maximumSelectableHz(60f))
        val schedule = FlickerFrameSchedule.create(60f, 15f)!!
        assertEquals(2, schedule.framesPerHalfCycle)
        assertEquals(15f, schedule.estimatedFrequencyHz)
    }

    @Test fun ninetyHzDisplayCapsAtTwentyTwoHzWithAppLimitThirty() {
        assertEquals(22, FlickerFrameSchedule.maximumSelectableHz(90f))
    }

    @Test fun oneHundredTwentyHzDisplayIsCappedByAppAtThirtyHz() {
        assertEquals(30, FlickerFrameSchedule.maximumSelectableHz(120f))
    }

    @Test fun requestedFrequencyIsQuantizedToWholeFrames() {
        val schedule = FlickerFrameSchedule.create(60f, 10f)!!
        assertEquals(3, schedule.framesPerHalfCycle)
        assertEquals(10f, schedule.estimatedFrequencyHz)
    }

    @Test fun quantizationNeverExceedsRequestedFrequency() {\n        val schedule = FlickerFrameSchedule.create(60f, 14f)!!\n        assertEquals(3, schedule.framesPerHalfCycle)\n        assertEquals(10f, schedule.estimatedFrequencyHz)\n    }\n\n    @Test fun invalidRefreshAndFrequencyAreRejected() {
        assertNull(FlickerFrameSchedule.create(null, 5f))
        assertNull(FlickerFrameSchedule.create(0f, 5f))
        assertNull(FlickerFrameSchedule.create(Float.NaN, 5f))
        assertNull(FlickerFrameSchedule.create(60f, 0f))
        assertNull(FlickerFrameSchedule.create(60f, Float.POSITIVE_INFINITY))
    }

    @Test fun configuredMaximumCanOnlyLowerSelectableCeiling() {
        assertEquals(12, FlickerFrameSchedule.maximumSelectableHz(120f, 12f))
    }
}
