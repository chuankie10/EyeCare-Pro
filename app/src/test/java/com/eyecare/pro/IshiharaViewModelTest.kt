package com.eyecare.pro

import com.eyecare.pro.domain.ishihara.IshiharaContentPackValidator
import com.eyecare.pro.domain.ishihara.IshiharaPackManifest
import com.eyecare.pro.domain.ishihara.IshiharaPackPlate
import com.eyecare.pro.domain.ishihara.IshiharaPackValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class IshiharaViewModelTest {
    private fun validPack(): IshiharaPackValidation {
        val bytes = "fixture-only-not-an-plate".toByteArray()
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val manifest = IshiharaPackManifest(
            edition = "test-edition",
            licenseReference = "test-license-reference",
            plates = listOf(
                IshiharaPackPlate("p1", "p1.bin", hash, setOf("12")),
                IshiharaPackPlate("p2", "p2.bin", hash, setOf("8"))
            )
        )
        return IshiharaContentPackValidator.validate(
            manifest,
            mapOf("p1.bin" to bytes, "p2.bin" to bytes)
        )
    }

    @Test fun validPackStartsAtFirstPlate() {
        val vm = IshiharaViewModel(validPack())
        assertEquals("p1", vm.uiState.activePlateId)
        assertEquals(1, vm.uiState.currentIndex)
        assertEquals(2, vm.uiState.totalPlates)
    }

    @Test fun invalidPackFailsClosed() {
        val vm = IshiharaViewModel(IshiharaPackValidation.Invalid("missing rights"))
        assertFalse(vm.uiState.isActive)
        assertEquals("missing rights", vm.uiState.unavailableReason)
    }

    @Test fun stalePlateCallbackDoesNotAdvanceOrRecord() {
        val vm = IshiharaViewModel(validPack())
        vm.submitAnswer("p1", "12")
        assertEquals("p2", vm.uiState.activePlateId)
        vm.skip("p1")
        assertEquals("p2", vm.uiState.activePlateId)
        vm.submitAnswer("p2", "8")
        assertTrue(vm.uiState.isCompleted)
        assertEquals(2, vm.uiState.summary?.identified)
        assertEquals(2, vm.uiState.summary?.answered)
    }

    @Test fun blankAnswerDoesNotAdvance() {
        val vm = IshiharaViewModel(validPack())
        vm.submitAnswer("p1", "   ")
        assertEquals("p1", vm.uiState.activePlateId)
    }

    @Test fun completedSessionCannotBeChanged() {
        val vm = IshiharaViewModel(validPack())
        vm.skip("p1")
        vm.skip("p2")
        val summary = vm.uiState.summary
        vm.submitAnswer("p2", "8")
        assertEquals(summary, vm.uiState.summary)
        assertNull(vm.uiState.activePlateId)
    }
}
