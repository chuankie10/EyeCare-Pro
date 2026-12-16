package com.eyecare.pro.domain.ishihara

import java.util.Locale

/**
 * Metadata for a plate supplied by a separately licensed and validated content pack.
 * This model deliberately contains no generated or bundled pseudo-Ishihara artwork.
 */
data class IshiharaPlateDefinition(
    val id: String,
    val acceptedAnswers: Set<String>,
    val sourceEdition: String?,
    val licenseReference: String?,
    val contentVerified: Boolean
)

data class IshiharaResponse(
    val plateId: String,
    val answer: String
)

sealed interface IshiharaSessionResult {
    data class Unavailable(val reason: String) : IshiharaSessionResult

    /**
     * Descriptive session summary only. It is not a clinical classification,
     * diagnostic score, sensitivity estimate, or validated screening result.
     */
    data class DescriptiveSummary(
        val identified: Int,
        val answered: Int,
        val totalPlates: Int,
        val unanswered: Int
    ) : IshiharaSessionResult
}

object IshiharaSessionScorer {
    fun evaluate(
        plates: List<IshiharaPlateDefinition>,
        responses: List<IshiharaResponse>
    ): IshiharaSessionResult {
        if (plates.isEmpty()) {
            return IshiharaSessionResult.Unavailable("Materi tes belum tersedia.")
        }
        if (plates.any { it.id.isBlank() } ||
            plates.map { it.id }.distinct().size != plates.size
        ) {
            return IshiharaSessionResult.Unavailable("Identitas pelat tidak valid.")
        }
        if (plates.any { plate ->
                !plate.contentVerified ||
                    plate.sourceEdition.isNullOrBlank() ||
                    plate.licenseReference.isNullOrBlank() ||
                    plate.acceptedAnswers.isEmpty() ||
                    plate.acceptedAnswers.any { it.isBlank() }
            }
        ) {
            return IshiharaSessionResult.Unavailable(
                "Materi belum memiliki verifikasi konten, edisi, lisensi, atau kunci jawaban yang valid."
            )
        }
        if (responses.map { it.plateId }.distinct().size != responses.size ||
            responses.any { response -> plates.none { it.id == response.plateId } }
        ) {
            return IshiharaSessionResult.Unavailable("Respons sesi tidak valid.")
        }

        val plateById = plates.associateBy { it.id }
        val answered = responses.filter { it.answer.isNotBlank() }
        val identified = answered.count { response ->
            val normalized = normalize(response.answer)
            plateById.getValue(response.plateId).acceptedAnswers
                .any { normalize(it) == normalized }
        }

        return IshiharaSessionResult.DescriptiveSummary(
            identified = identified,
            answered = answered.size,
            totalPlates = plates.size,
            unanswered = plates.size - answered.size
        )
    }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT)
}
