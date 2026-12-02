package com.eyecare.pro.presentation.ishihara

import com.eyecare.pro.data.ishihara.NoLicensedIshiharaDatasetRepository
import com.eyecare.pro.domain.ishihara.IshiharaDataset
import com.eyecare.pro.domain.ishihara.IshiharaDatasetRepository
import com.eyecare.pro.domain.ishihara.IshiharaPlate
import com.eyecare.pro.domain.ishihara.IshiharaScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IshiharaViewModelTest {
    private val fixture = IshiharaDataset(
        id = "unit-test-fixture",
        sourceTitle = "Unit-test fixture only — not a real test edition",
        edition = "Synthetic fixture edition 0.0",
        licenseReference = "fixture-license",
        answerKeyReference = "fixture-answer-key",
        validationReference = "fixture-validation",
        rightsConfirmedByMaintainer = true,
        validationConfirmedByMaintainer = true,
        plates = listOf(
            IshiharaPlate(
                "p1",
                "ishihara/fixture/p1.png",
                "a".repeat(64),
                listOf("12", "21"),
                setOf("12")
            ),
            // "12" is deliberately shared so a stale tap from p1 would be a wrong
            // answer on p2 if the ViewModel did not bind callbacks to a plate ID.
            IshiharaPlate(
                "p2",
                "ishihara/fixture/p2.png",
                "b".repeat(64),
                listOf("12", "8"),
                setOf("8")
            )
        )
    )

    private fun viewModel(): IshiharaViewModel {
        val repository = object : IshiharaDatasetRepository {
            override fun loadVerifiedDataset() = fixture
        }
        return IshiharaViewModel(repository)
    }

    private fun currentPlateId(viewModel: IshiharaViewModel): String =
        (viewModel.uiState.value as IshiharaUiState.Question).plate.id

    @Test
    fun answerFlowAdvancesAndFinishesWithRawCountsOnly() {
        val viewModel = viewModel()
        assertEquals(1, (viewModel.uiState.value as IshiharaUiState.Question).currentQuestion)
        viewModel.submitAnswer("p1", "12")
        assertEquals(2, (viewModel.uiState.value as IshiharaUiState.Question).currentQuestion)
        viewModel.submitAnswer("p2", IshiharaScoringEngine.UNSURE_ANSWER)
        val completed = viewModel.uiState.value as IshiharaUiState.Completed
        assertEquals(1, completed.score.correctAnswers)
        assertEquals(1, completed.score.unsureAnswers)
        assertEquals(2, completed.score.answeredQuestions)
        assertEquals(2, completed.score.totalQuestions)
    }

    @Test
    fun invalidAnswerDoesNotAdvanceQuestion() {
        val viewModel = viewModel()
        viewModel.submitAnswer("p1", "not-an-option")
        assertEquals(1, (viewModel.uiState.value as IshiharaUiState.Question).currentQuestion)
    }

    @Test
    fun skippedQuestionIsCountedAsUnanswered() {
        val viewModel = viewModel()

        viewModel.skipCurrentQuestion("p1")
        assertEquals(2, (viewModel.uiState.value as IshiharaUiState.Question).currentQuestion)
        viewModel.submitAnswer("p2", "8")

        val completed = viewModel.uiState.value as IshiharaUiState.Completed
        assertEquals(1, completed.score.correctAnswers)
        assertEquals(0, completed.score.incorrectAnswers)
        assertEquals(0, completed.score.unsureAnswers)
        assertEquals(1, completed.score.unansweredQuestions)
        assertEquals(1, completed.score.answeredQuestions)
        assertEquals(2, completed.score.totalQuestions)
    }

    @Test
    fun staleDuplicateAnswerFromPreviousPlateCannotAnswerNextPlate() {
        val viewModel = viewModel()
        assertEquals("p1", currentPlateId(viewModel))

        // The first tap advances to p2. A rapid second tap may still invoke the
        // callback captured while p1 was visible; it must not be applied to p2.
        viewModel.submitAnswer("p1", "12")
        assertEquals("p2", currentPlateId(viewModel))
        viewModel.submitAnswer("p1", "12")
        viewModel.skipCurrentQuestion("p2")

        val completed = viewModel.uiState.value as IshiharaUiState.Completed
        assertEquals(1, completed.score.correctAnswers)
        assertEquals(0, completed.score.incorrectAnswers)
        assertEquals(1, completed.score.unansweredQuestions)
    }

    @Test
    fun staleSkipFromPreviousPlateCannotSkipNextPlate() {
        val viewModel = viewModel()

        viewModel.submitAnswer("p1", "12")
        assertEquals("p2", currentPlateId(viewModel))

        // A delayed skip callback from p1 must be ignored.
        viewModel.skipCurrentQuestion("p1")
        assertEquals("p2", currentPlateId(viewModel))

        viewModel.submitAnswer("p2", "8")
        val completed = viewModel.uiState.value as IshiharaUiState.Completed
        assertEquals(2, completed.score.correctAnswers)
        assertEquals(0, completed.score.unansweredQuestions)
    }

    @Test
    fun callbackForUnknownPlateDoesNotChangeCurrentQuestion() {
        val viewModel = viewModel()

        viewModel.submitAnswer("unknown", "12")
        viewModel.skipCurrentQuestion("unknown")

        assertEquals("p1", currentPlateId(viewModel))
    }

    @Test
    fun defaultRepositoryKeepsTestUnavailable() {
        val viewModel = IshiharaViewModel(NoLicensedIshiharaDatasetRepository())
        assertTrue(viewModel.uiState.value is IshiharaUiState.Unavailable)
    }

    @Test
    fun repositoryFailureFailsClosedWithoutCrashing() {
        val repository = object : IshiharaDatasetRepository {
            override fun loadVerifiedDataset(): IshiharaDataset? {
                error("content store unavailable")
            }
        }
        val viewModel = IshiharaViewModel(repository)
        assertTrue(viewModel.uiState.value is IshiharaUiState.Unavailable)
    }
}
