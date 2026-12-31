#!/bin/bash
set -euo pipefail
expected=863baa869f9afd606762c44f02847ad56ea58af750bdb71407c886406f1a80b8
if [[ ! -s dev.p12 || ! -s keypass ]]; then
  echo 'MyVoice signing files missing. Restore the original pair in .build before continuing.' >&2
  exit 1
fi
actual=$(keytool -exportcert -keystore dev.p12 -storepass:file keypass -alias test | shasum -a 256 | awk '{print $1}')
if [[ "$actual" != "$expected" ]]; then
  echo 'Unexpected MyVoice certificate. Build stopped.' >&2
  exit 1
fi
