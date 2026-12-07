# EyeCare Pro — Device Validation Plan

This document separates automated compatibility evidence from physical-device and clinical validation. Passing CI does not establish clinical validity.

## Current automated baseline

The last verified workflow for the development branch is Android CI run [#277](https://github.com/chuankie10/EyeCare-Pro/actions/runs/47487344017), head commit `00c9802e698738aecb0ac1f6c66f25ce888e55dd`, completed 5 December 2026.

- Kotlin unit tests and debug/instrumentation APK builds: passed.
- Compose UI tests: API 24, API 35, and API 37 each passed (3 tests per emulator).
- Native 16 KB alignment pre-check: passed.
- This is emulator evidence only. It does not replace physical-device testing.
- The debug artifact is temporary and is not a production release.

## Reproduce the build

Requirements: JDK 17, Android SDK Platform 37.0, Build Tools 36.0.0, and an Android device/emulator for instrumentation tests.

```bash
./gradlew --version
./gradlew testDebugUnitTest
./gradlew assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

On Windows, use `gradlew.bat`. The app currently uses minSdk 24, compileSdk 37, and targetSdk 36. Do not raise targetSdk to 37 solely because API 37 emulator tests pass; target-behavior changes require separate validation.

## Physical-device test matrix

Record device model, Android version/API, build fingerprint, display mode, reported refresh rate, battery mode, test date, and result for every run.

| Coverage | Required checks |
|---|---|
| Android 7.0 / API 24 | Install, cold launch, navigation, rotation, process recreation, permissions, sensor absence handling |
| Android 12 / API 31+ | Camera permission flow, notification permission behavior on newer releases, background/foreground lifecycle |
| Newest supported Android | Install/update, target-SDK behavior, edge-to-edge/insets, navigation, rotation, process recreation |
| Display modes | Test only modes the device actually exposes (nominal 60/90/120 Hz); do not infer a mode from the model name |
| Accessibility | Large font/display size, TalkBack, contrast, touch target reachability |
| Power/lifecycle | Battery saver, adaptive refresh, screen lock, Home/app switch, thermal load |

### CFF/FFF safety and integrity checks

Do not run flicker stimulation on a person with epilepsy, a history of light-triggered seizures, or uncertain photosensitivity risk. Stop immediately if discomfort, dizziness, nausea, or headache occurs. The app's warning/confirmation and 10-second software timeout are safeguards, not a clinically validated protocol.

For each supported display mode:

1. Record Android's reported refresh rate before starting.
2. Confirm the theoretical software alternation cap is no greater than half the reported refresh rate and no greater than the app's 60 Hz cap.
3. Start a trial, then switch display mode if the device permits it. The active trial must be discarded.
4. Introduce ordinary load and verify that a frame interval outside the configured software tolerance cancels the trial and does not permit an observation to be saved.
5. Press Home, lock the screen, or switch apps. The stimulus must stop and must not resume automatically.
6. Rapidly stop and restart. Delayed timeout/frame callbacks from the previous trial must not stop or invalidate the new trial.
7. Confirm the observation retains the refresh-rate metadata from the completed trial, not a later display mode.

The half-refresh-rate limit is theoretical: a black/white alternation needs at least two display refreshes per cycle. Android's reported refresh rate is not a measurement of emitted light. Frame pacing, missed vsync, adaptive refresh, PWM, panel response, brightness, and power modes can alter the physical stimulus. CFF/FFF responses are subjective observations and must not be used alone to diagnose eye fatigue or any medical condition.

### Ishihara content gate

The production repository must remain fail-closed while no licensed and edition-identified material has been approved. Before enabling real plates, retain and independently review:

- documented permission for digital distribution and in-app use;
- exact edition/source identification;
- matching answer key for that exact edition;
- provenance and SHA-256 manifest for each reviewed asset;
- documented validation of image rendering, size, viewing distance, brightness, and color reproduction on supported phone displays;
- clinical/professional review of the intended procedure and interpretation.

A SHA-256 match verifies file integrity only. It does not prove ownership, license, clinical validity, or color fidelity. Unit-test fixtures are synthetic software fixtures and must never be displayed or described as Ishihara examination plates. Until all gates pass, the UI must say the test material is unavailable and must not produce normal/abnormal classifications or diagnosis.

## Release gate

Do not publish a production/release APK until:

- the full CI workflow passes on the exact release commit;
- the physical-device matrix above is recorded;
- Ishihara remains unavailable unless every content gate is satisfied;
- privacy, permissions, accessibility, and target-SDK behavior are reviewed;
- a signed release build is produced and its SHA-256 recorded.

A successful build or emulator run is not clinical validation.
