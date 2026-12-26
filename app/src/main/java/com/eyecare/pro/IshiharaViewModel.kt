package com.eyecare.pro

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.eyecare.pro.domain.ishihara.IshiharaFlowState
import com.eyecare.pro.domain.ishihara.IshiharaFlowSummary
import com.eyecare.pro.domain.ishihara.IshiharaPackValidation
import com.eyecare.pro.domain.ishihara.IshiharaSessionFlow

/**
 * Presentation adapter for the validated Ishihara domain flow.
 *
 * A real licensed pack must be loaded and validated by the composition/repository
 * layer before constructing this ViewModel. This class never supplies test plates.
 */
data class IshiharaUiState(
    val activePlateId: String? = null,
    val currentIndex: Int = 0,
    val totalPlates: Int = 0,
    val summary: IshiharaFlowSummary? = null,
    val unavailableReason: String? = null
) {
    val isActive: Boolean get() = activePlateId != null && summary == null
    val isCompleted: Boolean get() = summary != null
}

class IshiharaViewModel(
    validation: IshiharaPackValidation
) : ViewModel() {
    private val flow: IshiharaSessionFlow? = IshiharaSessionFlow.create(validation)

    var uiState by mutableStateOf(
        flow?.state?.toUiState()
            ?: IshiharaUiState(
                unavailableReason = (validation as? IshiharaPackValidation.Invalid)?.reason
                    ?: "Paket materi tidak dapat digunakan."
            )
    )
        private set

    fun submitAnswer(visiblePlateId: String, answer: String) {
        if (answer.isBlank()) return
        advanceIfCurrent(visiblePlateId) { it.answer(answer) }
    }

    fun markUnsure(visiblePlateId: String) {
        advanceIfCurrent(visiblePlateId) { it.unsure() }
    }

    fun skip(visiblePlateId: String) {
        advanceIfCurrent(visiblePlateId) { it.skip() }
    }

    private inline fun advanceIfCurrent(
        visiblePlateId: String,
        action: (IshiharaSessionFlow) -> IshiharaFlowState
    ) {
        val currentFlow = flow ?: return
        val current = uiState
        // Bind every tap to the plate ID that was rendered with that control.
        // A delayed/double tap from plate N cannot be counted against plate N+1.
        if (!current.isActive || current.activePlateId != visiblePlateId) return
        uiState = action(currentFlow).toUiState()
    }

    private fun IshiharaFlowState.toUiState(): IshiharaUiState = when (this) {
        is IshiharaFlowState.Active -> IshiharaUiState(
            activePlateId = plateId,
            currentIndex = index + 1,
            totalPlates = total
        )
        is IshiharaFlowState.Completed -> IshiharaUiState(
            currentIndex = summary.total,
            totalPlates = summary.total,
            summary = summary
        )
    }
}
