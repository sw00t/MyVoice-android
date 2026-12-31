# MyVoice 0.5 Alpha 2

**MyVoice Preview** runs alongside MyVoice. It uses a separate Android package and signing certificate. Keep the existing installation. Android isolates each app’s model, keyboard authorization and preferences.

## Return to the previous keyboard

Tap the keyboard with the curved mint arrow to return to your last keyboard. Hold it to open the keyboard picker. The switch is disabled while recording, processing or holding a draft.

## Automatic paragraphs

In the recorder choose **New paragraph after silence**. Off preserves space-separated text. Choose 2, 3 or 5 seconds to add a blank line before the next recognized phrase in the recorder and keyboard. Use Auto-stop Off or a longer interval. The gap is measured using microphone frames below the selected sensitivity threshold, so background sound can interrupt it. Manual pause ends capture and does not measure silence. Single-line destination fields may remove line breaks.

## Keyboard text size

Tap **Aa** beside the keyboard icon. Drag the slider between 6 and 16 sp, then tap **Done**. The preview updates as you drag. With an empty draft, a sample sentence shows the size. The keyboard follows the standalone recorder until you first adjust the keyboard slider. It then saves its own size locally. The destination editor controls the formatting of inserted text.

Opening the slider cancels an active insertion countdown. Pausing with the slider open also holds the draft for manual insertion. Closing the slider leaves the draft in place. Resume and pause again to start a fresh countdown.

## Install

If MyVoice Preview 0.4 or 0.5 Alpha 1 is installed, install the new APK over it. The package and signer are unchanged. For a first install follow these steps.

1. Install MyVoice-Preview-0.5-alpha2.apk on ARM64 Android 11 or later.
2. Open MyVoice Preview, import the [Nano INT8 file](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8/resolve/main/cohere-transcribe-2-nano.int8.onnx) and allow microphone access. The second private model copy uses about 573 MB.
3. Enable and select MyVoice Preview in the Android keyboard picker. Use a local text editor and sample text. The receiving app controls inserted text.

## Changes

The recorder attaches to the shared engine on start and detaches when stopped. After both the recorder and the keyboard become inactive, a 60-second timer queues engine closure on the inference worker. Returning during that window cancels the timer, including a pending release that has yet to start on the worker. The next use after release requires model validation and loading. Android may defer timers or retain freed memory.

During recording, the audio producer can reuse one cleared PCM buffer per recording. Inference reuses a direct float buffer sized to the largest clip processed by the session. Each tensor sees only the current clip length. Both buffers are wiped after use. The five-clip limit, four inference threads, model and decoding settings are unchanged.

## Phone checks

- Record, pause, resume and finish. Try short phrases after a long continuous passage.
- Switch between recorder and keyboard within 60 seconds. Check that speech works without a second cold start.
- Pause in keyboard mode and check the three-second auto-insert and keyboard return.
- Leave both surfaces for 90 seconds. Reopen and wait for Ready. Check the first words after reload.
- Compare responsiveness and battery use with the original app in separate runs. Close the original app before measuring Preview memory.

## Build and verify

Use JDK 21, Android platform 35 and Build Tools 35.0.0. Set ANDROID_HOME to your SDK directory. The existing build downloads checksum-pinned dependencies. Keep .build private. A new signing key cannot update an APK signed by a different key.

```sh
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
export PREVIEW=1
bash build.sh
python3 tests/audit.py
bash tests/keyboard.sh
```

For the optional public speech tests, place the Nano model at .build/nano.onnx and run bash tests/smoke.sh followed by bash tests/segments.sh. The smoke test downloads public fixtures and JVM dependencies and requires ffmpeg.

## Distributed preview

- Package `app.myvoice.android.preview` · version code 12
- APK SHA-256 `31d53e016bab007cc85a94725192b053226c2c21ac874f9776284fa3b1b600ba`
- Signing certificate SHA-256 `863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8`
- Only requested permission is RECORD_AUDIO. The app has no network permission and adds no telemetry, persistent audio or transcript history.
