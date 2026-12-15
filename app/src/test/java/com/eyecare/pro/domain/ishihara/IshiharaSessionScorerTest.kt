package com.eyecare.pro.domain.ishihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IshiharaSessionScorerTest {
    private fun plate(
        id: String = "p1",
        verified: Boolean = true,
        edition: String? = "Test edition",
        license: String? = "license-ref"
    ) = IshiharaPlateDefinition(
        id = id,
        acceptedAnswers = setOf("12"),
        sourceEdition = edition,
        licenseReference = license,
        contentVerified = verified
    )

    @Test
    fun emptyContentPackIsUnavailable() {
        assertTrue(
            IshiharaSessionScorer.evaluate(emptyList(), emptyList())
                is IshiharaSessionResult.Unavailable
        )
    }

    @Test
    fun unverifiedArtworkCannotProduceSummary() {
        val result = IshiharaSessionScorer.evaluate(
            listOf(plate(verified = false)),
            listOf(IshiharaResponse("p1", "12"))
        )
        assertTrue(result is IshiharaSessionResult.Unavailable)
    }

    @Test
    fun missingLicenseMetadataCannotProduceSummary() {
        val result = IshiharaSessionScorer.evaluate(
            listOf(plate(license = " ")),
            listOf(IshiharaResponse("p1", "12"))
        )
        assertTrue(result is IshiharaSessionResult.Unavailable)
    }

    @Test
    fun matchingAnswerIsCountedDescriptively() {
        val result = IshiharaSessionScorer.evaluate(
            listOf(plate()),
            listOf(IshiharaResponse("p1", " 12 "))
        ) as IshiharaSessionResult.DescriptiveSummary

        assertEquals(1, result.identified)
        assertEquals(1, result.answered)
        assertEquals(1, result.totalPlates)
        assertEquals(0, result.unanswered)
    }

    @Test
    fun nonMatchingAnswerIsNotCountedAsIdentified() {
        val result = IshiharaSessionScorer.evaluate(
            listOf(plate()),
            listOf(IshiharaResponse("p1", "21"))
        ) as IshiharaSessionResult.DescriptiveSummary

        assertEquals(0, result.identified)
    }

    @Test
    fun unansweredPlateIsReportedWithoutTreatingItAsWrong() {
        val result = IshiharaSessionScorer.evaluate(
            listOf(plate("p1"), plate("p2")),
            listOf(IshiharaResponse("p1", "12"))
        ) as IshiharaSessionResult.DescriptiveSummary

        assertEquals(1, result.identified)
        assertEquals(1, result.answered)
        assertEquals(2, result.totalPlates)
        assertEquals(1, result.unanswered)
    }

    @Test
    fun duplicateOrUnknownResponsesAreRejected() {
        val duplicate = IshiharaSessionScorer.evaluate(
            listOf(plate()),
            listOf(IshiharaResponse("p1", "12"), IshiharaResponse("p1", "12"))
        )
        val unknown = IshiharaSessionScorer.evaluate(
            listOf(plate()),
            listOf(IshiharaResponse("other", "12"))
        )

        assertTrue(duplicate is IshiharaSessionResult.Unavailable)
        assertTrue(unknown is IshiharaSessionResult.Unavailable)
    }
}
