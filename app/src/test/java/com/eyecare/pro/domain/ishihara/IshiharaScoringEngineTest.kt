package com.eyecare.pro.domain.ishihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IshiharaScoringEngineTest {
    private val plates = listOf(
        IshiharaPlate("p1", "ishihara/fixture/p1.png", "a".repeat(64), listOf("12", "21"), setOf("12")),
        IshiharaPlate("p2", "ishihara/fixture/p2.png", "b".repeat(64), listOf("3", "8"), setOf("8")),
        IshiharaPlate("p3", "ishihara/fixture/p3.png", "c".repeat(64), listOf("5", "6"), setOf("6"))
    )

    @Test fun countsCorrectIncorrectUnsureAndUnansweredSeparately() {
        val score = IshiharaScoringEngine.score(
            plates,
            mapOf("p1" to "12", "p2" to "3", "p3" to IshiharaScoringEngine.UNSURE_ANSWER)
        )
        assertEquals(1, score.correctAnswers)
        assertEquals(1, score.incorrectAnswers)
        assertEquals(1, score.unsureAnswers)
        assertEquals(0, score.unansweredQuestions)
        assertEquals(3, score.answeredQuestions)
        assertEquals(3, score.totalQuestions)
    }

    @Test fun countsMissingAnswersAsUnanswered() {
        val score = IshiharaScoringEngine.score(plates, mapOf("p1" to "12"))
        assertEquals(1, score.correctAnswers)
        assertEquals(0, score.incorrectAnswers)
        assertEquals(0, score.unsureAnswers)
        assertEquals(2, score.unansweredQuestions)
    }

    @Test fun datasetRequiresRightsEditionAnswerKeyAndValidationReview() {
        val dataset = IshiharaDataset(
            "fixture", "Unit-test fixture only", "fixture-edition",
            "fixture-license", "fixture-answer-key", "fixture-validation",
            true, true, plates
        )
        assertTrue(dataset.isEligibleForUse())
        assertFalse(dataset.copy(rightsConfirmedByMaintainer = false).isEligibleForUse())
        assertFalse(dataset.copy(validationConfirmedByMaintainer = false).isEligibleForUse())
        assertFalse(dataset.copy(edition = "").isEligibleForUse())
        assertFalse(dataset.copy(answerKeyReference = "").isEligibleForUse())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsDuplicatePlateIds() {
        IshiharaScoringEngine.score(listOf(plates.first(), plates.first()), emptyMap())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsUnknownPlateIds() {
        IshiharaScoringEngine.score(plates, mapOf("unknown" to "12"))
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsAnswerOutsideOptions() {
        IshiharaScoringEngine.score(plates, mapOf("p1" to "not-an-option"))
    }

    @Test fun datasetRejectsCaseInsensitiveDuplicateAcceptedAnswers() {
        val malformedPlate = IshiharaPlate(
            "case-duplicate",
            "ishihara/fixture/case-duplicate.png",
            "d".repeat(64),
            listOf("A", "B"),
            setOf("A", "a")
        )
        val dataset = IshiharaDataset(
            "fixture", "Unit-test fixture only", "fixture-edition",
            "fixture-license", "fixture-answer-key", "fixture-validation",
            true, true, listOf(malformedPlate)
        )
        assertFalse(dataset.isEligibleForUse())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsAcceptedAnswerMissingFromOptions() {
        val malformed = plates.first().copy(
            answerOptions = listOf("12"),
            acceptedAnswers = setOf("21")
        )
        IshiharaScoringEngine.score(listOf(malformed), emptyMap())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsReservedUnsureTokenAsOption() {
        val malformed = plates.first().copy(
            answerOptions = listOf("12", IshiharaScoringEngine.UNSURE_ANSWER),
            acceptedAnswers = setOf("12")
        )
        IshiharaScoringEngine.score(listOf(malformed), emptyMap())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsEmptyDataset() {
        IshiharaScoringEngine.score(emptyList(), emptyMap())
    }

    @Test
    fun explicitUnsureResponseStillCountsAsRecordedResponse() {
        val score = IshiharaScoringEngine.score(
            plates,
            mapOf(
                "p1" to IshiharaScoringEngine.UNSURE_ANSWER,
                "p2" to "8",
                "p3" to "6"
            )
        )

        assertEquals(IshiharaResponseCompleteness.COMPLETE, score.responseCompleteness)
        assertEquals(0, score.unansweredQuestions)
    }

    @Test
    fun skippedPlateMakesResponseRecordIncomplete() {
        val score = IshiharaScoringEngine.score(
            plates,
            mapOf("p1" to "12", "p2" to "8")
        )

        assertEquals(IshiharaResponseCompleteness.INCOMPLETE, score.responseCompleteness)
        assertEquals(1, score.unansweredQuestions)
    }

    @Test(expected = IllegalArgumentException::class)
    fun scoreRejectsInconsistentResponseTotals() {
        IshiharaScore(
            correctAnswers = 1,
            incorrectAnswers = 0,
            unsureAnswers = 0,
            unansweredQuestions = 0,
            totalQuestions = 2
        )
    }
}
