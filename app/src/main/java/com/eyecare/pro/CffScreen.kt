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
import androidx.compose.runtime.withFrameNanos
import com.eyecare.pro.domain.flicker.FlickerFrameSchedule
import com.eyecare.pro.domain.flicker.FlickerRunSafety
import java.util.Locale

@Composable
fun CffScreen(onResult: (Float) -> Unit = {}) {
    var frequency by remember { mutableFloatStateOf(5f) }
    var running by remember { mutableStateOf(false) }
    var flashOn by remember { mutableStateOf(false) }
    var observation by remember { mutableStateOf("BELUM_DIPILIH") }
    var recordedHz by remember { mutableFloatStateOf(0f) }
    var safetyAcknowledged by remember { mutableStateOf(false) }
    var activeSchedule by remember { mutableStateOf<FlickerFrameSchedule?>(null) }

    val displayRefreshRateHz = LocalView.current.display?.refreshRate
    val maxSelectableHz = FlickerFrameSchedule.maximumSelectableHz(displayRefreshRateHz, 30f) ?: 0
    val schedule = FlickerFrameSchedule.create(displayRefreshRateHz, frequency, 30f)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                running = false
                flashOn = false
                activeSchedule = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(maxSelectableHz) {
        if (maxSelectableHz >= 5 && frequency > maxSelectableHz) {
            frequency = maxSelectableHz.toFloat()
        }
    }

    // Toggle only on Compose frame callbacks, never on a wall-clock delay.
    // This improves frame alignment but does not measure optical output or guarantee VSYNC.
    LaunchedEffect(running, schedule) {
        flashOn = false
        if (running) {
            // A display-mode/refresh-rate change invalidates the active schedule.
            if (schedule == null || activeSchedule != schedule) {
                running = false
                activeSchedule = null
                return@LaunchedEffect
            }

            var framesElapsed = 0
            var startFrameNanos: Long? = null
            while (running) {
                val frameNanos = withFrameNanos { it }
                val startedAt = startFrameNanos ?: frameNanos.also {
                    startFrameNanos = it
                }
                if (FlickerRunSafety.shouldStop(startedAt, frameNanos)) {
                    running = false
                    flashOn = false
                    activeSchedule = null
                    break
                }
                framesElapsed += 1
                if (framesElapsed >= schedule.framesPerHalfCycle) {
                    framesElapsed = 0
                    flashOn = !flashOn
                }
            }
        }
    }

    val sliderMax = maxOf(5, maxSelectableHz).toFloat()
    val canRun = safetyAcknowledged && schedule != null && maxSelectableHz >= 5

    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Eksperimen kedip (CFF)", style = MaterialTheme.typography.headlineSmall)
        Text("Tujuan: mengamati kapan kedipan mulai tampak menyatu menjadi cahaya stabil. Ini eksperimen persepsi, bukan pemeriksaan penyakit atau tes baku klinis.")
        Text(
            "Refresh rate terdeteksi: " +
                (displayRefreshRateHz?.let { String.format(Locale.getDefault(), "%.1f Hz", it) } ?: "tidak tersedia") +
                ". Batas aplikasi untuk penjadwalan minimal dua frame per fase: " +
                (if (maxSelectableHz > 0) "$maxSelectableHz Hz" else "tidak dapat dihitung") +
                ". Estimasi jadwal saat ini: " +
                (schedule?.let { String.format(Locale.getDefault(), "%.2f Hz", it.estimatedFrequencyHz) } ?: "tidak tersedia") +
                ". Semua angka berasal dari refresh rate yang dilaporkan Android, bukan pengukuran cahaya panel."
        )
        Row {
            Checkbox(
                checked = safetyAcknowledged,
                onCheckedChange = { checked ->
                    safetyAcknowledged = checked
                    if (!checked) running = false
                },
                enabled = !running
            )
            Text("Saya tidak memiliki epilepsi/riwayat kejang fotosensitif dan akan segera berhenti bila tidak nyaman.")
        }
        if (maxSelectableHz < 5) {
            Text("Perangkat tidak melaporkan refresh rate yang memadai untuk rentang eksperimen ini. Stimulus dinonaktifkan.", color = MaterialTheme.colorScheme.error)
        }
        Text("Batas stimulus otomatis: maksimal 10 detik per percobaan. Hentikan lebih cepat bila muncul rasa tidak nyaman.", style = MaterialTheme.typography.bodyMedium)
        Text("Panduan mulai dari awal", style = MaterialTheme.typography.titleMedium)
        Text("1. Istirahatkan mata dan duduk nyaman. Jangan lakukan bila sensitif terhadap cahaya atau memiliki riwayat kejang yang dipicu kilatan.\n2. Mulai dari 5 Hz. Amati bidang di bawah.\n3. Naikkan frekuensi perlahan. Jangan mengejar angka tertentu.\n4. Catat saat kedipan terasa menyatu, masih berkedip, atau Anda tidak yakin. Hentikan jika pusing, sakit kepala, mual, atau mata tidak nyaman.")
        Box(
            modifier = Modifier.fillMaxWidth().height(180.dp)
                .background(if (running && flashOn) Color.White else Color.Black, RoundedCornerShape(16.dp))
        )
        Text("Frekuensi target: ${String.format(Locale.getDefault(), "%.0f", frequency)} Hz", style = MaterialTheme.typography.titleLarge)
        Slider(
            value = frequency.coerceIn(5f, sliderMax),
            onValueChange = { frequency = it },
            valueRange = 5f..sliderMax,
            steps = (maxSelectableHz - 6).coerceAtLeast(0),
            enabled = !running && maxSelectableHz >= 5
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (running) {
                        running = false
                        flashOn = false
                        activeSchedule = null
                    } else {
                        activeSchedule = schedule
                        running = true
                    }
                },
                enabled = running || canRun
            ) {
                Text(if (running) "Hentikan" else "Mulai pada frekuensi ini")
            }
            OutlinedButton(
                enabled = !running && frequency < maxSelectableHz,
                onClick = { frequency = (frequency + 1f).coerceAtMost(maxSelectableHz.toFloat()) }
            ) { Text("+1 Hz") }
            OutlinedButton(
                enabled = !running && frequency > 5f,
                onClick = { frequency = (frequency - 1f).coerceAtLeast(5f) }
            ) { Text("-1 Hz") }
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
            onClick = { recordedHz = schedule?.estimatedFrequencyHz ?: frequency; onResult(recordedHz) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan catatan pengamatan") }
        if (recordedHz > 0f) {
            Text("Catatan terakhir: ${String.format(Locale.getDefault(), "%.2f", recordedHz)} Hz (estimasi jadwal) — " + when (observation) {
                "MENYATU" -> "dilaporkan tampak stabil"
                "BERKEDIP" -> "dilaporkan masih berkedip"
                else -> "pengamatan tidak pasti"
            })
        }
        Text("Cara memahami hasil", style = MaterialTheme.typography.titleMedium)
        Text("Frekuensi lebih tinggi berarti layar berganti terang–gelap lebih cepat; bukan berarti mata Anda bekerja lebih cepat. Catatan ini hanya laporan persepsi pada perangkat dan kondisi saat itu. Tidak ada target Hz universal untuk menyatakan mata normal atau sakit.")
        Text("Tindak lanjut yang aman", style = MaterialTheme.typography.titleMedium)
        Text("Jika mata lelah setelah layar, hentikan tes dan istirahat. Jangan mencoba terapi kilatan atau mengejar angka CFF tertentu. Bila keluhan menetap, penglihatan buram/ganda, nyeri, atau sakit kepala berulang, jadwalkan pemeriksaan dokter mata.")
        Text("Stimulus dijadwalkan pada callback frame Compose dengan jumlah frame bulat per fase. Ini lebih selaras dengan frame aplikasi daripada coroutine delay, tetapi bukan sinkronisasi optik/VSYNC yang terjamin. Refresh rate, frame pacing Android, PWM, kecerahan, adaptive refresh, compositor, dan panel layar memengaruhi stimulus. Estimasi frekuensi tidak boleh dipakai untuk diagnosis, terapi, atau keputusan rujukan sendirian. Bila ada kilatan cahaya baru di penglihatan, banyak floaters baru, bayangan seperti tirai, atau kehilangan penglihatan mendadak, cari pertolongan mata segera; jangan mengulang tes.")
    }
}
