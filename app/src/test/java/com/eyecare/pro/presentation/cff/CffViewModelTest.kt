package com.eyecare.pro.presentation.cff

import com.eyecare.pro.domain.cff.FlickerPerception
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CffViewModelTest {

    private fun acknowledgedViewModel(): CffViewModel =
        CffViewModel().apply {
            setWarningAcknowledged(true)
            setNoKnownPhotosensitivityRiskConfirmed(true)
        }

    @Test
    fun startRequiresBothSafetyAcknowledgements() {
        val viewModel = CffViewModel()

        viewModel.setWarningAcknowledged(true)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        assertFalse(viewModel.uiState.value.isRunning)

        viewModel.setNoKnownPhotosensitivityRiskConfirmed(true)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        assertTrue(viewModel.uiState.value.isRunning)
    }

    @Test
    fun invalidRefreshRateDoesNotStartStimulus() {
        val viewModel = acknowledgedViewModel()

        viewModel.start(reportedDisplayRefreshRateHz = Float.NaN)

        assertFalse(viewModel.uiState.value.isRunning)
        assertNull(viewModel.uiState.value.lastStimulusFrequencyHz)
    }

    @Test
    fun startClampsTargetToTheoreticalLimitFromReportedRefreshRate() {
        val viewModel = acknowledgedViewModel()
        viewModel.setTargetFrequency(50f)

        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        assertTrue(viewModel.uiState.value.isRunning)
        assertEquals(30f, viewModel.uiState.value.maximumFrequencyHz, 0.001f)
        assertEquals(30f, viewModel.uiState.value.lastStimulusFrequencyHz!!, 0.001f)
    }

    @Test
    fun refreshRateLimitDropStopsAnUnsupportedRunningStimulus() {
        val viewModel = acknowledgedViewModel()
        viewModel.updateDisplayRefreshRate(120f)
        viewModel.setTargetFrequency(40f)
        viewModel.start(reportedDisplayRefreshRateHz = 120f)
        assertTrue(viewModel.uiState.value.isRunning)

        viewModel.updateFrequencyLimit(maximumFrequencyHz = 30f)

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertFalse(state.awaitingObservation)
        assertNull(state.lastStimulusFrequencyHz)
        assertNull(state.lastStimulusRefreshRateHz)
        assertTrue(state.statusMessage.orEmpty().contains("dihentikan"))
    }

    @Test
    fun anyRefreshModeChangeCancelsRunningTrialEvenWhenTargetRemainsSupported() {
        val viewModel = acknowledgedViewModel()
        viewModel.updateDisplayRefreshRate(120f)
        viewModel.setTargetFrequency(12f)
        viewModel.start(reportedDisplayRefreshRateHz = 120f)
        assertTrue(viewModel.uiState.value.isRunning)

        // 12 Hz remains below the 60 Hz app cap at both 120 Hz and 60 Hz.
        // The trial is still discarded because its frame cadence changed mid-run.
        viewModel.updateDisplayRefreshRate(60f)

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertFalse(state.awaitingObservation)
        assertNull(state.lastStimulusFrequencyHz)
        assertNull(state.lastStimulusRefreshRateHz)
        assertEquals(30f, state.maximumFrequencyHz, 0.001f)
        assertTrue(state.statusMessage.orEmpty().contains("refresh rate berubah"))
        assertTrue(state.statusMessage.orEmpty().contains("tidak dicatat"))
    }

    @Test
    fun rawRefreshRateChangeCancelsTrialEvenWhenTheoreticalAppCapIsUnchanged() {
        val viewModel = acknowledgedViewModel()
        viewModel.updateDisplayRefreshRate(120f)
        viewModel.start(reportedDisplayRefreshRateHz = 120f)
        assertEquals(60f, viewModel.uiState.value.maximumFrequencyHz, 0.001f)

        // Both display modes are capped by the app at 60 Hz, but their frame
        // intervals differ and must not be mixed within one observation trial.
        viewModel.updateDisplayRefreshRate(144f)

        val state = viewModel.uiState.value
        assertEquals(60f, state.maximumFrequencyHz, 0.001f)
        assertFalse(state.isRunning)
        assertFalse(state.awaitingObservation)
        assertNull(state.lastStimulusFrequencyHz)
        assertTrue(state.statusMessage.orEmpty().contains("refresh rate berubah"))
    }

    @Test
    fun unavailableRefreshRateCancelsRunningTrialAndDiscardsIt() {
        val viewModel = acknowledgedViewModel()
        viewModel.updateDisplayRefreshRate(60f)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        viewModel.updateDisplayRefreshRate(null)

        val state = viewModel.uiState.value
        assertEquals(0f, state.maximumFrequencyHz, 0.001f)
        assertNull(state.reportedDisplayRefreshRateHz)
        assertFalse(state.isRunning)
        assertFalse(state.awaitingObservation)
        assertNull(state.lastStimulusFrequencyHz)
        assertNull(viewModel.recordObservation(FlickerPerception.UNCERTAIN))
    }

    @Test
    fun tinyReportedRateJitterDoesNotCancelTrial() {
        val viewModel = acknowledgedViewModel()
        viewModel.updateDisplayRefreshRate(60f)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        viewModel.updateDisplayRefreshRate(60.02f)

        assertTrue(viewModel.uiState.value.isRunning)
        assertEquals(60.02f, viewModel.uiState.value.reportedDisplayRefreshRateHz!!, 0.001f)
    }

    @Test
    fun refreshRateChangeAfterStopPreservesOriginalTrialMetadata() {
        val viewModel = acknowledgedViewModel()
        viewModel.updateDisplayRefreshRate(120f)
        viewModel.setTargetFrequency(20f)
        viewModel.start(reportedDisplayRefreshRateHz = 120f)
        viewModel.stop()

        // The display mode changed after the stimulus ended. The user's response
        // still belongs to the completed 120 Hz trial, not the new 60 Hz mode.
        viewModel.updateDisplayRefreshRate(60f)

        assertTrue(viewModel.uiState.value.awaitingObservation)
        assertEquals(120f, viewModel.uiState.value.lastStimulusRefreshRateHz!!, 0.001f)

        val observation = viewModel.recordObservation(FlickerPerception.APPEARS_FUSED)

        assertNotNull(observation)
        assertEquals(120f, observation!!.reportedDisplayRefreshRateHz, 0.001f)
        assertEquals(20f, observation.requestedFrequencyHz, 0.001f)
    }

    @Test
    fun stoppedStimulusCanRecordSubjectiveObservationWithReportedRefreshRate() {
        val viewModel = acknowledgedViewModel()
        viewModel.setTargetFrequency(20f)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        viewModel.stop()

        val observation = viewModel.recordObservation(FlickerPerception.APPEARS_FUSED)

        assertNotNull(observation)
        assertEquals(20f, observation!!.requestedFrequencyHz, 0.001f)
        assertEquals(60f, observation.reportedDisplayRefreshRateHz, 0.001f)
        assertEquals(FlickerPerception.APPEARS_FUSED, observation.perception)
        assertFalse(viewModel.uiState.value.awaitingObservation)
        assertEquals(observation, viewModel.uiState.value.lastObservation)
    }

    @Test
    fun automaticStopPreservesObservationStepAndExplainsWhyItStopped() {
        val viewModel = acknowledgedViewModel()
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        viewModel.stopAutomatically(viewModel.uiState.value.trialId)

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertTrue(state.awaitingObservation)
        assertTrue(state.automaticallyStopped)
        assertTrue(state.statusMessage.orEmpty().contains("10 detik"))
    }

    @Test
    fun unstableFrameTimingCancelsTrialAndDiscardsObservation() {
        val viewModel = acknowledgedViewModel()
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        assertTrue(viewModel.uiState.value.isRunning)

        viewModel.stopForUnreliableFrameTiming(viewModel.uiState.value.trialId)

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertFalse(state.awaitingObservation)
        assertNull(state.lastStimulusFrequencyHz)
        assertNull(state.lastStimulusRefreshRateHz)
        assertNull(viewModel.recordObservation(FlickerPerception.APPEARS_FUSED))
        assertTrue(state.statusMessage.orEmpty().contains("frame"))
        assertTrue(state.statusMessage.orEmpty().contains("tidak dicatat"))
    }

    @Test
    fun rapidStopAndRestartCreatesNewTrialIdentity() {
        val viewModel = acknowledgedViewModel()
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        val firstTrialId = viewModel.uiState.value.trialId

        viewModel.stop()
        viewModel.recordObservation(FlickerPerception.UNCERTAIN)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        val state = viewModel.uiState.value
        assertTrue(state.isRunning)
        assertTrue(state.trialId > firstTrialId)
        assertEquals(60f, state.lastStimulusRefreshRateHz!!, 0.001f)
    }

    @Test
    fun lifecycleCancellationClearsStimulusAndDoesNotResumeIt() {
        val viewModel = acknowledgedViewModel()
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        viewModel.cancelSession()

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertFalse(state.awaitingObservation)
        assertNull(state.lastStimulusFrequencyHz)
        assertNull(state.lastStimulusRefreshRateHz)
        assertFalse(state.automaticallyStopped)
    }
    @Test
    fun staleAutomaticStopFromPreviousTrialCannotStopCurrentTrial() {
        val viewModel = acknowledgedViewModel()
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        val oldTrialId = viewModel.uiState.value.trialId
        viewModel.stop()
        viewModel.recordObservation(FlickerPerception.UNCERTAIN)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        viewModel.stopAutomatically(oldTrialId)

        assertTrue(viewModel.uiState.value.isRunning)
        assertEquals(oldTrialId + 1L, viewModel.uiState.value.trialId)
    }

    @Test
    fun staleFrameFailureFromPreviousTrialCannotCancelCurrentTrial() {
        val viewModel = acknowledgedViewModel()
        viewModel.start(reportedDisplayRefreshRateHz = 60f)
        val oldTrialId = viewModel.uiState.value.trialId
        viewModel.stop()
        viewModel.recordObservation(FlickerPerception.UNCERTAIN)
        viewModel.start(reportedDisplayRefreshRateHz = 60f)

        viewModel.stopForUnreliableFrameTiming(oldTrialId)

        assertTrue(viewModel.uiState.value.isRunning)
        assertEquals(oldTrialId + 1L, viewModel.uiState.value.trialId)
    }

}
