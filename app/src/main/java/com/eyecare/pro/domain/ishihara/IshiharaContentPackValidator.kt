package com.eyecare.pro.domain.ishihara

import java.security.MessageDigest

/**
 * Integrity gate for an externally licensed plate pack.
 *
 * A matching SHA-256 proves only that bytes match the manifest. It does NOT
 * prove ownership, permission to redistribute, clinical validity, or correct
 * color reproduction. Those require independent review.
 */
data class IshiharaPackPlate(
    val id: String,
    val assetPath: String,
    val sha256: String,
    val acceptedAnswers: Set<String>
)

data class IshiharaPackManifest(
    val edition: String,
    val licenseReference: String,
    val plates: List<IshiharaPackPlate>
)

sealed interface IshiharaPackValidation {
    data class Valid(val definitions: List<IshiharaPlateDefinition>) : IshiharaPackValidation
    data class Invalid(val reason: String) : IshiharaPackValidation
}

object IshiharaContentPackValidator {
    private val sha256Pattern = Regex("^[a-fA-F0-9]{64}$")

    /**
     * assetsByPath contains the exact bytes loaded from the packaged assets.
     * All manifest plates must be present and match their declared digest.
     */
    fun validate(
        manifest: IshiharaPackManifest,
        assetsByPath: Map<String, ByteArray>
    ): IshiharaPackValidation {
        if (manifest.edition.isBlank() || manifest.licenseReference.isBlank()) {
            return IshiharaPackValidation.Invalid("Edisi dan referensi lisensi wajib diisi.")
        }
        if (manifest.plates.isEmpty()) {
            return IshiharaPackValidation.Invalid("Paket tidak berisi pelat.")
        }
        if (manifest.plates.any { it.id.isBlank() || it.assetPath.isBlank() } ||
            manifest.plates.map { it.id }.distinct().size != manifest.plates.size ||
            manifest.plates.map { it.assetPath }.distinct().size != manifest.plates.size
        ) {
            return IshiharaPackValidation.Invalid("ID pelat atau path aset kosong/duplikat.")
        }
        if (manifest.plates.any {
                !sha256Pattern.matches(it.sha256) ||
                    it.acceptedAnswers.isEmpty() ||
                    it.acceptedAnswers.any(String::isBlank)
            }
        ) {
            return IshiharaPackValidation.Invalid("Hash atau kunci jawaban tidak valid.")
        }

        val definitions = mutableListOf<IshiharaPlateDefinition>()
        for (plate in manifest.plates) {
            val bytes = assetsByPath[plate.assetPath]
                ?: return IshiharaPackValidation.Invalid("Aset tidak ditemukan: ${plate.assetPath}")
            val actual = sha256(bytes)
            if (!actual.equals(plate.sha256, ignoreCase = true)) {
                return IshiharaPackValidation.Invalid("Checksum tidak cocok: ${plate.assetPath}")
            }
            definitions += IshiharaPlateDefinition(
                id = plate.id,
                acceptedAnswers = plate.acceptedAnswers,
                sourceEdition = manifest.edition,
                licenseReference = manifest.licenseReference,
                contentVerified = true
            )
        }
        return IshiharaPackValidation.Valid(definitions)
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
