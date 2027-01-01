# Android releases

| Version | Build date | Time (PST) | Status |
|---|---|---|---|
| 1.0.0 | 2026-12-31 | 21:11:46 | [Download signed APK](https://github.com/sw00t/MyVoice-android/releases/download/v1.0.0/MyVoice-1.0.0.apk) · [Verify](1.0.0/README.md#verify-the-apk) · [Release notes](https://github.com/sw00t/MyVoice-android/releases/tag/v1.0.0) |
| 0.6 Beta 2 | 2026-12-31 | 20:29:37 | [Download signed APK](https://github.com/sw00t/MyVoice-android/releases/download/v0.6-beta2/MyVoice-0.6-beta2.apk) · [Verify](0.6-beta2/README.md#verify-the-apk) |
| 0.6 Beta 1 | 2026-12-31 | 14:44:07 | [Download signed APK](https://github.com/sw00t/MyVoice-android/releases/download/v0.6-beta1/MyVoice-0.6-beta1.apk) · [Verify](0.6-beta1/README.md#verify-the-apk) |

The 1.0.0 and 0.6 Beta 2 rows show the unsigned build time in PST. GitHub published 1.0.0 on December 31, 2026 at 21:18:39 PST.

Unpublished test builds covered [sentence-aware paragraph breaks](0.6-beta3/README.md) and [ellipsis handling](0.6-beta4/README.md).

Previous development notes are preserved in the [0.5 Alpha 3](https://github.com/sw00t/MyVoice-android/blob/6dfdedd6aa90cc8171624dc2e77c7389698e14a4/ALPHA-0.5.md) and [0.4 Alpha 2](https://github.com/sw00t/MyVoice-android/blob/92a7bdf859f3e416f65755c5ae405ce913ab1900/ALPHA-0.4.md) snapshots.

## Original package archive

[Download all eight signed APKs](https://github.com/sw00t/MyVoice-android/raw/refs/heads/main/releases/MyVoice-APKs.tar.xz) · [SHA-256 checksums](SHA256SUMS)

Extract the archive and choose one APK. The archive uses the original package ID and cannot update the current app. The [model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8) is a separate download. These are test builds. Android may prevent installing a lower version over a higher one.

Build times come from the original signed APK files and use Pacific Standard Time (UTC−08:00).

| Version | Build date | Time (PST) | Change | Sanitized source |
|---|---|---|---|---|
| v0.3-alpha5 | 2026-12-31 | 10:23:56 | Dedicated pause button graphic | [Browse](https://github.com/sw00t/MyVoice-android/tree/072a73911b71a514964ca55eb973f9f7d96a4d3a) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/072a73911b71a514964ca55eb973f9f7d96a4d3a.zip) |
| v0.3-alpha4 | 2026-12-31 | 10:17:32 | Cancellable three-second auto-insert | [Browse](https://github.com/sw00t/MyVoice-android/tree/1522aff32ffed3036bedef68e6b11610d1264c7e) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/1522aff32ffed3036bedef68e6b11610d1264c7e.zip) |
| v0.3-alpha3 | 2026-12-31 | 10:07:53 | One-tap keyboard switching | [Browse](https://github.com/sw00t/MyVoice-android/tree/97394b3345921fe5ad702ad789e9c3b07954b038) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/97394b3345921fe5ad702ad789e9c3b07954b038.zip) |
| v0.3-alpha2 | 2026-12-31 | 09:49:48 | Keyboard picker and bottom controls | [Browse](https://github.com/sw00t/MyVoice-android/tree/0a6a4d9dee6c489b7074ab70ba45e9880c2898aa) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/0a6a4d9dee6c489b7074ab70ba45e9880c2898aa.zip) |
| v0.3-alpha1 | 2026-12-31 | 09:41:26 | Voice keyboard with draft preview | [Browse](https://github.com/sw00t/MyVoice-android/tree/2953c2d7292a67f164b54e55be9f5091804b3bdd) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/2953c2d7292a67f164b54e55be9f5091804b3bdd.zip) |
| v0.2-alpha2 | 2026-12-31 | 09:36:17 | Adaptive launcher icon and transcript sizing | [Browse](https://github.com/sw00t/MyVoice-android/tree/1f7f86ea1093ee1d328ed45437b186e2ca8f324f) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/1f7f86ea1093ee1d328ed45437b186e2ca8f324f.zip) |
| v0.2-alpha1 | 2026-12-31 | 09:22:10 | Long-form dictation, pause and resume | [Browse](https://github.com/sw00t/MyVoice-android/tree/4c75c3e905c209acdc71809208d93ef7dbb46e7d) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/4c75c3e905c209acdc71809208d93ef7dbb46e7d.zip) |
| v0.1-alpha1 | 2026-12-31 | 08:57:00 | Offline transcription and local model verification | [Browse](https://github.com/sw00t/MyVoice-android/tree/93a4690e5f6411cdb62fa2c50b0014efa3c682c8) · [ZIP](https://github.com/sw00t/MyVoice-android/archive/93a4690e5f6411cdb62fa2c50b0014efa3c682c8.zip) |

## Verify the original archive

On macOS, run these commands in the download directory. Each APK should report `OK`.

```sh
mkdir -p MyVoice-APKs
tar -xJf MyVoice-APKs.tar.xz -C MyVoice-APKs
cd MyVoice-APKs
shasum -a 256 -c SHA256SUMS
```

All eight archived packages use the same prototype signing certificate. Verify a package with Android SDK Build Tools.

```sh
apksigner verify --print-certs MyVoice-0.3-alpha5.apk
```

Expected certificate SHA-256 digest

```text
4dd060768e5fad89ad32ea66f0f4bf6e0e3c5fa9e1bd7d45db92615c5dfded2f
```

The archive contains only APKs and their checksums. Source links point to the corresponding sanitized repository snapshots.
