#!/bin/bash
set -eu
cd "$(dirname "$0")/../.build"
d=../app/src/main/java/app/myvoice/android
bash ../compile.sh "$d/Segments.kt" "$d/Nano.kt" ../tests/LongForm.kt ../tests/Stream.kt -d stream.jar
java -cp stream.jar:kotlin-stdlib.jar LongFormKt
java -cp stream.jar:kotlin-stdlib.jar:desktop.jar:json.jar StreamKt nano.onnx sample.pcm
