# MyVoice

Offline dictation for Android. Record a long note or switch to the voice keyboard to dictate into a text field.

**0.6 Beta 1** · Installed and tested on Android · [Build and upgrade notes](BETA-0.6.md)

**Core components** · [Cohere Transcribe 2 Nano](https://huggingface.co/CohereLabs/cohere-transcribe-2.0-nano) · [INT8 ONNX model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8) · ONNX Runtime 1.22.0 · Kotlin 2.1.20 · Android AudioRecord and InputMethodService

<table>
<tr><th width="45%">Recorder</th><th width="55%">Voice keyboard</th></tr>
<tr><td><img src="docs/screenshots/recorder.png" width="100%" alt="Recorder with an example note and adjustable text size"></td>
<td><img src="docs/screenshots/listening.png" width="100%" alt="Listening with a live draft and orange pause key"><br><br><img src="docs/screenshots/countdown.png" width="100%" alt="Paused draft with three seconds left to cancel insertion"></td></tr>
</table>

*Android views rendered in Robolectric with sample text.*

## Get started

1. On an ARM64 device running Android 11 or later, install the signed **MyVoice-0.6-beta1.apk** from the [local signing process](BETA-0.6.md). Download the [Nano model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx). Allow 1.3 GB of free space for setup.
2. Open MyVoice, tap **Import local model**, select the ONNX file and grant microphone access when prompted. Tap **Record** to begin. Keep the recorder open to retain your text.
3. For dictation in other apps, tap **Enable MyVoice**, then **Choose keyboard**. Tap the orange pause key to finish. **Insert** counts down for three seconds. Tap it to cancel, or disable auto-insert in MyVoice.

## Transcription accuracy

**Word error rate (WER) · lower is better.** A 5% WER means five word edits per 100 reference words on average.

| Model | Long-form | Open ASR | Accents | Far-field |
|---|---:|---:|---:|---:|
| Cohere Transcribe 2 | 7.77% | 4.39% | 11.99% | 13.26% |
| **Cohere Transcribe 2 Nano** | **8.20%** | **5.22%** | **12.84%** | **14.92%** |
| NVIDIA Nemotron 3.5 Transcribe | 8.56% | 5.51% | 13.39% | 17.43% |
| Alibaba Qwen3-ASR 1.7B | 8.68% | 5.75% | 13.22% | 14.67% |
| Alibaba Qwen3-ASR 0.6B | 9.69% | 6.60% | 14.37% | 15.37% |
| IBM Granite Speech 5.0 470M TurboCTC | 9.76% | 6.84% | 17.19% | 17.38% |
| NVIDIA Parakeet TDT 0.6B v3 | 10.13% | 6.38% | 14.13% | 16.37% |
| OpenAI Whisper large-v3 | 10.89% | 7.84% | 18.03% | 20.29% |

[Cohere’s published results](https://cohere.com/blog/transcribe-2) cover long-form English (six datasets), Open ASR English (seven datasets), EdAcc and CHiME-6. The Nano row describes the original model. MyVoice uses an INT8 conversion.

### MyVoice INT8 vs. FUTO English-244

| Measure | MyVoice · Nano INT8 | [FUTO English-244](https://keyboard.futo.tech/voice-input-models) |
|---|---:|---:|
| WER · test-clean (40 clips) | 0.68% (6/886) | 2.60% (23/886) |
| WER · test-other (33 clips) | 3.15% (21/667) | 6.60% (44/667) |
| **Combined WER** | 1.74% (27/1,553) | 4.31% (67/1,553) |
| Parameters | 450M | 244M |
| Model download | 573.4 MB | 264.5 MB |
| Median time for 11 seconds of speech | 0.407 s | 2.702 s |
| Time range across five runs | 0.393–0.458 s | 2.641–3.057 s |

The accuracy sample covers 73 LibriSpeech speakers, one clip per speaker. Nano made fewer errors on 22 clips, tied on 50 and made more on one. Timing used a separate clip. Both tests ran on a desktop CPU, so phone performance and long-form dictation accuracy remain open questions.

## Audit

### Data handling

- **Microphone.** The [manifest](app/src/main/AndroidManifest.xml) requests only `RECORD_AUDIO`. Android restricts keyboard binding through `BIND_INPUT_METHOD`. MyVoice has no internet permission. The offline indicator describes transcription only.
- **Memory.** [Recording.kt](app/src/main/java/app/myvoice/android/Recording.kt) limits queued and active audio to five clips. Overload stops recording and warns that a clip was lost. The shared model is scheduled for release 60 seconds after both interfaces become inactive. The displayed transcript grows with the session. Audio buffers are cleared after processing, but managed strings and native allocations can remain in memory.
- **Storage.** The app retains a private model copy and display, recording and insertion preferences. It has no recording archive, transcript history or clipboard integration. Interrupted imports may leave temporary model bytes. Leaving the recorder or changing fields can discard a draft.
- **Insertion.** [VoiceKeyboard.kt](app/src/main/java/app/myvoice/android/VoiceKeyboard.kt) checks the active editor before committing. Insertion can replace selected text. The receiving app controls what happens next. Only a completed manual pause starts the timer. Silence alone cannot trigger it.

### Package and build verification

[APK checksums and signer](releases/README.md#verify-the-downloads) · [Dependency checksums](dependencies.sha256)

For a source build, use JDK 21, Android SDK 35, Build Tools 35.0.0 and Python 3. Set `ANDROID_HOME` to the SDK directory. The build uses curl, zip, unzip, shasum and OpenSSL. It retrieves [pinned dependencies](dependencies.sha256) on first use. For a signed build, restore the original signing files in `.build/` first. For unsigned verification set `export UNSIGNED=1` before building and auditing.

```sh
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
bash build.sh
python3 tests/audit.py
bash tests/keyboard.sh
```

Signed APK checks cover signature validity, declared permissions, native library names, input method registration and selected source patterns. Host tests exercise editor changes, password flags, countdown cancellation, duplicate insertion prevention and an hour of simulated audio segmentation.

**Open checks.** Native library internals, network and filesystem behavior on hardware, password-field handling on a physical device and sustained battery use still need independent verification. Use non-sensitive test speech.

<details>
<summary>Accuracy method and reproduction</summary>

**Published results.** [Cohere’s evaluation](https://cohere.com/blog/transcribe-2), figures 1, 6, 8, 9 and 10, compares English recognition across calls, interviews, talks, regional accents and conversations recorded with distant microphones. Compare scores within each column. FUTO English-244 is a fine-tuned Whisper model without a matching row in those results.

**Local sample.** Both downloadable models received the same 73 full utterances, one per speaker in the original file order of the [LibriSpeech test sets](https://huggingface.co/datasets/openslr/librispeech_asr). Each clip was decoded independently on a Linux CPU. Nano used three threads, verbatim mode and automatic language detection. FUTO used four threads with English selected and no prior context.

The scorer normalizes both reference and prediction with `EnglishTextNormalizer(compat="whisper")`. It counts word insertions, deletions and substitutions per clip, then divides total edits by total normalized reference words. These clips test read speech. They exclude microphone capture, silence handling, clip boundaries and keyboard insertion.

**Repeat the test.** In one directory, keep the original filenames for [Nano](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx) and [English-244](https://keyboard.futo.org/voice-input-english-244.bin). Save [test-clean](https://huggingface.co/datasets/openslr/librispeech_asr/resolve/main/clean/test/0000.parquet) as `clean.parquet` and [test-other](https://huggingface.co/datasets/openslr/librispeech_asr/resolve/main/other/test/0000.parquet) as `other.parquet`. The [scorer](tests/compare_wer.py) checks all four file hashes. Use an isolated Python 3.12 environment.

```sh
python -m pip install numpy==2.6.0 onnxruntime==1.22.0 pywhispercpp==1.5.3 \
  pyarrow==27.0.0 soundfile==0.14.0 rapidfuzz==4.0.1 whisper-normalizer==1.1.1
python tests/compare_wer.py /path/to/input-directory
```

</details>

<details>
<summary>Timing method and file integrity</summary>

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
