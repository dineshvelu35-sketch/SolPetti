#!/usr/bin/env bash
# Compose UI smoke tests with a hard time limit; on failure prints logcat, screen contents and
# the app's main-thread stack so hangs can be diagnosed from the job log.
set -uo pipefail
adb root >/dev/null 2>&1 || true
adb logcat -c || true
timeout 600 ./gradlew connectedDebugAndroidTest --stacktrace
rc=$?
if [ $rc -ne 0 ]; then
  echo "=== instrumented tests failed (rc=$rc); diagnostics ==="
  PID=$(adb shell pidof com.solpetti.app.debug | tr -d '\r')
  adb shell dumpsys window | grep -E "mCurrentFocus|mFocusedApp" || true
  if [ -n "$PID" ]; then
    adb shell kill -3 "$PID"; sleep 5
    adb shell "cat /data/anr/traces.txt 2>/dev/null || ls -t /data/anr/ | head -1 | xargs -I{} cat /data/anr/{}" | awk '/"main"/,/^$/' | head -60
  fi
  adb logcat -d -v brief | grep -E "solpetti|AndroidRuntime|TestRunner|FATAL|ANR|Espresso|Splash" | grep -vE "BroadcastQueue|BackupManager" | tail -80
  find app/build/outputs/androidTest-results -name "*.xml" -exec cat {} \; 2>/dev/null | grep -E "testcase|failure" | head -40
  exit $rc
fi
