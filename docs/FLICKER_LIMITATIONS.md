# Flicker stimulus limitations and device validation

## What the app reports

The CFF screen schedules alternating bright/dark phases on Compose frame callbacks. It uses the display refresh rate reported by Android and a whole number of frame callbacks per half-cycle.

For reported refresh rate R and N frames per half-cycle, the app displays an estimated schedule frequency:

    estimated_hz = R / (2 * N)

N is at least 2. The requested frequency is quantized conservatively upward in frame count, so the estimate does not exceed the requested frequency. The selectable ceiling is additionally capped by the app's configured maximum.

This is a software scheduling estimate only. It does not measure emitted luminance, panel response, PWM, actual VSYNC presentation, compositor drops, or optical modulation. Android frame callbacks do not guarantee that every frame reaches the panel at the expected time. The estimate must not be interpreted as a clinical CFF/FFF threshold, diagnosis, treatment target, or stand-alone fatigue assessment.

## Safety

Do not run flicker experiments in people with epilepsy, a history of photosensitive seizures, or known light sensitivity. Stop immediately for discomfort, dizziness, nausea, headache, or visual symptoms. The acknowledgement checkbox is not medical screening and cannot establish safety.

## Device validation checklist

Record device model, Android version/API, panel mode, reported refresh rate, brightness, adaptive refresh setting, and power mode.

- Verify the stimulus stops when the app goes to background, screen locks, or the activity is destroyed.
- Verify the stimulus stops when the user taps Stop and when the screen is recomposed.
- Repeat at each supported fixed refresh mode; do not assume the requested mode was applied.
- Inspect frame-time traces with Android Studio/Perfetto and record missed or delayed frames.
- If optical frequency is a requirement, measure panel luminance with a suitable photodiode/flicker meter. Screen recording and the Android refresh-rate property are not optical validation.
- Do not compare user observations across devices as if they were standardized clinical measurements.

## Build and unit tests

From the repository root, using the Gradle 8.13 installation configured by CI:

    gradle testDebugUnitTest
    gradle assembleDebug

The pure-domain schedule tests cover common refresh rates, conservative quantization, invalid inputs, and app caps. Passing these tests validates arithmetic only, not display output or clinical validity.
