package com.eyecare.pro.domain.ishihara

/**
 * One interactive session over an already integrity-checked content pack.
 * This flow is descriptive only; it does not establish clinical validity.
 */
sealed interface IshiharaFlowState {
    data class Active(
        val plateId: String,
        val index: Int,
        val total: Int
    ) : IshiharaFlowState

    data class Completed(
        val summary: IshiharaFlowSummary
    ) : IshiharaFlowState
}

data class IshiharaFlowSummary(
    val identified: Int,
    val answered: Int,
    val total: Int,
    val unsure: Int,
    val skipped: Int
)

class IshiharaSessionFlow private constructor(
    private val plates: List<IshiharaPlateDefinition>
) {
    private data class RecordedResponse(
        val response: IshiharaResponse,
        val unsure: Boolean,
        val skipped: Boolean
    )

    private val records = mutableListOf<RecordedResponse>()
    private var index = 0

    val state: IshiharaFlowState
        get() = if (index >= plates.size) {
            IshiharaFlowState.Completed(buildSummary())
        } else {
            IshiharaFlowState.Active(
                plateId = plates[index].id,
                index = index,
                total = plates.size
            )
        }

    fun answer(value: String): IshiharaFlowState {
        require(value.isNotBlank()) { "Jawaban kosong gunakan unsure() atau skip()." }
        return record(value.trim(), unsure = false, skipped = false)
    }

    fun unsure(): IshiharaFlowState =
        record("", unsure = true, skipped = false)

    fun skip(): IshiharaFlowState =
        record("", unsure = false, skipped = true)

    private fun record(
        value: String,
        unsure: Boolean,
        skipped: Boolean
    ): IshiharaFlowState {
        check(index < plates.size) { "Sesi sudah selesai." }
        records += RecordedResponse(
            response = IshiharaResponse(plates[index].id, value),
            unsure = unsure,
            skipped = skipped
        )
        index += 1
        return state
    }

    private fun buildSummary(): IshiharaFlowSummary {
        val scoring = IshiharaSessionScorer.evaluate(
            plates = plates,
            responses = records.map { it.response }
        )
        check(scoring is IshiharaSessionResult.DescriptiveSummary) {
            "Materi sesi tidak lagi memenuhi persyaratan penilaian."
        }
        return IshiharaFlowSummary(
            identified = scoring.identified,
            answered = scoring.answered,
            total = scoring.totalPlates,
            unsure = records.count { it.unsure },
            skipped = records.count { it.skipped }
        )
    }

    companion object {
        /** Starts only from a pack that passed the integrity validator. */
        fun create(validation: IshiharaPackValidation): IshiharaSessionFlow? {
            val definitions = (validation as? IshiharaPackValidation.Valid)
                ?.definitions
                ?: return null
            if (definitions.isEmpty()) return null
            if (definitions.any {
                    !it.contentVerified ||
                        it.sourceEdition.isNullOrBlank() ||
                        it.licenseReference.isNullOrBlank() ||
                        it.acceptedAnswers.isEmpty() ||
                        it.acceptedAnswers.any(String::isBlank)
                }
            ) return null
            if (definitions.map { it.id }.distinct().size != definitions.size) return null
            return IshiharaSessionFlow(definitions.toList())
        }
    }
}
