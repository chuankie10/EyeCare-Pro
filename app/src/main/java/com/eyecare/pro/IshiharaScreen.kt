package com.eyecare.pro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Ishihara entry point remains intentionally unavailable until an authorized,
 * edition-matched and independently verified digital plate pack is supplied.
 * Never substitute procedurally generated pseudo-plates.
 */
@Composable
fun IshiharaScreen() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Pemeriksaan persepsi warna",
            style = MaterialTheme.typography.headlineSmall
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tes Ishihara belum tersedia",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Materi pelat resmi dengan izin distribusi digital, identitas edisi, " +
                        "kunci jawaban yang cocok, dan verifikasi integritas belum dipasang. " +
                        "Untuk mencegah hasil menyesatkan, aplikasi tidak menampilkan pola " +
                        "titik buatan atau menghitung indikasi dari materi pengganti."
                )
            }
        }

        Text(
            text = "Apa yang diperlukan sebelum tes diaktifkan?",
            style = MaterialTheme.typography.titleMedium
        )
        Text("• Izin tertulis untuk penggunaan dan distribusi digital.")
        Text("• Identitas edisi serta pemetaan setiap pelat ke kunci jawaban yang sah.")
        Text("• Pemeriksaan checksum dan kelengkapan paket konten.")
        Text("• Protokol penyajian dan validasi tampilan warna pada perangkat sasaran.")

        Text(
            text = "Pemeriksaan profesional",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            "Tes warna melalui layar ponsel dipengaruhi kalibrasi, gamut, kecerahan, " +
                "filter warna, pencahayaan sekitar, dan karakteristik panel. Jika Anda " +
                "memiliki kekhawatiran tentang penglihatan warna, mintalah pemeriksaan " +
                "kepada dokter mata atau optometris. Perubahan penglihatan warna yang " +
                "mendadak, terutama dengan nyeri atau penurunan penglihatan, perlu " +
                "dinilai tenaga medis segera."
        )

        Text(
            text = "Aplikasi ini bukan alat diagnosis dan tidak dapat menyatakan " +
                "penglihatan warna normal atau abnormal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}
