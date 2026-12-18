package com.eyecare.pro.domain.ishihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IshiharaContentPackValidatorTest {
    private val bytes = "abc".toByteArray()
    private val digest = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    private fun manifest(
        edition: String = "edition-reference",
        license: String = "license-review-reference",
        plates: List<IshiharaPackPlate> = listOf(
            IshiharaPackPlate("plate-1", "plates/1.png", digest, setOf("12"))
        )
    ) = IshiharaPackManifest(edition, license, plates)

    @Test fun validBytesProduceDefinitionsButNoClinicalClaim() {
        val result = IshiharaContentPackValidator.validate(
            manifest(), mapOf("plates/1.png" to bytes)
        )
        assertTrue(result is IshiharaPackValidation.Valid)
        val definitions = (result as IshiharaPackValidation.Valid).definitions
        assertEquals(1, definitions.size)
        assertEquals("edition-reference", definitions.single().sourceEdition)
        assertTrue(definitions.single().contentVerified)
    }

    @Test fun blankEditionIsRejected() {
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(edition = " "), mapOf("plates/1.png" to bytes)
            ) is IshiharaPackValidation.Invalid
        )
    }

    @Test fun blankLicenseReferenceIsRejected() {
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(license = ""), mapOf("plates/1.png" to bytes)
            ) is IshiharaPackValidation.Invalid
        )
    }

    @Test fun emptyPackIsRejected() {
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(plates = emptyList()), emptyMap()
            ) is IshiharaPackValidation.Invalid
        )
    }

    @Test fun duplicatePlateIdsAreRejected() {
        val duplicate = listOf(
            IshiharaPackPlate("same", "a.png", digest, setOf("1")),
            IshiharaPackPlate("same", "b.png", digest, setOf("2"))
        )
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(plates = duplicate),
                mapOf("a.png" to bytes, "b.png" to bytes)
            ) is IshiharaPackValidation.Invalid
        )
    }

    @Test fun missingAssetIsRejected() {
        assertTrue(
            IshiharaContentPackValidator.validate(manifest(), emptyMap())
                is IshiharaPackValidation.Invalid
        )
    }

    @Test fun changedAssetBytesAreRejected() {
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(), mapOf("plates/1.png" to "tampered".toByteArray())
            ) is IshiharaPackValidation.Invalid
        )
    }

    @Test fun malformedDigestIsRejected() {
        val bad = listOf(
            IshiharaPackPlate("plate-1", "plates/1.png", "not-a-hash", setOf("12"))
        )
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(plates = bad), mapOf("plates/1.png" to bytes)
            ) is IshiharaPackValidation.Invalid
        )
    }

    @Test fun blankAnswerKeyIsRejected() {
        val bad = listOf(
            IshiharaPackPlate("plate-1", "plates/1.png", digest, setOf(" "))
        )
        assertTrue(
            IshiharaContentPackValidator.validate(
                manifest(plates = bad), mapOf("plates/1.png" to bytes)
            ) is IshiharaPackValidation.Invalid
        )
    }
}
