# MyVoice 0.6 Beta 2

After manual or timed insertion, MyVoice asks Android to return to the previous keyboard if the editor accepted the text and the original input view is still active. With FUTO Keyboard, enable MyVoice in Android and use FUTO’s external voice input setting. Keep Record explicit. No additional speech service is required.

**Return to previous keyboard after insert** is enabled by default in the standalone app. It works independently of **Keyboard auto-insert after pause**. Tapping Insert during the countdown cancels it. Tap Insert again to send manually. Rejected insertions retain the draft while the original field stays active. Changing fields still discards drafts. If Android cannot switch back, the keyboard stays open.

## Install over Beta 1

Extract MyVoice-Beta2.zip. From the extracted directory, run the same local signing command used for Beta 1 with Java 21 and your verified recovery kit.

```sh
bash sign.sh "$HOME/MyVoice-Recovery/recovery.pem" "$HOME/Downloads/MyVoice-Recovery-Kit"
```

Use your actual private key path first and extracted kit directory second. Transfer MyVoice-0.6-beta2.apk to Android and choose Update. Keep Beta 1 installed. The package remains app.myvoice.android.preview with version code 15.

## Test with a sample draft

1. Open MyVoice from FUTO’s microphone, tap Record, speak and pause. Confirm one insertion and return to FUTO.
2. Repeat and tap Insert during the countdown. Check that the draft remains. Tap Insert again to send and return.
3. Disable automatic return and confirm insertion leaves MyVoice open. Re-enable it to restore the default.
