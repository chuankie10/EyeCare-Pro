package com.eyecare.pro.presentation.ishihara

import androidx.lifecycle.ViewModel
import com.eyecare.pro.domain.ishihara.IshiharaDataset
import com.eyecare.pro.domain.ishihara.IshiharaDatasetRepository
import com.eyecare.pro.domain.ishihara.IshiharaPlate
import com.eyecare.pro.domain.ishihara.IshiharaScore
import com.eyecare.pro.domain.ishihara.IshiharaScoringEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface IshiharaUiState {
    data class Unavailable(val message: String) : IshiharaUiState
    data class Question(
        val sourceTitle: String,
        val currentQuestion: Int,
        val totalQuestions: Int,
        val plate: IshiharaPlate
    ) : IshiharaUiState
    data class Completed(val sourceTitle: String, val score: IshiharaScore) : IshiharaUiState
}

/**
 * Presentation depends only on the domain repository contract.
 * The concrete, safe production repository is supplied by the app composition root.
 */
class IshiharaViewModel(
    private val repository: IshiharaDatasetRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<IshiharaUiState>(
        IshiharaUiState.Unavailable(DEFAULT_UNAVAILABLE_MESSAGE)
    )
    val uiState: StateFlow<IshiharaUiState> = _uiState.asStateFlow()
    private var activeDataset: IshiharaDataset? = null
    private val answersByPlateId = linkedMapOf<String, String>()

    init {
        startOrShowUnavailable()
    }

    fun startOrShowUnavailable() {
        // A missing, invalid, or failing content source must fail closed, never create synthetic plates.
        val dataset = runCatching { repository.loadVerifiedDataset() }
            .getOrNull()
            ?.takeIf { it.isEligibleForUse() }

        if (dataset == null) {
            activeDataset = null
            answersByPlateId.clear()
            _uiState.value = IshiharaUiState.Unavailable(DEFAULT_UNAVAILABLE_MESSAGE)
            return
        }
        activeDataset = dataset
        answersByPlateId.clear()
        showQuestion(dataset, 0)
    }

    /**
     * The expected plate ID binds a tap to the question that rendered its callback.
     * If a rapid/delayed tap arrives after the UI has advanced, it is ignored instead
     * of accidentally becoming an answer to the next plate.
     */
    fun submitAnswer(expectedPlateId: String, answer: String) {
        val question = currentQuestionFor(expectedPlateId) ?: return
        val dataset = activeDataset ?: return
        val unsure = answer.equals(IshiharaScoringEngine.UNSURE_ANSWER, ignoreCase = true)
        val listed = question.plate.answerOptions.any {
            it.trim().equals(answer.trim(), ignoreCase = true)
        }
        if (answer.isBlank() || (!unsure && !listed)) return

        answersByPlateId[question.plate.id] = answer
        advanceAfterResponse(dataset, question)
    }

    /**
     * As with answers, a skip action is accepted only for the plate currently shown.
     * A stale callback cannot silently skip the following plate.
     */
    fun skipCurrentQuestion(expectedPlateId: String) {
        val question = currentQuestionFor(expectedPlateId) ?: return
        val dataset = activeDataset ?: return
        // Intentionally do not insert a map entry: scoring counts this plate as unanswered.
        advanceAfterResponse(dataset, question)
    }

    fun abortBecauseAssetCannotBeLoaded() {
        activeDataset = null
        answersByPlateId.clear()
        _uiState.value = IshiharaUiState.Unavailable(ASSET_UNAVAILABLE_MESSAGE)
    }

    private fun currentQuestionFor(expectedPlateId: String): IshiharaUiState.Question? {
        if (expectedPlateId.isBlank()) return null
        val question = _uiState.value as? IshiharaUiState.Question ?: return null
        return question.takeIf { it.plate.id == expectedPlateId }
    }

    private fun advanceAfterResponse(dataset: IshiharaDataset, question: IshiharaUiState.Question) {
        // currentQuestion is one-based, so it is also the next zero-based list index.
        val nextIndex = question.currentQuestion
        if (nextIndex >= dataset.plates.size) {
            _uiState.value = IshiharaUiState.Completed(
                sourceTitle = dataset.sourceTitle,
                score = IshiharaScoringEngine.score(dataset.plates, answersByPlateId)
            )
        } else {
            showQuestion(dataset, nextIndex)
        }
    }

    private fun showQuestion(dataset: IshiharaDataset, index: Int) {
        _uiState.value = IshiharaUiState.Question(
            sourceTitle = dataset.sourceTitle,
            currentQuestion = index + 1,
            totalQuestions = dataset.plates.size,
            plate = dataset.plates[index]
        )
    }

    private companion object {
        const val DEFAULT_UNAVAILABLE_MESSAGE =
            "Materi tes belum tersedia. Pelat Ishihara asli, izin distribusi digital, identitas edisi, kunci jawaban, dan bukti validasi penyajian layar belum disediakan."
        const val ASSET_UNAVAILABLE_MESSAGE =
            "Aset pelat tidak dapat dimuat. Sesi dibatalkan dan jawaban tidak dinilai."
    }
}
