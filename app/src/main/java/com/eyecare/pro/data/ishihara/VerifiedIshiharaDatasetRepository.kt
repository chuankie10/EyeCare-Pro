package com.eyecare.pro.data.ishihara

import com.eyecare.pro.domain.ishihara.IshiharaDataset
import com.eyecare.pro.domain.ishihara.IshiharaDatasetRepository
import java.security.MessageDigest

/**
 * Fail-closed repository for a future, independently reviewed dataset manifest.
 *
 * Metadata eligibility is necessary but not sufficient: every bundled asset must
 * exist, be non-empty, and match the manifest SHA-256 before the dataset is returned.
 * This verifies byte integrity only; it does not establish clinical validity,
 * display color fidelity, or permission to distribute the material.
 */
class VerifiedIshiharaDatasetRepository(
    private val candidateDataset: IshiharaDataset?,
    private val assetReader: IshiharaAssetReader
) : IshiharaDatasetRepository {

    override fun loadVerifiedDataset(): IshiharaDataset? {
        val candidate = candidateDataset ?: return null
        if (!candidate.isEligibleForUse()) return null

        for (plate in candidate.plates) {
            val bytes = try {
                assetReader.readBundledAsset(plate.imageAssetPath)
            } catch (_: Exception) {
                return null
            } ?: return null

            if (bytes.isEmpty()) return null
            if (!sha256(bytes).equals(plate.assetSha256, ignoreCase = true)) {
                return null
            }
        }

        return candidate
    }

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
}
