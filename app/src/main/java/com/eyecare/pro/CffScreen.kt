package com.eyecare.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CffScreen(onResult: (Float) -> Unit = {}) {
    var frequency by remember { mutableFloatStateOf(5f) }
    var running by remember { mutableStateOf(false) }
    var flashOn by remember { mutableStateOf(false) }
    var observation by remember { mutableStateOf("BELUM_DIPILIH") }
    var recordedHz by remember { mutableFloatStateOf(0f) }
    var safetyAcknowledged by remember { mutableStateOf(false) }
    val displayRefreshRateHz = LocalView.current.display?.refreshRate
    val theoreticalCeilingHz = com.eyecare.pro.domain.flicker.FlickerSamplingLimits
        .theoreticalNyquistCeilingHz(displayRefreshRateHz, 30f)
    val maxSelectableHz = minOf(30, theoreticalCeilingHz ?: 0)
    val canRun = safetyAcknowledged && maxSelectableHz >= 5
    val halfCycleMs = CffStimulusTiming.halfCycleMillis(frequency)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) running = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(maxSelectableHz) {
        if (maxSelectableHz >= 5 && frequency > maxSelectableHz) {
            frequency = maxSelectableHz.toFloat()
        }
    }

    LaunchedEffect(running, halfCycleMs) {
        if (!running) {
            flashOn = false
        } else {
            while (true) {
                flashOn = !flashOn
                delay(halfCycleMs)
            }
        }
    }

    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Eksperimen kedip (CFF)", style = MaterialTheme.typography.headlineSmall)
        Text("Tujuan: mengamati kapan kedipan mulai tampak menyatu menjadi cahaya stabil. Ini eksperimen persepsi, bukan pemeriksaan penyakit atau tes baku klinis.")
        Text("Refresh rate terdeteksi: " + (displayRefreshRateHz?.let { String.format(Locale.getDefault(), "%.1f Hz", it) } ?: "tidak tersedia") + ". Batas teoritis Nyquist: " + (theoreticalCeilingHz?.let { "$it Hz" } ?: "tidak dapat dihitung") + ". Ini bukan pengukuran cahaya aktual panel.")
        Row {
            Checkbox(checked = safetyAcknowledged, onCheckedChange = { checked ->
                safetyAcknowledged = checked
                if (!checked) running = false
            }, enabled = !running)
            Text("Saya tidak memiliki epilepsi/riwayat kejang fotosensitif dan akan segera berhenti bila tidak nyaman.")
        }
        if (maxSelectableHz < 5) Text("Perangkat tidak melaporkan refresh rate yang memadai. Stimulus dinonaktifkan.", color = MaterialTheme.colorScheme.error)
        Text("Panduan mulai dari awal", style = MaterialTheme.typography.titleMedium)
        Text("1. Istirahatkan mata dan duduk nyaman. Jangan lakukan bila sensitif terhadap cahaya, memiliki riwayat kejang yang dipicu kilatan, atau merasa tidak nyaman.\n2. Mulai dari 5 Hz. Amati bidang di bawah.\n3. Naikkan frekuensi perlahan, misalnya 1–2 Hz setiap langkah. Jangan mengejar angka tertentu.\n4. Catat saat kedipan terasa menyatu, masih berkedip, atau Anda tidak yakin. Hentikan jika pusing, sakit kepala, mual, atau mata tidak nyaman.")
        Box(
            modifier = Modifier.fillMaxWidth().height(180.dp)
                .background(if (running && flashOn) Color.White else Color.Black, RoundedCornerShape(16.dp))
        )
        Text("Frekuensi target: ${String.format(Locale.getDefault(), "%.0f", frequency)} Hz", style = MaterialTheme.typography.titleLarge)
        Slider(value = frequency.coerceIn(5f, maxOf(5, maxSelectableHz).toFloat()), onValueChange = { frequency = it }, valueRange = 5f..maxOf(5, maxSelectableHz).toFloat(), steps = (maxSelectableHz - 6).coerceAtLeast(0), enabled = !running && maxSelectableHz >= 5)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { running = !running }, enabled = running || canRun) {
                Text(if (running) "Hentikan" else "Mulai pada frekuensi ini")
            }
            OutlinedButton(enabled = !running && frequency < maxSelectableHz, onClick = { frequency = (frequency + 1f).coerceAtMost(maxSelectableHz.toFloat()) }) { Text("+1 Hz") }
            OutlinedButton(enabled = !running && frequency > 5f, onClick = { frequency = (frequency - 1f).coerceAtLeast(5f) }) { Text("-1 Hz") }
        }
        Text("Apa yang Anda lihat saat frekuensi ini?", style = MaterialTheme.typography.titleMedium)
        listOf(
            "BERKEDIP" to "Masih terlihat berkedip",
            "MENYATU" to "Terlihat menyatu / stabil",
            "TIDAK_YAKIN" to "Tidak yakin / sulit diamati"
        ).forEach { (value, label) ->
            OutlinedButton(
                enabled = !running,
                onClick = { observation = value },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (observation == value) "✓ $label" else label) }
        }
        Button(
            enabled = !running && observation != "BELUM_DIPILIH",
            onClick = { recordedHz = frequency; onResult(frequency) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan catatan pengamatan") }
        if (recordedHz > 0f) {
            Text("Catatan terakhir: ${String.format(Locale.getDefault(), "%.0f", recordedHz)} Hz — " + when (observation) {
                "MENYATU" -> "dilaporkan tampak stabil"
                "BERKEDIP" -> "dilaporkan masih berkedip"
                else -> "pengamatan tidak pasti"
            })
        }
        Text("Cara memahami hasil", style = MaterialTheme.typography.titleMedium)
        Text("Frekuensi lebih tinggi berarti layar berganti terang–gelap lebih cepat; bukan berarti mata Anda bekerja lebih cepat. Jika pada frekuensi yang makin tinggi kedipan masih terlihat, itu hanya laporan persepsi pada perangkat dan kondisi saat itu. Jika kedipan tampak menyatu pada frekuensi lebih rendah, itu juga bukan bukti gangguan. Jika bidang terasa berhenti berkedip, biasanya Anda sedang mencapai efek penyatuan persepsi pada stimulus tersebut—bukan berarti fungsi mata berhenti atau ada penyakit. Tidak ada target Hz universal untuk menyatakan mata normal atau sakit.")
        Text("Tindak lanjut yang aman", style = MaterialTheme.typography.titleMedium)
        Text("Jika mata lelah setelah layar, hentikan tes, istirahat, berkedip secara sadar, dan gunakan aturan 20-20-20. Jangan mencoba terapi kilatan atau mengejar angka CFF tertentu. Bila keluhan menetap, penglihatan buram/ganda, nyeri, atau sakit kepala berulang, jadwalkan pemeriksaan dokter mata.")
        Text("Ponsel tidak dapat menjamin frekuensi kilatan aktual: refresh rate, frame pacing Android, PWM, kecerahan, dan panel layar memengaruhi stimulus. Batas Nyquist hanya batas sampling teoritis; loop delay coroutine tidak tersinkronisasi ke VSYNC dan bukan alat ukur optik. Karena itu angka ini tidak boleh dipakai untuk diagnosis, terapi, atau keputusan rujukan sendirian. Bila ada kilatan cahaya baru di penglihatan, banyak floaters baru, bayangan seperti tirai, atau kehilangan penglihatan mendadak, cari pertolongan mata segera; jangan mengulang tes.")
    }
}
