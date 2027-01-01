# MyVoice 0.6 Beta 1

[Download the signed Android APK](https://github.com/sw00t/MyVoice-android/releases/download/v0.6-beta1/MyVoice-0.6-beta1.apk) · [Release notes](https://github.com/sw00t/MyVoice-android/releases/tag/v0.6-beta1)

The signed update passed device testing. Install it over MyVoice Preview to retain the model and settings. Android uses `app.myvoice.android.preview` and version code 14. The original `app.myvoice.android` installation remains separate.

## Verify the APK

Run these commands in the download directory. The second command requires Android SDK Build Tools.

```sh
shasum -a 256 MyVoice-0.6-beta1.apk
apksigner verify --print-certs MyVoice-0.6-beta1.apk
```

- Published APK SHA-256 `9cfa8084db724b22bdfb2c7b2c4e87c2ab14cafa859572769ac9ad4a91353442`
- Signing certificate SHA-256 `863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8`

## Build from source

Check out the [Beta 1 source](https://github.com/sw00t/MyVoice-android/tree/v0.6-beta1) before following these instructions. Use JDK 21, Android SDK platform 35, Build Tools 35.0.0, Python 3, curl, zip, unzip and shasum. Set ANDROID_HOME to the SDK directory. The first build downloads pinned dependencies. These commands build an unsigned APK for inspection.

```sh
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
export UNSIGNED=1
bash build.sh
python3 tests/audit.py
bash tests/keyboard.sh
```

The optional speech tests require ffmpeg and the pinned model at `.build/nano.onnx`. Run `bash tests/smoke.sh` before `bash tests/segments.sh`. The smoke test downloads public test data and JVM dependencies.

### Maintainer signing

For a signed build, unset `UNSIGNED` and restore the original `.build/dev.p12` and `.build/keypass` before running the build and audit. Keep recovery material outside the repository.

The [macOS signing script](sign.sh) applies only to the original unsigned Beta 1 binary with SHA-256 `d479bc319b7eeaeb59acc0261a27d8de7a086d757c4ecc91e22165d325d2fc03`. Run it beside that file with the private key path first and extracted recovery directory second.

```sh
bash sign.sh "/absolute/path/to/recovery.pem" "/absolute/path/to/recovery-kit"
```

## Known limitation

Paragraph breaks can need adjustment in noisy settings. Choose Off, 2, 3 or 5 seconds in the recorder.
