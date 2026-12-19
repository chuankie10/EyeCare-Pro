package com.eyecare.pro.domain.ishihara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.security.MessageDigest

class IshiharaSessionFlowTest {
    private fun verifiedPack(): IshiharaPackValidation {
        val assets = mapOf(
            "plates/a.bin" to "a".toByteArray(),
            "plates/b.bin" to "b".toByteArray(),
            "plates/c.bin" to "c".toByteArray()
        )
        fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }

        val manifest = IshiharaPackManifest(
            edition = "licensed-edition-reference",
            licenseReference = "license-reference",
            plates = listOf(
                IshiharaPackPlate("a", "plates/a.bin", digest(assets.getValue("plates/a.bin")), setOf("12")),
                IshiharaPackPlate("b", "plates/b.bin", digest(assets.getValue("plates/b.bin")), setOf("8")),
                IshiharaPackPlate("c", "plates/c.bin", digest(assets.getValue("plates/c.bin")), setOf("6"))
            )
        )
        return IshiharaContentPackValidator.validate(manifest, assets)
    }

    @Test fun startsAtFirstPlateOnlyAfterPackValidation() {
        val flow = IshiharaSessionFlow.create(verifiedPack())
        assertNotNull(flow)
        assertEquals(IshiharaFlowState.Active("a", 0, 3), flow!!.state)
    }

    @Test fun invalidPackCannotStart() {
        assertNull(IshiharaSessionFlow.create(IshiharaPackValidation.Invalid("not licensed")))
    }

    @Test fun answerUnsureAndSkipProduceDescriptiveSummary() {
        val flow = IshiharaSessionFlow.create(verifiedPack())!!
        flow.answer("12")
        flow.unsure()
        val finalState = flow.skip()

        val completed = finalState as IshiharaFlowState.Completed
        assertEquals(1, completed.summary.identified)
        assertEquals(1, completed.summary.answered)
        assertEquals(3, completed.summary.total)
        assertEquals(1, completed.summary.unsure)
        assertEquals(1, completed.summary.skipped)
    }

    @Test fun cannotSubmitAfterCompletion() {
        val flow = IshiharaSessionFlow.create(verifiedPack())!!
        flow.answer("12")
        flow.answer("8")
        flow.skip()
        assertThrows(IllegalStateException::class.java) { flow.skip() }
    }

    @Test fun blankAnswerMustUseUnsureOrSkip() {
        val flow = IshiharaSessionFlow.create(verifiedPack())!!
        assertThrows(IllegalArgumentException::class.java) { flow.answer("   ") }
    }
}
