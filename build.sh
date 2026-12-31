#!/bin/bash
set -euo pipefail
umask 077
root=$(cd "$(dirname "$0")" && pwd)
sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export PATH="${BUILD_TOOLS:-$sdk/build-tools/35.0.0}:$PATH"
platform="$sdk/platforms/android-35"
mkdir -p "$root/.build"
cd "$root/.build"
if [[ "${PREVIEW:-0}" == 1 ]]; then
  bash "$root/check-signing.sh"
elif [[ -e dev.p12 || -e keypass ]] && [[ ! -s dev.p12 || ! -s keypass ]]; then
  echo 'Incomplete signing files. Refusing to replace either file.' >&2
  exit 1
fi
ln -sfn "$platform" android-35
fetch(){
  if [[ ! -f "$2" ]]; then curl -fLsS "$1" -o "$2.part"; mv "$2.part" "$2"; fi
}
m=https://repo.maven.apache.org/maven2
k=$m/org/jetbrains/kotlin
fetch $m/com/microsoft/onnxruntime/onnxruntime-android/1.22.0/onnxruntime-android-1.22.0.aar ort.aar
for a in kotlin-compiler-embeddable kotlin-stdlib kotlin-script-runtime; do fetch $k/$a/2.1.20/$a-2.1.20.jar $a.jar; done
fetch $k/kotlin-reflect/1.6.10/kotlin-reflect-1.6.10.jar refl.jar
fetch $m/org/jetbrains/annotations/13.0/annotations-13.0.jar ann.jar
fetch $m/org/jetbrains/intellij/deps/trove4j/1.0.20200330/trove4j-1.0.20200330.jar tr.jar
fetch $m/org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.8.0/kotlinx-coroutines-core-jvm-1.8.0.jar co.jar
fetch https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.8.34/r8-8.8.34.jar r8.jar
shasum -a 256 -c "$root/dependencies.sha256"
unzip -oq ort.aar classes.jar 'jni/arm64-v8a/*.so'
mkdir -p lib/arm64-v8a dex
cp jni/arm64-v8a/*.so lib/arm64-v8a/
src="$root/app/src/main"
name=MyVoice
if [[ "${PREVIEW:-0}" == 1 ]]; then
  name=MyVoice-Preview
  mkdir -p preview
  cp -R "$src/res" preview/
  sed -e 's/package="app.myvoice.android"/package="app.myvoice.android.preview"/' \
      -e 's/android:name="\./android:name="app.myvoice.android./g' \
      -e 's/android:label="MyVoice"/android:label="MyVoice Preview"/' \
      "$src/AndroidManifest.xml" > preview/AndroidManifest.xml
  sed 's/>MyVoice</>MyVoice Preview</' "$src/res/values/strings.xml" > preview/res/values/strings.xml
  src=preview
fi
aapt2 compile --dir "$src/res" -o resources.zip
aapt2 link resources.zip -I android-35/android.jar --manifest "$src/AndroidManifest.xml" -A "$root/notices" --output-text-symbols app-symbols.txt -o base.apk
# Use the linked drawable ID, including on rebuilds with different resource ordering.
pause_id=$(awk '$2=="drawable" && $3=="recording_pause" { print $4 }' app-symbols.txt)
test -n "$pause_id"
printf 'package app.myvoice.android\ninternal const val PAUSE_ART = %s\n' "$pause_id" > LinkedIcon.kt
keyboard_id=$(awk '$2=="drawable" && $3=="previous_keyboard" { print $4 }' app-symbols.txt)
test -n "$keyboard_id"
printf 'internal const val KEYBOARD_ART = %s\n' "$keyboard_id" >> LinkedIcon.kt
version=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$src/AndroidManifest.xml")
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+-alpha[0-9]+$ ]]
printf 'internal const val BUILD_LABEL = "%s"\n' "$version" >> LinkedIcon.kt
bash "$root/compile.sh" "$root/app/src/main/java" LinkedIcon.kt -d app.jar
java -cp r8.jar com.android.tools.r8.D8 --min-api 30 --lib android-35/android.jar --output dex app.jar classes.jar kotlin-stdlib.jar ann.jar
zip -q -0 base.apk lib/arm64-v8a/*.so
zip -qj base.apk dex/classes.dex
zipalign -f -P 16 4 base.apk aligned.apk
if [[ "${PREVIEW:-0}" != 1 && ! -f dev.p12 ]]; then
  openssl rand -hex 18 >keypass
  keytool -genkeypair -keystore dev.p12 -storepass:file keypass -alias test -keyalg RSA -validity 3650 -dname 'CN=MyVoice Prototype'
fi
apk="$root/$name-0.5-alpha3.apk"
apksigner sign --ks dev.p12 --ks-pass file:keypass --out "$apk" aligned.apk
apksigner verify --verbose "$apk"
zipalign -c -P 16 4 "$apk"
aapt dump permissions "$apk"
shasum -a 256 "$apk"
