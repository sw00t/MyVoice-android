#!/bin/bash
set -eu
cd "$(dirname "$0")/../.build"
d=../app/src/main/java/app/myvoice/android
bash ../compile.sh "$d/EditorGate.kt" "$d/Segments.kt" ../tests/EditorGateTest.kt ../tests/LongForm.kt -d keyboard-tests.jar
java -cp keyboard-tests.jar:kotlin-stdlib.jar EditorGateTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar LongFormKt
