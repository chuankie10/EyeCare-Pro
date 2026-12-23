package com.eyecare.pro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.eyecare.pro.domain.ishihara.IshiharaPackValidation
import org.junit.Rule
import org.junit.Test

class IshiharaSessionScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun unavailablePackShowsFailClosedMessage() {
        composeRule.setContent {
            IshiharaSessionScreen(
                viewModel = IshiharaViewModel(
                    IshiharaPackValidation.Invalid("Paket belum berlisensi")
                ),
                plateContent = { }
            )
        }

        composeRule.onNodeWithText("Tes belum tersedia").assertIsDisplayed()
        composeRule.onNodeWithText("Paket belum berlisensi").assertIsDisplayed()
    }
}
