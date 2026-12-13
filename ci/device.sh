#!/usr/bin/env bash
set -euo pipefail
adb shell wm size 1080x2160
adb shell wm density 420
adb shell mkdir -p /data/local/tmp/bwrcart
for apk in dist-apks/*.apk; do
  adb install -r -t "$apk"
done
trap 'adb pull /data/local/tmp/bwrcart screens' EXIT
adb shell am instrument -w in.bwrcart.app.customer.test/androidx.test.runner.AndroidJUnitRunner | tee instrumentation.log
grep -Eq 'OK \([0-9]+ tests?\)' instrumentation.log
