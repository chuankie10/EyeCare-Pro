package com.eyecare.pro.data.ishihara

import com.eyecare.pro.domain.ishihara.IshiharaDataset
import com.eyecare.pro.domain.ishihara.IshiharaPlate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.security.MessageDigest

/**
 * These tests use opaque text bytes only to exercise SHA-256 verification.
 * They are not images, Ishihara plates, answer-key material, or clinical fixtures.
 */
class VerifiedIshiharaDatasetRepositoryTest {

    private val path = "ishihara/test-only/metadata-fixture.bin"
    private val fixtureBytes = "unit-test bytes; not an image or test plate".toByteArray()
    private val fixtureDigest = sha256(fixtureBytes)

    @Test
    fun returnsDatasetOnlyWhenEveryBundledAssetMatchesItsDigest() {
        val dataset = fixtureDataset()
        val reader = FakeAssetReader(mapOf(path to fixtureBytes))

        val result = VerifiedIshiharaDatasetRepository(dataset, reader).loadVerifiedDataset()

        assertSame(dataset, result)
        assertEquals(1, reader.readCount)
    }

    @Test
    fun rejectsAssetWhoseBytesDoNotMatchManifestDigest() {
        val reader = FakeAssetReader(mapOf(path to "changed bytes".toByteArray()))

        val result = VerifiedIshiharaDatasetRepository(
            fixtureDataset(),
            reader
        ).loadVerifiedDataset()

        assertNull(result)
    }

    @Test
    fun rejectsMissingAsset() {
        val reader = FakeAssetReader(emptyMap())

        val result = VerifiedIshiharaDatasetRepository(
            fixtureDataset(),
            reader
        ).loadVerifiedDataset()

        assertNull(result)
    }

    @Test
    fun rejectsEmptyAssetEvenIfManifestContainsItsDigest() {
        val emptyBytes = byteArrayOf()
        val dataset = fixtureDataset(assetDigest = sha256(emptyBytes))
        val reader = FakeAssetReader(mapOf(path to emptyBytes))

        val result = VerifiedIshiharaDatasetRepository(dataset, reader).loadVerifiedDataset()

        assertNull(result)
    }

    @Test
    fun rejectsMissingCandidateWithoutReadingAssets() {
        val reader = FakeAssetReader(mapOf(path to fixtureBytes))

        val result = VerifiedIshiharaDatasetRepository(null, reader).loadVerifiedDataset()

        assertNull(result)
        assertEquals(0, reader.readCount)
    }

    @Test
    fun rejectsUnreviewedMetadataBeforeReadingAssets() {
        val reader = FakeAssetReader(mapOf(path to fixtureBytes))
        val dataset = fixtureDataset(rightsConfirmed = false)

        val result = VerifiedIshiharaDatasetRepository(dataset, reader).loadVerifiedDataset()

        assertNull(result)
        assertEquals(0, reader.readCount)
    }

    @Test
    fun rejectsTraversalPathBeforeReadingAssets() {
        val reader = FakeAssetReader(mapOf("../outside.bin" to fixtureBytes))
        val dataset = fixtureDataset(assetPath = "ishihara/../outside.bin")

        val result = VerifiedIshiharaDatasetRepository(dataset, reader).loadVerifiedDataset()

        assertNull(result)
        assertEquals(0, reader.readCount)
    }

    @Test
    fun rejectsReaderFailureWithoutExposingPartialDataset() {
        val reader = FakeAssetReader(emptyMap(), fail = true)

        val result = VerifiedIshiharaDatasetRepository(
            fixtureDataset(),
            reader
        ).loadVerifiedDataset()

        assertNull(result)
    }

    private fun fixtureDataset(
        assetPath: String = path,
        assetDigest: String = fixtureDigest,
        rightsConfirmed: Boolean = true
    ) = IshiharaDataset(
        id = "unit-test-only",
        sourceTitle = "UNIT TEST FIXTURE — NOT A CLINICAL SOURCE",
        edition = "TEST-ONLY-NOT-A-REAL-EDITION",
        licenseReference = "test-only://not-a-license",
        answerKeyReference = "test-only://not-an-answer-key",
        validationReference = "test-only://not-a-validation",
        rightsConfirmedByMaintainer = rightsConfirmed,
        validationConfirmedByMaintainer = true,
        plates = listOf(
            IshiharaPlate(
                id = "fixture-plate",
                imageAssetPath = assetPath,
                assetSha256 = assetDigest,
                answerOptions = listOf("A", "B"),
                acceptedAnswers = setOf("A")
            )
        )
    )

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = "0123456789abcdef"
        return buildString(digest.size * 2) {
            digest.forEach { byte ->
                val value = byte.toInt() and 0xff
                append(hex[value ushr 4])
                append(hex[value and 0x0f])
            }
        }
    }

    private class FakeAssetReader(
        private val assets: Map<String, ByteArray>,
        private val fail: Boolean = false
    ) : IshiharaAssetReader {
        var readCount: Int = 0
            private set

        override fun readBundledAsset(relativePath: String): ByteArray? {
            readCount += 1
            if (fail) throw IllegalStateException("Synthetic reader failure")
            return assets[relativePath]
        }
    }
}
