#!/usr/bin/env bash
# Robolectric 4.16.1 downloads the SDK 34 runtime separately from Gradle.
set -euo pipefail
version=14-robolectric-10818077-i7
folder=org/robolectric/android-all-instrumented/$version
mkdir -p "$HOME/.m2/repository/$folder"
cd "$HOME/.m2/repository/$folder"
fetch_runtime() {
  local file="android-all-instrumented-$version.$1" sha="$2" repo
  if ! echo "$sha  $file" | sha256sum --check --status 2>/dev/null; then
    for repo in https://repo.maven.apache.org/maven2 https://maven-central.storage-download.googleapis.com/maven2 https://repo1.maven.org/maven2; do
      if curl --fail --silent --show-error --location --retry 1 --retry-max-time 10 --max-time 120 -o "$file.tmp" "$repo/$folder/$file" &&
         echo "$sha  $file.tmp" | sha256sum --check; then
        mv "$file.tmp" "$file"
        break
      fi
    done
  fi
  echo "$sha  $file" | sha256sum --check
  sha512sum "$file" | cut -d' ' -f1 | tr -d '\n' > "$file.sha512"
}
fetch_runtime pom 66fd972dda30382c94afc84414cdb62bfdd7a43ddd558ccda0f04a92ab9aea1a
fetch_runtime jar 3fdac2d463f431c6b8d83b9d0ca739e795de75fffedee648c6761bd4bd864701
