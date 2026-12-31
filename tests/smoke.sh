#!/bin/bash
set -eu
cd "$(dirname "$0")/../.build"
curl -fsSL https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime/1.22.0/onnxruntime-1.22.0.jar -o desktop.jar
curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o json.jar
curl -fsSL https://raw.githubusercontent.com/ggml-org/whisper.cpp/master/samples/jfk.wav -o voice.wav
shasum -a 256 -c <<'HASH'
41bb3b51b6a2e489cd39f538d5a1c74e4333845ab1ccad63e752b6f19ebeee45  desktop.jar
3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed  json.jar
59dfb9a4acb36fe2a2affc14bacbee2920ff435cb13cc314a08c13f66ba7860e  voice.wav
HASH
ffmpeg -y -loglevel error -i voice.wav -f s16le sample.pcm
bash ../compile.sh ../app/src/main/java/app/myvoice/android/Nano.kt ../tests/Smoke.kt -d smoke.jar
java -cp 'smoke.jar:kotlin-stdlib.jar:desktop.jar:json.jar' SmokeKt nano.onnx sample.pcm
