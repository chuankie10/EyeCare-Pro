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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eyecare.pro.domain.cff.CffStimulusTiming
import com.eyecare.pro.domain.cff.FlickerPerception
import com.eyecare.pro.presentation.cff.CffViewModel
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private const val MAX_TRIAL_DURATION_MILLIS = 10_000L
private const val REFRESH_RATE_CHANGE_TOLERANCE_HZ = 0.05f

@Composable
fun CffScreen(
    displayRefreshRateHz: Float = 0f,
    onResult: (com.eyecare.pro.domain.cff.CffObservation) -> Unit = {},
    viewModel: CffViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val reportedRefreshRate = displayRefreshRateHz.takeIf { it.isFinite() && it > 0f }
    val maxFrequencyHz = remember(reportedRefreshRate) {
        reportedRefreshRate?.let { CffStimulusTiming.maxAlternatingFrequencyHz(it) } ?: 0f
    }
    val canRun = reportedRefreshRate != null && maxFrequencyHz >= 5f

    // Track the raw reported rate, not only the capped theoretical maximum.
    // For example, 120 -> 144 Hz leaves the app cap at 60 Hz but changes frame cadence.
    LaunchedEffect(reportedRefreshRate) {
        viewModel.updateDisplayRefreshRate(reportedRefreshRate)
    }
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                // Cancel as soon as the Activity pauses; ON_STOP is a second defensive boundary.
                viewModel.cancelSession()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.cancelSession()
        }
    }

    LaunchedEffect(state.trialId, state.isRunning) {
        if (state.isRunning) {
            delay(MAX_TRIAL_DURATION_MILLIS)
            viewModel.stopAutomatically(state.trialId)
        }
    }

    var flashOn by remember { mutableStateOf(false) }
    val stimulusFrequencyHz = if (state.isRunning) {
        state.lastStimulusFrequencyHz ?: state.targetFrequencyHz
    } else {
        state.targetFrequencyHz
    }
    val halfCycleNanos = remember(stimulusFrequencyHz) {
        CffStimulusTiming.halfCycleNanos(stimulusFrequencyHz)
    }
    val expectedDisplayFrameIntervalNanos = remember(reportedRefreshRate) {
        reportedRefreshRate?.let {
            CffStimulusTiming.expectedDisplayFrameIntervalNanos(it)
        } ?: 0L
    }
    LaunchedEffect(state.trialId, state.isRunning, halfCycleNanos, reportedRefreshRate) {
        if (!state.isRunning) {
            flashOn = false
            return@LaunchedEffect
        }
        if (reportedRefreshRate == null) {
            flashOn = false
            viewModel.updateDisplayRefreshRate(null)
            return@LaunchedEffect
        }

        // Fail closed on a display-mode change. This guard runs before another
        // frame is presented, while the ViewModel also discards the active trial.
        val stimulusRefreshRateHz = state.lastStimulusRefreshRateHz
        if (
            stimulusRefreshRateHz == null ||
            abs(stimulusRefreshRateHz - reportedRefreshRate) >
                REFRESH_RATE_CHANGE_TOLERANCE_HZ
        ) {
            flashOn = false
            viewModel.updateDisplayRefreshRate(reportedRefreshRate)
            return@LaunchedEffect
        }

        var lastFrameNanos: Long? = null
        var accumulatedNanos = 0L
        while (true) {
            val frameTimeNanos = withFrameNanos { it }
            val previousFrameNanos = lastFrameNanos
            if (previousFrameNanos == null) {
                lastFrameNanos = frameTimeNanos
                continue
            }

            val frameDeltaNanos = frameTimeNanos - previousFrameNanos
            lastFrameNanos = frameTimeNanos
            if (!CffStimulusTiming.isFrameIntervalWithinTolerance(
                    frameDeltaNanos = frameDeltaNanos,
                    halfCycleNanos = halfCycleNanos,
                    expectedDisplayFrameIntervalNanos = expectedDisplayFrameIntervalNanos
                )
            ) {
                flashOn = false
                viewModel.stopForUnreliableFrameTiming(state.trialId)
                break
            }

            val phase = CffStimulusTiming.advanceFramePhase(
                accumulatedNanos = accumulatedNanos,
                frameDeltaNanos = frameDeltaNanos,
                halfCycleNanos = halfCycleNanos
            )
            accumulatedNanos = phase.remainderNanos
            if (phase.shouldToggle) flashOn = !flashOn
        }
    }

    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Eksperimen CFF / FFF", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Atur frekuensi target, amati bidang hitam-putih, lalu catat persepsi Anda. " +
                "Ini hanya eksperimen subjektif, bukan pengukuran CFF klinis."
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(180.dp).background(
                if (state.isRunning && flashOn) Color.White else Color.Black,
                RoundedCornerShape(16.dp)
            )
        )
        Text(
            "Refresh rate yang dilaporkan perangkat: " +
                (reportedRefreshRate?.let { String.format(Locale.ROOT, "%.1f Hz", it) } ?: "tidak tersedia")
        )
        Text(
            if (reportedRefreshRate != null) {
                "Batas teoritis pergantian hitam-putih: " +
                    String.format(Locale.ROOT, "%.1f Hz", maxFrequencyHz)
            } else {
                "Batas teoritis pergantian hitam-putih: tidak dapat dihitung."
            }
        )
        if (canRun) {
            Text(
                "Frekuensi target aplikasi: " +
                    String.format(Locale.ROOT, "%.1f Hz", stimulusFrequencyHz)
            )
            if (maxFrequencyHz > 5f) {
                Slider(
                    value = state.targetFrequencyHz.coerceIn(5f, maxFrequencyHz),
                    onValueChange = viewModel::setTargetFrequency,
                    valueRange = 5f..maxFrequencyHz,
                    enabled = !state.isRunning && !state.awaitingObservation
                )
            }
        } else if (reportedRefreshRate == null) {
            Text(
                "Refresh rate perangkat tidak dapat dibaca; stimulasi dinonaktifkan.",
                color = MaterialTheme.colorScheme.error
            )
        } else {
            Text(
                "Refresh rate perangkat terlalu rendah untuk rentang eksperimen ini.",
                color = MaterialTheme.colorScheme.error
            )
        }
        Text(
            "Peringatan keselamatan: jangan jalankan stimulasi berkedip jika Anda memiliki " +
                "epilepsi atau riwayat kejang yang dipicu cahaya. Jika Anda memiliki riwayat " +
                "tersebut atau tidak yakin, jangan lanjutkan. Hentikan segera jika pusing, " +
                "mual, sakit kepala, atau tidak nyaman. Setiap percobaan dibatasi maksimal 10 detik."
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                modifier = Modifier.testTag("cff-warning-acknowledgement"),
                checked = state.warningAcknowledged,
                onCheckedChange = viewModel::setWarningAcknowledged,
                enabled = !state.isRunning && !state.awaitingObservation
            )
            Text("Saya telah membaca peringatan keselamatan.")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                modifier = Modifier.testTag("cff-no-known-photosensitivity-risk"),
                checked = state.noKnownPhotosensitivityRiskConfirmed,
                onCheckedChange = viewModel::setNoKnownPhotosensitivityRiskConfirmed,
                enabled = !state.isRunning && !state.awaitingObservation
            )
            Text("Saya tidak memiliki epilepsi atau riwayat kejang akibat cahaya.")
        }
        Button(
            enabled = canRun && state.warningAcknowledged &&
                state.noKnownPhotosensitivityRiskConfirmed && !state.isRunning &&
                !state.awaitingObservation,
            onClick = { reportedRefreshRate?.let { viewModel.start(it) } }
        ) { Text("Mulai stimulasi") }
        OutlinedButton(
            enabled = state.isRunning,
            onClick = viewModel::stop
        ) { Text("Hentikan stimulasi") }

        state.statusMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
        }

        if (state.awaitingObservation) {
            Text(
                "Apa yang Anda lihat pada target " +
                    String.format(Locale.ROOT, "%.1f Hz", state.lastStimulusFrequencyHz ?: 0f) + "?"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    viewModel.recordObservation(FlickerPerception.STILL_VISIBLE)?.let(onResult)
                }) { Text("Masih berkedip") }
                OutlinedButton(onClick = {
                    viewModel.recordObservation(FlickerPerception.APPEARS_FUSED)?.let(onResult)
                }) { Text("Tampak menyatu") }
            }
            OutlinedButton(onClick = {
                viewModel.recordObservation(FlickerPerception.UNCERTAIN)?.let(onResult)
            }) { Text("Tidak yakin") }
        }
        state.lastObservation?.let { observation ->
            Text(
                "Catatan lokal: target " +
                    String.format(Locale.ROOT, "%.1f", observation.requestedFrequencyHz) +
                    " Hz; " + observation.perception.displayLabel.lowercase(Locale.ROOT) + "."
            )
        }
        Text(
            "Batas penting: pergantian hanya dijadwalkan pada frame Compose. Pada layar 60 Hz, " +
                "batas teoritis pola hitam-putih adalah sekitar 30 Hz; layar 90/120 Hz memiliki " +
                "batas teoritis berbeda. Jika jeda antar-frame melebihi toleransi setengah-siklus " +
                "target atau 1,5 kali interval frame yang diperkirakan, percobaan dibatalkan dan " +
                "tidak dicatat. Perubahan mode refresh rate selama percobaan juga membatalkan " +
                "percobaan, bahkan jika batas teoritis aplikasi tetap sama. Frame yang terlewat, refresh rate " +
                "adaptif, PWM, kecerahan, panel, mode hemat daya, dan beban sistem tetap dapat " +
                "mengubah stimulus sebenarnya. Nilai target bukan frekuensi fisik yang terukur, " +
                "bukan ambang klinis, dan tidak boleh digunakan sendirian untuk menyimpulkan " +
                "kelelahan mata.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}
