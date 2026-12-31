# MyVoice

Offline dictation for Android. Record a long note or switch to the voice keyboard to dictate into a text field.

**Core components** · [Cohere Transcribe 2 Nano](https://huggingface.co/CohereLabs/cohere-transcribe-2.0-nano) · [INT8 ONNX model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8) · ONNX Runtime 1.22.0 · Kotlin 2.1.20 · Android AudioRecord and InputMethodService

<table>
<tr><th width="45%">Recorder</th><th width="55%">Voice keyboard</th></tr>
<tr><td><img src="docs/screenshots/recorder.png" width="100%" alt="Recorder with an example note and adjustable text size"></td>
<td><img src="docs/screenshots/listening.png" width="100%" alt="Listening with a live draft and orange pause key"><br><br><img src="docs/screenshots/countdown.png" width="100%" alt="Paused draft with three seconds left to cancel insertion"></td></tr>
</table>

*Android views rendered in Robolectric with sample text.*

## Get started

1. On an ARM64 device running Android 11 or later, [download the APK archive](releases/README.md), extract it and install **MyVoice-0.3-alpha5.apk**. Download the [Nano model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx). Allow 1.3 GB of free space for setup.
2. Open MyVoice, tap **Import local model**, select the ONNX file and grant microphone access when prompted. Tap **Record** to begin. Keep the recorder open to retain your text.
3. For dictation in other apps, tap **Enable MyVoice**, then **Choose keyboard**. Tap the orange pause key to finish. **Insert** counts down for three seconds. Tap it to cancel, or disable auto-insert in MyVoice.

## FUTO English-244 comparison

| Measure | MyVoice · Nano | [FUTO English-244](https://keyboard.futo.tech/voice-input-models) |
|---|---:|---:|
| Parameters | 450M | 244M |
| Model download | 573.4 MB | 264.5 MB |
| Median time for 11 seconds of speech | 0.407 s | 2.702 s |
| Time range across five runs | 0.393–0.458 s | 2.641–3.057 s |

Nano used **309 MB more storage**. Both models returned the same words with different punctuation. These are desktop CPU measurements of one clip. They cannot establish Android speed, battery use or general accuracy.

## Audit

### Data handling

- **Microphone.** The [manifest](app/src/main/AndroidManifest.xml) requests only `RECORD_AUDIO`. Android restricts keyboard binding through `BIND_INPUT_METHOD`. MyVoice has no internet permission. The offline indicator describes transcription only.
- **Memory.** [Recording.kt](app/src/main/java/app/myvoice/android/Recording.kt) limits queued and active audio to five clips. Overload stops recording and warns that a clip was lost. The displayed transcript grows with the session. Audio buffers are cleared after processing, but managed strings and native allocations can remain in memory.
- **Storage.** The app retains a private model copy and display, recording and insertion preferences. It has no recording archive, transcript history or clipboard integration. Interrupted imports may leave temporary model bytes. Leaving the recorder or changing fields can discard a draft.
- **Insertion.** [VoiceKeyboard.kt](app/src/main/java/app/myvoice/android/VoiceKeyboard.kt) checks the active editor before committing. Insertion can replace selected text. The receiving app controls what happens next. Only a completed manual pause starts the timer. Silence alone cannot trigger it.

### Package and build verification

[APK checksums and signer](releases/README.md#verify-the-downloads) · [Dependency checksums](dependencies.sha256)

For a source build, use JDK 21, Android SDK 35, Build Tools 35.0.0 and Python 3. Set `ANDROID_HOME` to the SDK directory. The build uses curl, zip, unzip, shasum and OpenSSL. It retrieves [pinned dependencies](dependencies.sha256) on first use. Keep the generated signing key and password in `.build/` private.

```sh
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
bash build.sh
python3 tests/audit.py
bash tests/keyboard.sh
```

The APK checks cover signature validity, declared permissions, native library names, input method registration and selected source patterns. Host tests exercise editor changes, password flags, countdown cancellation, duplicate insertion prevention and an hour of simulated audio segmentation.

**Open checks.** Native library internals, network and filesystem behavior on hardware, password-field handling on a physical device and sustained battery use still need independent verification. Use non-sensitive test speech.

<details>
<summary>Benchmark method and file integrity</summary>

Both models processed the same [public 11-second clip](https://github.com/ggml-org/whisper.cpp/blob/master/samples/jfk.wav) as 16 kHz mono PCM on one Linux CPU host. Each model used four threads and one warm-up. Five timed runs alternated the execution order. Model loading and audio file I/O were excluded.

- Nano used ONNX Runtime 1.22.0, greedy decoding and the app’s verbatim prompt with automatic language detection.
- [English-244](https://keyboard.futo.org/voice-input-english-244.bin) used pywhispercpp 1.5.3, CPU greedy decoding, English and no prior context. The FUTO Android app may use different optimizations.
- Sizes use decimal MB. The checksums below identify the exact inputs. The application validates Nano’s size and SHA-256 before loading it.

```text
74a9968c0c22901cf722f6ed9db641baa3e9023f4b00e04a88fee9fb99823524  cohere-transcribe-2-nano.int8.onnx
58fbe949992dafed917590d58bc12ca577b08b9957f0b3e0d7ee71b64bed3aa8  voice-input-english-244.bin
59dfb9a4acb36fe2a2affc14bacbee2920ff435cb13cc314a08c13f66ba7860e  jfk.wav
```

</details>
