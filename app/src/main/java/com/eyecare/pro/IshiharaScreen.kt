package com.eyecare.pro

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.eyecare.pro.domain.ishihara.IshiharaPackValidation

/**
 * Navigation entry point for the Ishihara module.
 *
 * Production remains fail-closed until a repository supplies an authorized,
 * edition-matched content pack that passes integrity and independent review.
 * No synthetic or pseudo-Ishihara artwork is generated here.
 */
@Composable
fun IshiharaScreen() {
    val viewModel = remember {
        IshiharaViewModel(
            IshiharaPackValidation.Invalid(
                "Materi Ishihara resmi berlisensi belum dipasang."
            )
        )
    }

    IshiharaSessionScreen(
        viewModel = viewModel,
        // The renderer is never called while the fail-closed state is active.
        // Replace this with the verified asset renderer when licensed content exists.
        plateContent = { }
    )
}
