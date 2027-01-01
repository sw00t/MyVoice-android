# MyVoice 1.0.0 for Android

[Download MyVoice-1.0.0.apk](https://github.com/sw00t/MyVoice-android/releases/download/v1.0.0/MyVoice-1.0.0.apk) · [Release notes](https://github.com/sw00t/MyVoice-android/releases/tag/v1.0.0) · [Setup and FUTO Keyboard](../../README.md#use-with-futo-keyboard)

Install the signed APK on Android 11 or later (ARM64). For a first installation, [download the speech model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx) separately. To retain settings and the imported model, update the existing preview or beta installation in place. Android package `app.myvoice.android.preview`, version code 18. The original prototype package is separate.

## Dictation

Use the standalone recorder or open MyVoice from FUTO’s microphone. Pause to see the three-second countdown. Tap **Insert** during the countdown to review the text first. Automatic transcribed text insertion and return to the previous keyboard can be turned off independently.

**Known limitation.** With sentence-aware paragraphs enabled, ellipses keep a thought together. A period added mid-sentence can still cause an unwanted break. Turn **New paragraph after silence** off for continuous text. Leaving the recorder or switching fields can discard a draft.

## Verify the APK

Use Android SDK Build Tools and run these commands in the download directory on macOS.

```sh
shasum -a 256 MyVoice-1.0.0.apk
apksigner verify --verbose --print-certs MyVoice-1.0.0.apk
```

Check that signature verification succeeds and both SHA-256 values match.

- Signed APK (19,174,668 bytes) `8b5e3d5d01322f4583f93ebda6733036d0380c5fb7718e3afb48312209ecfcd0`
- Signing certificate `863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8`

The signed APK matched the digest published by GitHub. All 14 entries from the audited unsigned build matched byte for byte. The release tag points to [the tested source](https://github.com/sw00t/MyVoice-android/tree/v1.0.0).

## Device checks

An in-place update retained the model and preferences. Standalone recording, FUTO dictation with a single insertion and return to the keyboard, and transcription in airplane mode passed on the test device.

## Privacy and performance review

- The packaged manifest allows microphone access only. Backup and cleartext traffic are disabled. The single keyboard service requires Android’s input-method binding permission.
- The recorder clears its visible text on pause of the Android activity. The keyboard discards the draft on a field change or hidden input window. Both interfaces set secure window flags and opt out of autofill and content capture. Android and the app receiving inserted text remain outside MyVoice’s control.
- MyVoice writes model bytes and settings. The reviewed source contains no audio or transcript archive, user identifiers, analytics calls or clipboard integration. Audio buffers are wiped after use. Immutable text, OS buffers and native memory cannot be guaranteed to disappear immediately.
- The APK contains two ARM64 libraries, both byte-identical to the pinned ONNX Runtime 1.22.0 archive. Static inspection found Android logging and hardware property references in the runtime, including board and chipset names. The Java binding exposes a telemetry setting. MyVoice does not call it. No direct socket, connect, send or receive imports were found in the two libraries. These checks cannot establish the behavior of every native code path.
- The unsigned package is 19,165,165 bytes. The model is 573,395,794 bytes. The model, inference code, four inference threads and audio processing settings are unchanged from Beta 4. Only the compiled code containing the version label and manifest differ among APK entries.
- The host test accounted for all 57,600,000 samples of a simulated hour across 343 segments, excluding duplicated overlap. Other tests covered five-minute pauses, paragraph thresholds, buffer wiping, idle release, blocked fields, timers and keyboard return. Both native libraries and the APK passed 16 KB alignment checks.
- Simulation excludes microphone capture and inference. It does not measure sustained phone memory, battery use, heat or transcription latency. Model benchmark figures in the [README](../../README.md#published-english-speech-benchmarks) use separate evaluation conditions.

## Build from source

Use JDK 21, Android SDK platform 35, Build Tools 35.0.0, Python 3, curl, zip, unzip and shasum. Set ANDROID_HOME to the SDK directory. From the repository root, run the following commands. The build fetches dependencies and checks their hashes before compilation.

```sh
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
export UNSIGNED=1
bash build.sh
python3 tests/audit.py
bash tests/keyboard.sh
```

For optional speech testing put the verified model at `.build/nano.onnx`, install ffmpeg and run `bash tests/smoke.sh` before `bash tests/segments.sh`. The smoke test downloads public test data and JVM dependencies.

The signing script checks the exact distributed unsigned build, SHA-256 `274db154b7cd05eb7555215b4ccbeee3f9a69c8ef5ddb0cc32e9380c1ff757d5`. Independent rebuilds may differ in ZIP metadata. Keep private signing material outside the repository.
