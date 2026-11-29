# CLON AI PRO — ZONOS3 Android Integration Plan

Status: engineering plan and compatibility gate (not an implemented inference engine).
Target branch: feature/zonos3-android-integration
Baseline: existing Kotlin Android application; preserve current UI, voice library, audio import/recording, and TextToSpeech fallback until the native engine passes device tests.

## Product requirements

- Android APK, offline generation after model assets have been installed.
- No paid API, subscription, telemetry dependency, or server requirement for core synthesis.
- Import and record reference audio; retain named voice profiles locally; preview/select/delete profiles.
- Generate speech from up to the existing 3,000-character input limit.
- Separate speed and pitch controls; WAV export.
- Never describe ordinary Android TextToSpeech as voice cloning.
- Only clone voices with the voice owner's permission.

## Evidence-based runtime choice

Zyphra's official ZONOS3-Mini repository currently documents:
- A native C++/ggml runtime with CPU, CUDA, Metal and Vulkan backend options.
- A WebGPU runtime for supported browsers.
- Speaker-embedding cloning using the MECT-B2 speaker encoder; optional raw-reference cloning uses additional codec/SSL encoder assets.
- GGUF assets: backbone-ptq.gguf, zac-keep2.gguf and spk-encoder.gguf for the default speaker-embedding path; optional zac-encoder.gguf and ssl-teacher.gguf for raw-reference mode; steer.gguf for voice-direction controls.
- The ggml README gives desktop build instructions and explicitly says Vulkan depends on the installed toolchain/backend operators. It does not provide a ready-made Android APK or a tested Android NDK integration.

Official upstream:
- https://github.com/Zyphra/ZONOS3-Mini
- https://github.com/Zyphra/ZONOS3-Mini/tree/main/servers/ggml
- https://huggingface.co/Zyphra/ZONOS3-Mini

## Architecture decision

Keep the native ggml runtime as a secondary Android feasibility candidate, behind a Kotlin interface. It is not the selected engine and must not displace the Spanish Pocket TTS ARM64 validation spike unless that spike fails. Do not embed the hosted playground, call Zyphra Cloud, or make WebGPU the sole runtime. Keep the current local Android TTS path as an explicitly labelled fallback while native inference is unavailable.

Proposed layers:
1. Kotlin UI and existing voice-library persistence.
2. VoiceReferenceRepository: import/record, validate duration/format, copy into app-private storage, profile metadata and consent acknowledgement.
3. SpeechEngine interface: initialize, inspect capabilities, create speaker embedding, synthesize, cancel, release.
4. ZonosNativeEngine: JNI boundary to a separately built Android ARM64 ggml runtime.
5. ModelAssetManager: versioned model manifest, SHA-256 verification, storage estimate, resumable first-time asset installation, no network access during synthesis.
6. Audio pipeline: streaming PCM/WAV output, bounded buffers, cancellation, background execution and cleanup.

## Model packaging strategy

Do not bundle the full model set in the base APK. It would make installation unnecessarily large and risk Android package limits. Ship the small application APK separately and provide a one-time, explicit model download/import step. After all required assets are present and verified, generation must work in airplane mode.

Initial candidate set for speaker-embedding cloning:
- gguf/backbone-ptq.gguf
- gguf/zac-keep2.gguf
- gguf/spk-encoder.gguf

Optional:
- gguf/zac-encoder.gguf
- gguf/ssl-teacher.gguf
- gguf/steer.gguf

Exact download sizes and SHA-256 values must be read from the release manifest at implementation time; do not hardcode approximate sizes or claim a model is installed until verification succeeds. Raw-reference mode is a later milestone because it needs the additional encoder assets and a validated Android preprocessing path.

## Android device qualification gates

The Galaxy S10+ exists in multiple SoC/RAM variants. Detect actual ABI, Vulkan device/driver, available RAM and storage at runtime; do not assume every S10+ has the same chipset.

Before enabling ZONOS3 by default, prove all of the following on physical hardware:
- Android NDK ARM64 build succeeds and loads through JNI.
- Model files pass SHA-256 verification.
- Speaker embedding can be created from a permitted reference clip.
- Speech generation returns valid 44.1 kHz mono PCM/WAV.
- Spanish output is intelligible and voice similarity is evaluated with a repeatable listening test.
- No crash/OOM on the target device; record peak memory, time-to-first-audio, real-time factor, thermals and battery impact.
- Airplane-mode synthesis succeeds after model installation.
- Cancellation, screen rotation/process recreation and storage-full errors are handled.

CPU is the required compatibility baseline. Vulkan is an optional acceleration path only after runtime/device validation. Do not claim real-time performance before measurements.

## Milestones

### M0 — Baseline and reproducible build
- Preserve the current application and existing APK workflow.
- Build debug APK in CI and retain the artifact.
- Record package ID, min/target SDK, current engine behavior and current tests.

### M1 — Native Android feasibility spike
- Pin an upstream ZONOS3 commit and ggml submodule revisions.
- Build the smallest ggml target for Android arm64-v8a with the Android NDK.
- Start CPU-only; then investigate Vulkan separately.
- Add JNI smoke test and a tiny native self-test. No model download or UI integration yet.

### M2 — Speaker-embedding inference
- Implement the SpeechEngine/JNI contract and model asset verification.
- Run a single short Spanish synthesis from a reference speaker clip.
- Measure memory, latency and audio quality on the actual Galaxy S10+ variant.

### M3 — App integration
- Connect the engine to the existing voice library and generation UI.
- Keep current TTS fallback clearly labelled and never call it cloning.
- Implement progress, cancellation, WAV export and graceful error states.

### M4 — Offline release candidate
- Install model assets once, disconnect network, reboot and verify synthesis offline.
- Run stability, thermal, battery and regression tests.
- Produce signed release APK only after all gates pass.

## Known risks / unresolved items

- Upstream ggml Android ARM64 + Vulkan support is not established by the desktop README alone.
- ZONOS3 model inference may exceed the practical memory/thermal budget of some Galaxy S10+ variants.
- Speaker-embedding mode and raw-reference mode are different pipelines; do not claim both until independently tested.
- A successful Gradle APK build proves only the Android shell compiles; it does not prove native inference works.
- The model's Apache-2.0 license does not grant rights to clone another person's voice. Obtain permission.

## Definition of done

A release is called “offline voice cloning” only when a physical-device test demonstrates that an imported, authorized reference voice is used by ZONOS3 to synthesize new Spanish speech in airplane mode, with the exact model versions and test measurements recorded.
