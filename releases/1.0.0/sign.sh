#!/bin/bash
# Run locally. No signing secrets are sent to the build service.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
die() { echo "$*" >&2; exit 1; }
apk=MyVoice-1.0.0
src=$apk-unsigned.apk
[[ ! -e "$apk.apk" ]] || die "Move the existing $apk.apk before signing again."
[[ "$(shasum -a 256 "$src" | awk '{print $1}')" == 274db154b7cd05eb7555215b4ccbeee3f9a69c8ef5ddb0cc32e9380c1ff757d5 ]] || die "Unexpected APK checksum."
java -version >/dev/null 2>&1 || die "Install Java 21 first (a JDK is sufficient)."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
jar="${ANDROID_HOME:-$HOME/Library/Android/sdk}/build-tools/35.0.0/lib/apksigner.jar"
if [[ ! -f "$jar" ]]; then
  echo "Fetching Google's Android Build Tools 35.0.0 to obtain apksigner..."
  curl --proto '=https' --proto-redir '=https' -fsSL https://dl.google.com/android/repository/build-tools_r35_macosx.zip -o "$tmp/tools.zip"
  jar="$tmp/apksigner.jar"
  unzip -p "$tmp/tools.zip" android-15/lib/apksigner.jar > "$jar"
fi
[[ "$(shasum -a 256 "$jar" | awk '{print $1}')" == 00ef9948f843fe395d2440ae3ef41405b8040a6d5d46493bd1902ac0ee6deae7 ]] || die "Unexpected apksigner version."
key="${1:-$HOME/MyVoice-Recovery/recovery.pem}"
kit="${2:-$HOME/Downloads/MyVoice-Recovery-Kit}"
[[ -f "$key" ]] || die "Pass the absolute path of recovery.pem as argument 1."
if [[ ! -d "$kit" && -f "$kit.zip" ]]; then
  unzip -q "$kit.zip" MyVoice-Recovery-Kit/dev.p12 MyVoice-Recovery-Kit/password.oaep -d "$tmp"
  kit="$tmp/MyVoice-Recovery-Kit"
fi
[[ -f "$kit/dev.p12" && -f "$kit/password.oaep" ]] || die "Pass the absolute path of your extracted recovery kit as argument 2."
ssl=${OPENSSL:-openssl}
for candidate in /opt/homebrew/opt/openssl@3/bin/openssl /usr/local/opt/openssl@3/bin/openssl; do
  if [[ -z "${OPENSSL:-}" && -x "$candidate" ]]; then ssl=$candidate; break; fi
done
"$ssl" pkeyutl -decrypt -inkey "$key" -in "$kit/password.oaep" -pkeyopt rsa_padding_mode:oaep -pkeyopt rsa_oaep_md:sha256 -pkeyopt rsa_mgf1_md:sha256 |
  java -jar "$jar" sign --ks "$kit/dev.p12" --ks-key-alias test --ks-pass stdin --out "$tmp/output.apk" "$src"
java -jar "$jar" verify --print-certs "$tmp/output.apk" > "$tmp/result"
grep -Fxq 'Signer #1 certificate SHA-256 digest: 863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8' "$tmp/result" || die "Unexpected signer. No APK released."
mv "$tmp/output.apk" "$apk.apk"
shasum -a 256 "$apk.apk"
echo "Verified update ready: $PWD/$apk.apk"
