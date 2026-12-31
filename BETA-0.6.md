# MyVoice 0.6 Beta 1

**Device validation passed.** The tester confirmed local signing, installation and successful device tests. This is the current Android development baseline.

The app and keyboard now display **MyVoice**. Android still uses `app.myvoice.android.preview` with version code 14. Installing the correctly signed APK over Preview keeps the model and settings. The original app.myvoice.android installation is separate. Check the version in the header if both icons appear.

## Sign the supplied build on macOS

1. Extract MyVoice-Beta1.zip to Downloads. Leave the verified MyVoice-Recovery-Kit folder or ZIP in Downloads and the private recovery key at ~/MyVoice-Recovery/recovery.pem.
2. With Java 21 and the same OpenSSL used for recovery verification, run the following in Terminal.

```sh
cd ~/Downloads/MyVoice-Beta1
bash sign.sh
```

The script checks the input APK and Android signing tool hashes. If Android Build Tools 35.0.0 is missing, it fetches the official Google tools archive first. The signing password passes through a local pipe. A matching certificate is required before the script releases **MyVoice-0.6-beta1.apk**. Transfer that file to Android and choose Update. The unsigned file cannot be installed.

For custom paths, pass the private key file first and the extracted recovery kit directory second. Use absolute paths. The directory must contain `dev.p12` and `password.oaep`.

```sh
bash sign.sh "$HOME/MyVoice-Recovery/recovery.pem" "$HOME/Downloads/MyVoice-Recovery-Kit"
```

The [Beta 1 signing script](releases/0.6-beta1/sign.sh) runs beside the supplied unsigned APK. Keep the private key, recovery kit and passwords outside the repository.

## Build from source

Set ANDROID_HOME and add its build-tools/35.0.0 directory to PATH. Use JDK 21 and Android platform 35. For unsigned QA run `export UNSIGNED=1` before the commands below. For signed builds use the recovery instructions to restore .build/dev.p12 and .build/keypass and leave UNSIGNED unset. The downloaded signing script is pinned to the supplied binary. Use build.sh directly for independent builds.

```sh
bash build.sh
python3 tests/audit.py
bash tests/keyboard.sh
```

- Expected signing certificate SHA-256 `863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8`
- Supplied unsigned APK SHA-256 `d479bc319b7eeaeb59acc0261a27d8de7a086d757c4ecc91e22165d325d2fc03`

## Follow-up

Paragraph spacing after silence needs further tuning. The existing Off, 2, 3 and 5 second choices and the transcription engine are unchanged.

