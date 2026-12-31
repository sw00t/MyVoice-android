# MyVoice 0.3 alpha 5
Offline Android inference trial for ARM64 devices. This is a foreground recorder with no fixed session timer. It includes a separate voice keyboard that can coexist with your regular keyboard. Use non-sensitive test speech until the device and dependency reviews are complete.

## Upgrade and use

Install over the supplied 0.3 alpha 4 APK. The package and signer match. Leave your model in place. A self-signed build requires its own matching key. Keep the screen open and in portrait. Backgrounding, locking or rotating can discard all text. During active recording the app keeps the screen awake. Pause releases the microphone and allows the screen to sleep. Resume before locking. Finish or Stop drains queued audio. Starting another session clears the old text. Keyboard auto-insert is enabled by default. The standalone recorder never inserts text.

- Clip limit selects the maximum audio window, independent of session length. Choose 8, 12 (default) or 20 seconds. Results appear after a break in speech or a window fills and inference finishes.
- Auto-stop defaults to Off. Other options end recording after 5, 15, 30, 60 or 300 seconds of quiet. Silence can still trigger transcription while listening continues.
- Sensitivity controls the energy threshold. Try High for soft voices or Low for background noise. These three settings are saved locally and used by the keyboard on its next recording.
- The transcript size slider ranges from 6 to 16 sp, starting at 12 sp. The selected integer is saved privately across launches. No text is saved.
- Try a minute of speech, 60 seconds of silence, then a second minute of speech. Test Pause and Resume separately. Check for missing or repeated words near boundaries, spurious speech during quiet, and a steadily growing pending count. The first release did not test continuous dictation.

## Voice keyboard trial

The offline label describes on-device transcription. It does not check connectivity or control the destination app. The centered italic prompt is separate from the draft.

1. Open MyVoice. Confirm Nano loads and the app has microphone permission. Tap Enable MyVoice and enable MyVoice in Android input settings. Keep your regular keyboard enabled. Android can warn about keyboard access. Only enable software you trust.
2. Return to MyVoice, tap Choose keyboard and select MyVoice. Open an ordinary text field in a trusted offline editor. If the picker is missing, go to Settings → General management → Keyboard list and default → Default keyboard and select MyVoice. Wait for Ready. If a field is blocked, use Keyboards to return to your regular keyboard. This build is an independent IME and does not replace the mic button inside your regular keyboard.
3. Tap Record and speak. Tap the orange pause icon. After processing, Insert counts down 3, 2, 1 and commits once to the current field. This may replace selected text. The receiving app controls storage and transmission. No clipboard or Send action. Tap the countdown to keep the draft for manual insertion, Record to resume or Clear to discard. Silence alone never triggers insertion. Disable Keyboard auto-insert after pause in MyVoice for manual mode.
4. Start another draft. Switch to another field before insertion. The old draft should disappear and the mic should stop. The physical password-field test is deferred. MyVoice should block input where Android declares the password type. Mislabelled fields cannot be identified reliably.
5. With the mic stopped and no draft, tap Keyboards for the previous keyboard (your regular keyboard if it was last). Hold Keyboards for the system picker. The picker is also the fallback if switching fails. Test the standalone recorder again. The app and keyboard share recording settings, text size and the local model, never drafts. Input restarts and hiding the keyboard can clear a draft. Review before Insert. Use only non-sensitive examples.

## First run

1. On the Mac, obtain [the exact community conversion](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx) and review its [model card](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8). The model is separate from the APK. Check the original Cohere terms before redistribution.
2. Copy the model and APK by USB to local Downloads. Allow about 1.3 GB free for the original model, private copy and installation overhead. The APK uses a temporary test signing key. For a stable key across builds use your own Mac build below from the outset. A different key requires uninstalling the previous build and importing again.
3. In airplane mode install the APK. Choose Import local model, then the .onnx file from Downloads. The app checks all 573,395,794 bytes by SHA-256 before loading and rechecks at launch. It keeps a private copy. After a successful cold reopen you can delete the Downloads copy.
4. Tap Record, grant microphone permission and tap Record again. Say a public test sentence and tap Stop and transcribe. Check the live transcript and pending count. Tap Clear transcript to discard the displayed text. Leaving the app or rotating it can discard the current clip.
5. If the local model is rejected, check the hash below. If initialization fails with a matching hash, report the fixed status text only. Do not share voice data, transcripts, device IDs or logs.

## Build on macOS

Install a JDK 21, Android SDK platform 35 and build-tools 35.0.0. The default SDK path is $HOME/Library/Android/sdk. Use a shell with zip, unzip, curl, shasum, openssl and Python 3. From this folder run

    export ANDROID_HOME="$HOME/Library/Android/sdk"
    export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
    bash build.sh
    python3 tests/audit.py
    bash tests/keyboard.sh

The build uses Kotlin 2.1.20, D8 8.8.34 and direct SDK tools. First build retrieves pinned compiler and runtime files from Maven Central and Google Maven. Subsequent builds use .build locally. Keep .build/dev.p12 and .build/keypass private. No key is shipped. The build was exercised on Linux, not macOS. There is no Gradle wrapper. Build inputs are pinned in dependencies.sha256 except the system JDK and Android SDK. Byte-identical output has not been established.

## Checksums

    2a02d471896fd3ced8dc93d375183c0b383057bdef29dc14f634f22330db38ad  MyVoice-0.3-alpha5.apk
    74a9968c0c22901cf722f6ed9db641baa3e9023f4b00e04a88fee9fb99823524  cohere-transcribe-2-nano.int8.onnx

Use shasum -a 256 on the Mac. A self-built APK signed with another key will differ.

## Device gate

Use the same nonprivate script, room and playback volume with a reference recognizer. Try 5, 15 and 29 seconds including a mid-sentence pause. Record only clip duration, maximum pending count, word errors and repeat counts on your own device. Check permission denial, mic busy, early stop, pause via Home, rotation, cold restart and repeated runs. Check the mic indicator turns off on stop. Verify no transcript returns.
