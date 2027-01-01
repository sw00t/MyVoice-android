#!/bin/bash
set -eu
cd "$(dirname "$0")/../.build"
d=../app/src/main/java/app/myvoice/android
bash ../compile.sh "$d/VoiceControls.kt" ../tests/VoiceControlsTest.kt ../tests/CountdownTest.kt "$d/EditorGate.kt" "$d/TextScale.kt" ../tests/TextScaleTest.kt "$d/Segments.kt" ../tests/EditorGateTest.kt ../tests/LongForm.kt "$d/IdleRelease.kt" ../tests/MemoryTest.kt ../tests/ParagraphTest.kt ../tests/ReturnTest.kt -d keyboard-tests.jar
java -cp keyboard-tests.jar:kotlin-stdlib.jar EditorGateTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar VoiceControlsTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar CountdownTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar TextScaleTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar LongFormKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar MemoryTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar ParagraphTestKt
java -cp keyboard-tests.jar:kotlin-stdlib.jar ReturnTestKt
