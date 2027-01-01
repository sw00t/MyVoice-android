# MyVoice

Dictate offline on Android with the standalone recorder or pair MyVoice with **FUTO Keyboard**. Tap FUTO’s microphone, then **Record** in MyVoice. When you finish, MyVoice can insert the transcript into your app and bring FUTO back.

**[Download MyVoice 1.0.0 for Android](https://github.com/sw00t/MyVoice-android/releases/download/v1.0.0/MyVoice-1.0.0.apk)** · [1.0.0 verification and audit](releases/1.0.0/README.md) · [Release history](releases/README.md)

**Core components** · [Cohere Transcribe 2 Nano](https://huggingface.co/CohereLabs/cohere-transcribe-2.0-nano) · [INT8 ONNX model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8) · ONNX Runtime 1.22.0 · Kotlin 2.1.20 · Android AudioRecord and InputMethodService

<table>
<tr><th width="50%">Recorder</th><th width="50%">Voice keyboard</th></tr>
<tr><td><img src="docs/screenshots/recorder.png" width="100%" alt="MyVoice 1.0.0 recorder with a sample garden note, three-second paragraph breaks and 16 sp text"></td>
<td><img src="docs/screenshots/listening.png" width="100%" alt="Voice keyboard listening with an orange pause button and a partial transcript"><br><br><img src="docs/screenshots/countdown.png" width="100%" alt="Completed draft with three seconds left to tap Insert and cancel automatic insertion"><br><br><img src="docs/screenshots/size.png" width="100%" alt="Voice keyboard preview with the text size set to 14 sp"></td></tr>
</table>

## Get started

1. Install the APK on an ARM64 phone or tablet running Android 11 or later. Download the [Nano speech model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx) separately. Allow 1.3 GB of free space for setup.
2. Open MyVoice, tap **Import local model** and select the downloaded file. Allow microphone access when prompted. Tap **Record** to try the standalone recorder. Leaving the recorder clears the text.
3. To dictate into other apps, tap **Enable MyVoice** and enable it in Android’s keyboard list. Use **Choose keyboard** to select your usual typing keyboard.

### Use with FUTO Keyboard

In FUTO’s voice input settings, turn on **Disable built-in voice input**. The microphone stays on the keyboard. Tap it in a text field and choose MyVoice if prompted. If your version offers an external voice input selector, choose MyVoice there.

FUTO handles typing and editing. MyVoice opens as a separate Android voice keyboard and waits for you to tap **Record**. To use FUTO’s own voice input again, turn its built-in option back on. You can also select MyVoice directly from Android’s keyboard list.

### Automatic transcribed text insertion and return

Tap the orange pause button when you finish speaking. Once the remaining speech is transcribed, **Insert** counts down for three seconds. MyVoice then puts your text in the active field and asks Android to return to your previous keyboard. A pause in speech alone won’t send text.

- **Review first.** Tap **Insert** during the countdown to cancel it. Tap **Insert** again when ready, or tap **Record** to continue.
- **Choose what happens next.** Open MyVoice to turn off the countdown or the automatic keyboard return independently. Both are on by default. Tap the keyboard icon to switch back yourself, or hold it to choose a keyboard.
- **Keep your draft in view.** Changing fields can discard it. Inserting text can replace a selection.

### Longer notes

Leave **Auto-stop** off to think between sentences. **Clip limit** sets how much audio the model processes at a time, so you can speak longer than the selected interval. **New paragraph after silence** starts a paragraph after 2, 3 or 5 seconds of quiet in either view. The default is Off. Tap **Aa** on the voice keyboard to adjust the text size from 6 to 16 sp.

For fewer breaks during a thought, choose a silence interval and turn on **Only break after sentence punctuation**. Ellipses keep the text together. The model sometimes adds a period mid-sentence, which can still start a paragraph. Choose **Off** under **New paragraph after silence** to prevent automatic breaks.

## Choosing a voice input option

FUTO’s built-in English-244 keeps typing and dictation in one keyboard and uses a 308.9 MB smaller model download. Pairing FUTO with MyVoice adds a standalone recorder, adjustable pauses for paragraph breaks and a chance to review a long draft before inserting it. MyVoice uses Nano INT8. The other models below are reference points.

### Published English speech benchmarks

**Word error rate (WER)** counts missing, extra and incorrect words per 100 reference words. Lower is better. Far-field tests use microphones farther from the speaker.

| Model | Long-form | Open ASR | Accents | Far-field |
|---|---:|---:|---:|---:|
| Cohere Transcribe 2 | 7.77% | 4.39% | 11.99% | 13.26% |
| 🟢 **Cohere Transcribe 2 Nano** | **`8.20%`** | **`5.22%`** | **`12.84%`** | **`14.92%`** |
| NVIDIA Nemotron 3.5 Transcribe | 8.56% | 5.51% | 13.39% | 17.43% |
| Alibaba Qwen3-ASR 1.7B | 8.68% | 5.75% | 13.22% | 14.67% |
| Alibaba Qwen3-ASR 0.6B | 9.69% | 6.60% | 14.37% | 15.37% |
| IBM Granite Speech 5.0 470M TurboCTC | 9.76% | 6.84% | 17.19% | 17.38% |
| NVIDIA Parakeet TDT 0.6B v3 | 10.13% | 6.38% | 14.13% | 16.37% |
| OpenAI Whisper large-v3 | 10.89% | 7.84% | 18.03% | 20.29% |

In [Cohere’s evaluation](https://cohere.com/blog/transcribe-2), Nano’s long-form WER was **1.56 percentage points lower than Granite’s**, **1.93 lower than Parakeet’s** and **2.69 lower than Whisper large-v3’s**. Nano also had lower error rates than those three in the other columns. Full-size Transcribe 2 scored better throughout, and Qwen3-ASR 1.7B edged out Nano on distant speech.

The highlighted row shows the original Nano model. MyVoice uses an INT8 conversion. The published scores don’t establish its accuracy, battery use or speed on a phone.

### Downloadable models on the same desktop CPU

| Measure | MyVoice · Nano INT8 | [FUTO English-244](https://keyboard.futo.tech/voice-input-models) |
|---|---:|---:|
| WER · test-clean (40 clips) | 0.68% (6/886) | 2.60% (23/886) |
| WER · test-other (33 clips) | 3.15% (21/667) | 6.60% (44/667) |
| **Combined WER** | 1.74% (27/1,553) | 4.31% (67/1,553) |
| Parameters | 450M | 244M |
| Model download | 573.4 MB | 264.5 MB |
| Median time for 11 seconds of speech | 0.407 s | 2.702 s |
| Time range across five runs | 0.393–0.458 s | 2.641–3.057 s |

On 73 short LibriSpeech recordings, Nano INT8 made 40 fewer word errors overall. It made fewer errors on 22 clips, tied on 50 and made more on one. The timing test used a separate recording and different software for each model. These results describe the two model files on a desktop, not the Android keyboards or long-form dictation. The two tables use different tests, so scores cannot be compared across tables.

## Audit

### Data handling

- **Microphone.** The [manifest](app/src/main/AndroidManifest.xml) requests only `RECORD_AUDIO`. Android restricts keyboard binding through `BIND_INPUT_METHOD`. MyVoice has no internet permission. The offline indicator describes transcription only.
- **Memory.** [Recording.kt](app/src/main/java/app/myvoice/android/Recording.kt) limits queued and active audio to five clips. Overload stops recording and warns that a clip was lost. The shared model is scheduled for release 60 seconds after both interfaces become inactive. The displayed transcript grows with the session. Audio buffers are cleared after processing, but managed strings and native allocations can remain in memory.
- **Storage.** The app retains a private model copy and display, recording and insertion preferences. It has no recording archive, transcript history or clipboard integration. Interrupted imports may leave temporary model bytes. Leaving the recorder or changing fields can discard a draft.
- **Insertion.** [VoiceKeyboard.kt](app/src/main/java/app/myvoice/android/VoiceKeyboard.kt) checks the active editor before committing. Insertion can replace selected text. The receiving app controls what happens next. After the field accepts the text, MyVoice can ask Android to restore the previous keyboard. Only a completed manual pause starts the timer. Silence alone cannot trigger it.

### Package and build verification

[Verify 1.0.0](releases/1.0.0/README.md#verify-the-apk) · [Build and run the checks](releases/1.0.0/README.md#build-from-source) · [Dependency checksums](dependencies.sha256)

The APK audit checks microphone permission, registered components, native library hashes, backup settings, screen protections and selected source and compiled-code patterns. Signed builds also check the certificate. Host tests cover field changes, password flags, countdown cancellation, text sizing, paragraph breaks and an hour of simulated segmentation. These checks do not inspect every native code path.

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
