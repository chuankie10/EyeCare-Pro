package com.eyecare.pro.presentation.cff

import androidx.lifecycle.ViewModel
import com.eyecare.pro.domain.cff.CffObservation
import com.eyecare.pro.domain.cff.CffStimulusTiming
import com.eyecare.pro.domain.cff.FlickerPerception
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class CffUiState(
    val targetFrequencyHz: Float = 12f,
    val maximumFrequencyHz: Float = 60f,
    /** Most recent valid refresh rate reported by the active display. */
    val reportedDisplayRefreshRateHz: Float? = null,
    val warningAcknowledged: Boolean = false,
    val noKnownPhotosensitivityRiskConfirmed: Boolean = false,
    val isRunning: Boolean = false,
    val awaitingObservation: Boolean = false,
    val lastStimulusFrequencyHz: Float? = null,
    val lastStimulusRefreshRateHz: Float? = null,
    val lastObservation: CffObservation? = null,
    val automaticallyStopped: Boolean = false,
    /** Monotonic identity for each run; prevents stale timers/loops surviving rapid restart. */
    val trialId: Long = 0L,
    val statusMessage: String? = null
)

class CffViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CffUiState())
    val uiState: StateFlow<CffUiState> = _uiState.asStateFlow()

    /**
     * Refresh-rate mode changes invalidate an active trial even when the new
     * theoretical maximum is unchanged (for example, 120 Hz -> 144 Hz while
     * the app's own frequency cap remains 60 Hz).
     *
     * A completed trial awaiting the user's subjective response is retained:
     * its observation must keep the refresh rate that was used during that trial.
     */
    fun updateDisplayRefreshRate(reportedRefreshRateHz: Float?) {
        val validRate = reportedRefreshRateHz?.takeIf {
            it.isFinite() && it > 0f
        }
        val current = _uiState.value

        if (validRate == null) {
            val wasRunning = current.isRunning
            _uiState.value = current.copy(
                reportedDisplayRefreshRateHz = null,
                maximumFrequencyHz = 0f,
                isRunning = false,
                awaitingObservation = if (wasRunning) false else current.awaitingObservation,
                lastStimulusFrequencyHz = if (wasRunning) null else current.lastStimulusFrequencyHz,
                lastStimulusRefreshRateHz = if (wasRunning) null else current.lastStimulusRefreshRateHz,
                automaticallyStopped = if (wasRunning) false else current.automaticallyStopped,
                statusMessage = if (wasRunning) {
                    "Stimulasi dibatalkan karena refresh rate tidak lagi tersedia. Percobaan ini tidak dicatat."
                } else {
                    current.statusMessage
                }
            )
            return
        }

        val previousRate = current.reportedDisplayRefreshRateHz
            ?: current.lastStimulusRefreshRateHz
        val changedDuringTrial = current.isRunning && (
            previousRate == null || abs(previousRate - validRate) > REFRESH_RATE_CHANGE_TOLERANCE_HZ
        )
        val newMaximum = CffStimulusTiming.maxAlternatingFrequencyHz(validRate)

        if (changedDuringTrial) {
            val safeTarget = if (newMaximum >= MIN_FREQUENCY_HZ) {
                current.targetFrequencyHz.coerceIn(MIN_FREQUENCY_HZ, newMaximum)
            } else {
                newMaximum
            }
            _uiState.value = current.copy(
                reportedDisplayRefreshRateHz = validRate,
                maximumFrequencyHz = newMaximum,
                targetFrequencyHz = safeTarget,
                isRunning = false,
                awaitingObservation = false,
                lastStimulusFrequencyHz = null,
                lastStimulusRefreshRateHz = null,
                automaticallyStopped = false,
                statusMessage = "Stimulasi dibatalkan karena refresh rate berubah selama percobaan. Percobaan ini tidak dicatat."
            )
            return
        }

        _uiState.value = current.copy(reportedDisplayRefreshRateHz = validRate)
        updateFrequencyLimit(newMaximum)
    }

    fun updateFrequencyLimit(maximumFrequencyHz: Float) {
        if (!maximumFrequencyHz.isFinite() || maximumFrequencyHz <= 0f) return
        val current = _uiState.value
        val stimulusExceedsNewLimit = current.isRunning &&
            (current.lastStimulusFrequencyHz ?: current.targetFrequencyHz) > maximumFrequencyHz
        val target = when {
            stimulusExceedsNewLimit && maximumFrequencyHz >= MIN_FREQUENCY_HZ ->
                current.targetFrequencyHz.coerceIn(MIN_FREQUENCY_HZ, maximumFrequencyHz)
            stimulusExceedsNewLimit -> maximumFrequencyHz
            current.isRunning || current.awaitingObservation -> current.targetFrequencyHz
            maximumFrequencyHz >= MIN_FREQUENCY_HZ ->
                current.targetFrequencyHz.coerceIn(MIN_FREQUENCY_HZ, maximumFrequencyHz)
            else -> maximumFrequencyHz
        }
        _uiState.value = current.copy(
            maximumFrequencyHz = maximumFrequencyHz,
            targetFrequencyHz = target,
            isRunning = current.isRunning && !stimulusExceedsNewLimit,
            awaitingObservation = current.awaitingObservation && !stimulusExceedsNewLimit,
            lastStimulusFrequencyHz = if (stimulusExceedsNewLimit) null else current.lastStimulusFrequencyHz,
            lastStimulusRefreshRateHz = if (stimulusExceedsNewLimit) null else current.lastStimulusRefreshRateHz,
            automaticallyStopped = if (stimulusExceedsNewLimit) false else current.automaticallyStopped,
            statusMessage = if (stimulusExceedsNewLimit) {
                "Stimulasi dihentikan karena batas refresh rate yang dilaporkan perangkat berubah."
            } else {
                current.statusMessage
            }
        )
    }

    fun setTargetFrequency(frequencyHz: Float) {
        val current = _uiState.value
        if (current.isRunning || current.awaitingObservation || !frequencyHz.isFinite()) return
        if (current.maximumFrequencyHz < MIN_FREQUENCY_HZ) return
        _uiState.value = current.copy(
            targetFrequencyHz = frequencyHz.coerceIn(MIN_FREQUENCY_HZ, current.maximumFrequencyHz)
        )
    }

    fun setWarningAcknowledged(acknowledged: Boolean) {
        val current = _uiState.value
        if (current.isRunning || current.awaitingObservation) return
        _uiState.value = current.copy(warningAcknowledged = acknowledged)
    }

    fun setNoKnownPhotosensitivityRiskConfirmed(confirmed: Boolean) {
        val current = _uiState.value
        if (current.isRunning || current.awaitingObservation) return
        _uiState.value = current.copy(noKnownPhotosensitivityRiskConfirmed = confirmed)
    }

    fun start(reportedDisplayRefreshRateHz: Float) {
        if (!reportedDisplayRefreshRateHz.isFinite() || reportedDisplayRefreshRateHz <= 0f) return
        val maximum = CffStimulusTiming.maxAlternatingFrequencyHz(reportedDisplayRefreshRateHz)
        updateFrequencyLimit(maximum)
        val current = _uiState.value
        if (!current.warningAcknowledged || !current.noKnownPhotosensitivityRiskConfirmed ||
            current.isRunning || current.awaitingObservation || maximum < MIN_FREQUENCY_HZ
        ) return
        val target = current.targetFrequencyHz.coerceIn(MIN_FREQUENCY_HZ, maximum)
        _uiState.value = current.copy(
            targetFrequencyHz = target,
            reportedDisplayRefreshRateHz = reportedDisplayRefreshRateHz,
            isRunning = true,
            awaitingObservation = false,
            lastStimulusFrequencyHz = target,
            lastStimulusRefreshRateHz = reportedDisplayRefreshRateHz,
            lastObservation = null,
            automaticallyStopped = false,
            trialId = current.trialId + 1L,
            statusMessage = null
        )
    }

    fun stop() {
        val current = _uiState.value
        if (!current.isRunning) return
        _uiState.value = current.copy(
            isRunning = false,
            awaitingObservation = true,
            automaticallyStopped = false,
            statusMessage = null
        )
    }

    /** Called by the UI's bounded trial timer; keeps the observation flow available. */
    fun stopAutomatically(expectedTrialId: Long) {
        val current = _uiState.value
        if (!current.isRunning || current.trialId != expectedTrialId) return
        _uiState.value = current.copy(
            isRunning = false,
            awaitingObservation = true,
            automaticallyStopped = true,
            statusMessage = "Stimulasi otomatis dihentikan setelah batas 10 detik."
        )
    }

    /**
     * A late frame means the requested software cadence was not reliably presented.
     * Discard the trial so the user cannot save a subjective response to an invalid stimulus.
     */
    fun stopForUnreliableFrameTiming(expectedTrialId: Long) {
        val current = _uiState.value
        if (!current.isRunning || current.trialId != expectedTrialId) return
        _uiState.value = current.copy(
            isRunning = false,
            awaitingObservation = false,
            lastStimulusFrequencyHz = null,
            lastStimulusRefreshRateHz = null,
            automaticallyStopped = false,
            statusMessage = "Stimulasi dibatalkan karena frame terlambat atau terlewat. Percobaan ini tidak dicatat."
        )
    }

    fun recordObservation(perception: FlickerPerception): CffObservation? {
        val current = _uiState.value
        if (current.isRunning || !current.awaitingObservation) return null
        val frequency = current.lastStimulusFrequencyHz ?: return null
        val refreshRate = current.lastStimulusRefreshRateHz ?: return null
        val observation = CffObservation(
            requestedFrequencyHz = frequency,
            reportedDisplayRefreshRateHz = refreshRate,
            perception = perception
        )
        _uiState.value = current.copy(
            awaitingObservation = false,
            lastObservation = observation
        )
        return observation
    }

    fun cancelSession() {
        val current = _uiState.value
        _uiState.value = current.copy(
            isRunning = false,
            awaitingObservation = false,
            lastStimulusFrequencyHz = null,
            lastStimulusRefreshRateHz = null,
            automaticallyStopped = false,
            statusMessage = null
        )
    }

    private companion object {
        const val MIN_FREQUENCY_HZ = 5f
        const val REFRESH_RATE_CHANGE_TOLERANCE_HZ = 0.05f
    }
}
