package com.eyecare.pro.domain.ishihara

import java.util.Locale

/**
 * Metadata for one plate from a legally obtained, professionally validated edition.
 * The app must not generate substitute pseudo-Ishihara artwork.
 */
data class IshiharaPlate(
    val id: String,
    /** Relative, bundled asset path rooted at ishihara/. */
    val imageAssetPath: String,
    /** SHA-256 of the exact image bytes reviewed for this dataset manifest. */
    val assetSha256: String,
    val answerOptions: List<String>,
    val acceptedAnswers: Set<String>
)

data class IshiharaDataset(
    val id: String,
    val sourceTitle: String,
    /** Exact printed/digital edition identifier; a title alone is insufficient provenance. */
    val edition: String,
    val licenseReference: String,
    val answerKeyReference: String,
    val validationReference: String,
    /**
     * Maintainer review gates only. These flags are not proof by themselves:
     * the referenced license, answer key, and edition-specific validation documents
     * must be retained and independently reviewed before a production repository returns data.
     */
    val rightsConfirmedByMaintainer: Boolean,
    val validationConfirmedByMaintainer: Boolean,
    val plates: List<IshiharaPlate>
) {
    fun isEligibleForUse(): Boolean {
        if (!rightsConfirmedByMaintainer || !validationConfirmedByMaintainer) return false
        if (id.isBlank() || sourceTitle.isBlank() || edition.isBlank()) return false
        if (licenseReference.isBlank() || answerKeyReference.isBlank() || validationReference.isBlank()) {
            return false
        }
        if (plates.isEmpty() || plates.map { it.id }.distinct().size != plates.size) return false

        return plates.all { plate ->
            val normalizedOptions = plate.answerOptions.map { it.trim().lowercase(Locale.ROOT) }
            val normalizedAcceptedAnswers =
                plate.acceptedAnswers.map { it.trim().lowercase(Locale.ROOT) }
            plate.id.isNotBlank() &&
                isSafeBundledAssetPath(plate.imageAssetPath) &&
                SHA256_PATTERN.matches(plate.assetSha256) &&
                normalizedOptions.isNotEmpty() &&
                normalizedOptions.all {
                    it.isNotBlank() && it != IshiharaScoringEngine.UNSURE_ANSWER.lowercase(Locale.ROOT)
                } &&
                normalizedOptions.distinct().size == normalizedOptions.size &&
                normalizedAcceptedAnswers.isNotEmpty() &&
                normalizedAcceptedAnswers.distinct().size == normalizedAcceptedAnswers.size &&
                normalizedAcceptedAnswers.all { it.isNotBlank() && it in normalizedOptions }
        }
    }

    private fun isSafeBundledAssetPath(path: String): Boolean {
        val normalized = path.trim()
        if (!normalized.startsWith("ishihara/") || normalized.contains('\\')) return false
        val segments = normalized.split('/')
        return segments.size >= 3 && segments.all { it.isNotBlank() && it != "." && it != ".." }
    }

    private companion object {
        val SHA256_PATTERN = Regex("[0-9a-fA-F]{64}")
    }
}

enum class IshiharaResponseCompleteness {
    COMPLETE,
    INCOMPLETE
}

/**
 * Raw response summary only. No normal/abnormal or diagnostic classification is derived.
 *
 * COMPLETE means every plate has a recorded response, including an explicit unsure response.
 * A skipped plate is counted as unanswered and makes the record INCOMPLETE.
 */
data class IshiharaScore(
    val correctAnswers: Int,
    val incorrectAnswers: Int,
    val unsureAnswers: Int,
    val unansweredQuestions: Int,
    val totalQuestions: Int
) {
    init {
        require(totalQuestions > 0) { "Total pelat harus lebih dari nol." }
        require(
            correctAnswers >= 0 &&
                incorrectAnswers >= 0 &&
                unsureAnswers >= 0 &&
                unansweredQuestions >= 0
        ) { "Jumlah respons tidak boleh negatif." }
        require(
            correctAnswers + incorrectAnswers + unsureAnswers + unansweredQuestions == totalQuestions
        ) { "Jumlah kategori respons harus sama dengan total pelat." }
    }

    val answeredQuestions: Int
        get() = correctAnswers + incorrectAnswers + unsureAnswers

    val responseCompleteness: IshiharaResponseCompleteness
        get() = if (unansweredQuestions == 0) {
            IshiharaResponseCompleteness.COMPLETE
        } else {
            IshiharaResponseCompleteness.INCOMPLETE
        }
}

object IshiharaScoringEngine {
    const val UNSURE_ANSWER = "__UNSURE__"

    fun score(
        plates: List<IshiharaPlate>,
        answersByPlateId: Map<String, String>
    ): IshiharaScore {
        require(plates.isNotEmpty()) { "Dataset Ishihara tidak boleh kosong." }
        val plateIds = plates.map { it.id }
        require(plateIds.all { it.isNotBlank() }) { "ID pelat wajib diisi." }
        require(plateIds.distinct().size == plateIds.size) { "ID pelat harus unik." }
        require(answersByPlateId.keys.all { it in plateIds }) {
            "Jawaban memuat ID pelat yang tidak ada di dataset."
        }
        require(plates.all { plate ->
            val options = plate.answerOptions.map { it.trim().lowercase(Locale.ROOT) }
            val accepted = plate.acceptedAnswers.map { it.trim().lowercase(Locale.ROOT) }
            options.isNotEmpty() &&
                options.all { it.isNotBlank() && it != UNSURE_ANSWER.lowercase(Locale.ROOT) } &&
                options.distinct().size == options.size &&
                accepted.isNotEmpty() &&
                accepted.distinct().size == accepted.size &&
                accepted.all { it in options }
        }) {
            "Opsi dan kunci jawaban setiap pelat harus konsisten dan tidak memakai token ragu-ragu."
        }

        var correct = 0
        var incorrect = 0
        var unsure = 0
        var unanswered = 0

        plates.forEach { plate ->
            val answer = answersByPlateId[plate.id]?.trim().orEmpty()
            when {
                answer.isEmpty() -> unanswered++
                answer.equals(UNSURE_ANSWER, ignoreCase = true) -> unsure++
                else -> {
                    require(plate.answerOptions.any {
                        it.trim().equals(answer, ignoreCase = true)
                    }) { "Jawaban tidak termasuk opsi untuk pelat ${plate.id}." }
                    if (plate.acceptedAnswers.any {
                            it.trim().equals(answer, ignoreCase = true)
                        }
                    ) {
                        correct++
                    } else {
                        incorrect++
                    }
                }
            }
        }

        return IshiharaScore(
            correctAnswers = correct,
            incorrectAnswers = incorrect,
            unsureAnswers = unsure,
            unansweredQuestions = unanswered,
            totalQuestions = plates.size
        )
    }
}

interface IshiharaDatasetRepository {
    /** Returns content only after licensing, exact-edition, answer-key, asset-integrity, and validation reviews. */
    fun loadVerifiedDataset(): IshiharaDataset?
}
