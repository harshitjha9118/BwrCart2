#!/usr/bin/env bash
set -euo pipefail
variant=Debug
if [[ -n ${KEYSTORE_BASE64:-} ]]; then
  : "${KEY_PASSWORD:?}" "${STORE_PASSWORD:?}"
  export KEYSTORE_PATH="$RUNNER_TEMP/upload.jks"
  trap 'rm -f "$KEYSTORE_PATH"' EXIT
  printf %s "$KEYSTORE_BASE64" | base64 --decode > "$KEYSTORE_PATH"
  unset KEYSTORE_BASE64
  variant=Release
fi
./gradlew testDebugUnitTest :app:assemble$variant :partner:assemble$variant :admin:assemble$variant
tools="$ANDROID_HOME/build-tools/36.0.0"
mkdir -p dist-apks
verify_apk() {
  local apk="$1/build/outputs/apk/${variant,,}/$1-${variant,,}.apk"
  "$tools/apksigner" verify --verbose --print-certs "$apk"
  "$tools/aapt" dump badging "$apk" > "$1/build/badging.txt"
  grep -F "package: name='in.bwrcart.app.$2'" "$1/build/badging.txt"
  grep -F "launchable-activity:" "$1/build/badging.txt"
  cp "$apk" "dist-apks/BwrCart-$3.apk"
}
verify_apk app customer Customer
verify_apk partner partner Rider
verify_apk admin admin Admin
(cd dist-apks && sha256sum *.apk | tee SHA256SUMS)
if [[ -n ${GITHUB_STEP_SUMMARY:-} ]]; then
  echo "### $variant APKs for $GITHUB_SHA" >> "$GITHUB_STEP_SUMMARY"
  sed 's/^/    /' dist-apks/SHA256SUMS >> "$GITHUB_STEP_SUMMARY"
fi
