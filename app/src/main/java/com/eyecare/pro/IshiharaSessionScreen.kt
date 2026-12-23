package com.eyecare.pro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Interactive presentation for an already validated Ishihara session.
 *
 * The caller must provide the actual licensed plate renderer. This composable
 * never generates artwork, guesses plate content, or loads arbitrary paths.
 * Do not construct a ViewModel with a synthetic pack in production.
 */
@Composable
fun IshiharaSessionScreen(
    viewModel: IshiharaViewModel,
    plateContent: @Composable (plateId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = viewModel.uiState
    var answer by remember(state.activePlateId) { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tes persepsi warna", style = MaterialTheme.typography.headlineSmall)

        when {
            state.unavailableReason != null -> {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Tes belum tersedia", style = MaterialTheme.typography.titleMedium)
                        Text(state.unavailableReason)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Paket pelat resmi, izin distribusi, edisi yang sesuai, " +
                                "dan validasi tampilan harus tersedia sebelum sesi dapat dimulai."
                        )
                    }
                }
            }

            state.isCompleted -> {
                val summary = requireNotNull(state.summary)
                Text("Sesi selesai", style = MaterialTheme.typography.titleLarge)
                Text("Jawaban sesuai kunci materi: ${summary.identified}")
                Text("Jawaban diberikan: ${summary.answered}")
                Text("Tidak yakin: ${summary.unsure}")
                Text("Dilewati: ${summary.skipped}")
                Text("Total pelat: ${summary.total}")
                Text(
                    "Ringkasan ini hanya deskripsi respons terhadap materi yang digunakan. " +
                        "Bukan diagnosis atau penetapan penglihatan warna normal/abnormal."
                )
            }

            state.isActive -> {
                val plateId = requireNotNull(state.activePlateId)
                Text("Pelat ${state.currentIndex} dari ${state.totalPlates}")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        // Must render only the authorized asset associated with this ID.
                        plateContent(plateId)
                    }
                }
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ishihara-answer"),
                    label = { Text("Jawaban yang terlihat") },
                    singleLine = true
                )
                Button(
                    onClick = {
                        viewModel.submitAnswer(plateId, answer)
                        answer = ""
                    },
                    enabled = answer.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ishihara-submit")
                ) {
                    Text("Kirim jawaban")
                }
                Button(
                    onClick = {
                        viewModel.markUnsure(plateId)
                        answer = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tidak yakin")
                }
                Button(
                    onClick = {
                        viewModel.skip(plateId)
                        answer = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lewati pelat")
                }
            }

            else -> {
                Text("Sesi belum dimulai.")
            }
        }
    }
}
