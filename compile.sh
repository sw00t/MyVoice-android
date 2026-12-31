#!/bin/bash
set -e
java -cp 'kotlin-compiler-embeddable.jar:kotlin-stdlib.jar:refl.jar:ann.jar:tr.jar:co.jar:kotlin-script-runtime.jar' org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 11 -cp kotlin-stdlib.jar:classes.jar:android-35/android.jar "$@"
