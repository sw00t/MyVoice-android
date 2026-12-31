# Android releases

[Download all eight signed APKs](https://github.com/sw00t/MyVoice/raw/refs/heads/main/releases/MyVoice-APKs.tar.xz) · [SHA-256 checksums](SHA256SUMS)

Extract the archive and choose one APK. For a new installation use **MyVoice-0.3-alpha5.apk**. The [model](https://huggingface.co/gn64/cohere-transcribe-2-nano-onnx-int8) is a separate download. These are test builds. Android may prevent installing a lower version over a higher one.

| Version | Change | Sanitized source |
|---|---|---|
| v0.3-alpha5 | Dedicated pause button graphic | [Browse](https://github.com/sw00t/MyVoice/tree/072a73911b71a514964ca55eb973f9f7d96a4d3a) · [ZIP](https://github.com/sw00t/MyVoice/archive/072a73911b71a514964ca55eb973f9f7d96a4d3a.zip) |
| v0.3-alpha4 | Cancellable three-second auto-insert | [Browse](https://github.com/sw00t/MyVoice/tree/1522aff32ffed3036bedef68e6b11610d1264c7e) · [ZIP](https://github.com/sw00t/MyVoice/archive/1522aff32ffed3036bedef68e6b11610d1264c7e.zip) |
| v0.3-alpha3 | One-tap keyboard switching | [Browse](https://github.com/sw00t/MyVoice/tree/97394b3345921fe5ad702ad789e9c3b07954b038) · [ZIP](https://github.com/sw00t/MyVoice/archive/97394b3345921fe5ad702ad789e9c3b07954b038.zip) |
| v0.3-alpha2 | Keyboard picker and bottom controls | [Browse](https://github.com/sw00t/MyVoice/tree/0a6a4d9dee6c489b7074ab70ba45e9880c2898aa) · [ZIP](https://github.com/sw00t/MyVoice/archive/0a6a4d9dee6c489b7074ab70ba45e9880c2898aa.zip) |
| v0.3-alpha1 | Voice keyboard with draft preview | [Browse](https://github.com/sw00t/MyVoice/tree/2953c2d7292a67f164b54e55be9f5091804b3bdd) · [ZIP](https://github.com/sw00t/MyVoice/archive/2953c2d7292a67f164b54e55be9f5091804b3bdd.zip) |
| v0.2-alpha2 | Adaptive launcher icon and transcript sizing | [Browse](https://github.com/sw00t/MyVoice/tree/1f7f86ea1093ee1d328ed45437b186e2ca8f324f) · [ZIP](https://github.com/sw00t/MyVoice/archive/1f7f86ea1093ee1d328ed45437b186e2ca8f324f.zip) |
| v0.2-alpha1 | Long-form dictation, pause and resume | [Browse](https://github.com/sw00t/MyVoice/tree/4c75c3e905c209acdc71809208d93ef7dbb46e7d) · [ZIP](https://github.com/sw00t/MyVoice/archive/4c75c3e905c209acdc71809208d93ef7dbb46e7d.zip) |
| v0.1-alpha1 | Offline transcription and local model verification | [Browse](https://github.com/sw00t/MyVoice/tree/93a4690e5f6411cdb62fa2c50b0014efa3c682c8) · [ZIP](https://github.com/sw00t/MyVoice/archive/93a4690e5f6411cdb62fa2c50b0014efa3c682c8.zip) |

## Verify the downloads

On macOS, run these commands in the download directory. Each APK should report `OK`.

```sh
mkdir -p MyVoice-APKs
tar -xJf MyVoice-APKs.tar.xz -C MyVoice-APKs
cd MyVoice-APKs
shasum -a 256 -c SHA256SUMS
```

All eight packages use the same prototype signing certificate. Verify a package with Android SDK Build Tools.

```sh
apksigner verify --print-certs MyVoice-0.3-alpha5.apk
```

Expected certificate SHA-256 digest

```text
4dd060768e5fad89ad32ea66f0f4bf6e0e3c5fa9e1bd7d45db92615c5dfded2f
```

The archive contains only APKs and their checksums. Source links point to the corresponding sanitized repository snapshots.
