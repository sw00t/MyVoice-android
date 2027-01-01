# MyVoice 0.6 Beta 2

[Android releases](https://github.com/sw00t/MyVoice-android/releases) · [Setup and FUTO Keyboard](../../README.md#use-with-futo-keyboard)

## Automatic transcribed text insertion and return

Tap **Record** to start. Tap the orange pause button to finish. After transcription finishes, the three-second countdown gives you time to cancel by tapping **Insert**. Tap **Insert** again to place the reviewed text in the field.

After either timed or manual insertion, MyVoice asks Android to bring back your previous keyboard if the field accepted the text and the original input view is still active. If Android cannot switch, MyVoice stays open. If the field rejects the text, your draft stays available while that field remains active.

In the MyVoice app, **Keyboard auto-insert after pause** and **Return to previous keyboard after insert** are independent. Both start enabled.

## Verify the APK

Download the signed APK from Releases. From the download directory on macOS, run the following commands with Android SDK Build Tools available.

```sh
shasum -a 256 MyVoice-0.6-beta2.apk
apksigner verify --print-certs MyVoice-0.6-beta2.apk
```

- APK SHA-256 `3b0a748d9363c20827b1107bc6eb1efbb177cb949cce106fe8051df4242e6b96`
- Signing certificate SHA-256 `863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8`
- Android package `app.myvoice.android.preview` · version code 15

The signed package passed the repository audit. All unsigned build entries matched the signed package byte for byte. Five device checks passed with FUTO Keyboard. [Build and test instructions](../0.6-beta1/README.md#build-from-source)

[Local signing script for this build](sign.sh)
