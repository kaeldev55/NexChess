#!/usr/bin/env bash
# Runs the instrumented tests on the connected device and reports engine speed.
set -o pipefail
adb logcat -c
./gradlew :app:connectedDebugAndroidTest --stacktrace 2>&1 | tee -a build.log
status=$?
adb logcat -d -s NexChessPerf:I | grep -o 'start .*' | head -n 1 \
  | sed "s/^/::notice title=Engine on emulator::/"
exit $status
