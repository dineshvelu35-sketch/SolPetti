#!/usr/bin/env bash
# Runs the Compose UI smoke tests with a hard time limit; on failure/timeout prints the
# relevant logcat and the on-screen UI hierarchy into the job log for diagnosis.
set -uo pipefail
adb logcat -c || true
timeout 1500 ./gradlew connectedDebugAndroidTest --stacktrace
rc=$?
if [ $rc -ne 0 ]; then
  echo "=== instrumented tests failed (rc=$rc); diagnostics ==="
  adb logcat -d -v brief | grep -E "solpetti|AndroidRuntime|TestRunner|DictionaryDb|FATAL|ANR|Compose|Espresso" | tail -400
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && adb shell cat /sdcard/ui.xml | sed 's/></>\n</g' | grep -oE 'text="[^"]+"|content-desc="[^"]+"' | head -80
  find app/build/outputs/androidTest-results -name "*.xml" -exec cat {} \; 2>/dev/null | grep -E "testcase|failure" | head -60
  exit $rc
fi
