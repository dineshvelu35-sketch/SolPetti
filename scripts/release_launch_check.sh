#!/usr/bin/env bash
# Installs the minified, sideload-signed release APK on the running emulator, cold-starts it,
# and fails if the process dies or logs a FATAL EXCEPTION (verifies R8/proguard rules at runtime).
set -euo pipefail
APK=$(ls release-apk/*.apk | head -1)
adb install -r "$APK"
adb logcat -c
adb shell am start -W -n com.solpetti.app/.MainActivity
sleep 25   # first launch decompresses the bundled dictionary
adb logcat -d > release-logcat.txt || true
if grep -q "FATAL EXCEPTION" release-logcat.txt; then grep -A30 "FATAL EXCEPTION" release-logcat.txt; exit 1; fi
adb shell pidof com.solpetti.app || { echo "release app process not running"; exit 1; }
ls -la /dev/null >/dev/null
adb shell ls -la /data/data/com.solpetti.app/files 2>/dev/null || true
echo "RELEASE_LAUNCH_OK"
