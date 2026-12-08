# Device validation and clinical-safety plan

Last reviewed: 2026-12-08

## Scope and current implementation

This document describes the repository's current 0.2.0 application, not a claim of clinical validation.

The current README describes:
- ambient-light guidance based on Android `TYPE_LIGHT` (not a calibrated work-plane lux meter);
- an experimental visual flicker exercise that starts at 5 Hz and increases gradually (not a clinical critical-flicker-fusion measurement);
- approximate, user-calibrated face-distance estimation;
- a WorkManager 20-20-20 reminder;
- five original color-dot plates for an educational color-perception simulation.

The color simulation is **not the Ishihara test**. Do not label its plates, score, or outcome as an Ishihara result or as a diagnosis. The official Ishihara module must remain unavailable until the exact edition, lawful digital distribution rights, plate images, answer key, scoring protocol, and display/administration requirements have been documented and reviewed. Do not generate substitute pseudo-Ishihara plates.

## Build configuration verified in the repository

As of this review:
- Android Gradle Plugin: 8.13.2 (`build.gradle.kts`)
- Kotlin Android and Compose plugins: 2.2.21 (`build.gradle.kts`)
- App compileSdk: 36; targetSdk: 36; minSdk: 24 (`app/build.gradle.kts`)
- Java/Kotlin bytecode target: 17
- Compose BOM: 2025.10.01
- CI uses Gradle 8.13 and JDK 17 (`.github/workflows/android-ci.yml`).

Do not substitute version numbers from older status reports. There is no checked-in Gradle wrapper at the path `gradle/wrapper/gradle-wrapper.properties` in the current default branch; CI installs Gradle 8.13. Local builds should therefore use Gradle 8.13 unless a wrapper is added and checked in.

## CI evidence (emulator coverage, not physical-device certification)

Workflow run 47767401006 completed successfully on 2026-12-08. Its jobs report:
- unit tests and debug APK build: success;
- Compose UI tests on Android API 24: success;
- Compose UI tests on Android API 35: success;
- Compose UI tests on Android API 37: success.

These are automated CI/emulator results. They do not establish compatibility with every device vendor, panel, refresh-rate mode, or the newest stable Android release. Re-run CI on every code change and add a current stable Android image when available.

## Physical-device checklist

Record device model, Android version/API, display mode, brightness mode, app commit, and test date for every run.

### General
- [ ] Fresh install and upgrade install
- [ ] Grant/deny/revoke camera and notification permissions
- [ ] Rotation, font scaling, dark/light theme, and accessibility labels
- [ ] Background/foreground, process recreation, battery saver, and low-memory behavior
- [ ] No crash, ANR, or unbounded sensor/camera/work scheduling
- [ ] Verify privacy: no camera frames or face data leave the device

### Flicker exercise (experimental only)
- [ ] Test supported display modes on each physical device; record the mode reported by Android
- [ ] Check frame timestamps/jitter and abort on missed-frame thresholds
- [ ] Stop safely on pause, focus loss, screen-off, and navigation away
- [ ] Rapid stop/restart does not allow stale callbacks to mutate the new run
- [ ] Record PWM/brightness/adaptive-refresh caveats where measurable
- [ ] Do not present the result as a diagnosis or a standalone fatigue measurement

A display refresh rate is not a measurement of emitted optical modulation. For a simple binary on/off pattern, the theoretical Nyquist ceiling is at most half the refresh rate (e.g. 30 cycles/s at 60 Hz), and actual usable frequency may be lower because of frame pacing, compositor behavior, PWM, panel response, and adaptive refresh. Do not report a clinical CFF threshold from this phone-only stimulus.

Avoid flashing/flickering use for people with known photosensitive seizure risk; provide a prominent warning and immediate stop control. Stop at once if discomfort, headache, dizziness, or visual symptoms occur.

### Color-perception simulation / future Ishihara
- [ ] Current original-dot simulation is clearly labelled educational and non-diagnostic
- [ ] Do not map its score to normal/abnormal color vision
- [ ] For any future licensed plate set, verify edition, license, source hashes, image dimensions, color profile, answer key, and protocol
- [ ] Test color management, night light, eye-comfort filters, HDR, brightness, screen protectors, and viewing distance
- [ ] If accurate standardized presentation cannot be assured, show an explicit limitation and do not calculate a clinical interpretation

## Commands

From the repository root, using JDK 17 and Gradle 8.13 (the version installed by CI):

```bash
gradle --version
gradle testDebugUnitTest
gradle assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

For connected tests, attach a device/emulator and use:

```bash
gradle connectedDebugAndroidTest
```

## Release gate

Do not publish a production/release APK as a validated vision-screening or diagnostic product until:
1. licensed and appropriately validated test materials/protocols are obtained;
2. display presentation limitations are assessed and documented;
3. privacy, safety, accessibility, and physical-device test evidence is reviewed;
4. medical/regulatory claims and intended use are reviewed by qualified professionals for target markets.
