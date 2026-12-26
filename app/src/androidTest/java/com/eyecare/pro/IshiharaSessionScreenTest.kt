package com.eyecare.pro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class IshiharaSessionScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun navigationEntryPointShowsFailClosedMessage() {
        composeRule.setContent {
            IshiharaScreen()
        }

        composeRule.onNodeWithText("Tes persepsi warna").assertIsDisplayed()
        composeRule.onNodeWithText("Tes belum tersedia").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Materi Ishihara resmi berlisensi belum dipasang."
        ).assertIsDisplayed()
    }
}
