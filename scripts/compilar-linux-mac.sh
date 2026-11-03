#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -z "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]]; then
  echo 'Necesitas definir ANDROID_HOME con la ruta de tu Android SDK.' >&2
  exit 1
fi
GRADLE_DIR=".gradle/bootstrap/gradle-8.13"
if [[ ! -x "$GRADLE_DIR/bin/gradle" ]]; then
  mkdir -p .gradle/bootstrap
  curl -fL https://services.gradle.org/distributions/gradle-8.13-bin.zip -o .gradle/bootstrap/gradle-8.13-bin.zip
  curl -fL https://services.gradle.org/distributions/gradle-8.13-bin.zip.sha256 -o .gradle/bootstrap/gradle-8.13-bin.zip.sha256
  (cd .gradle/bootstrap && echo "$(cat gradle-8.13-bin.zip.sha256 | awk '{print $1}')  gradle-8.13-bin.zip" | sha256sum --check)
  unzip -q .gradle/bootstrap/gradle-8.13-bin.zip -d .gradle/bootstrap
  rm .gradle/bootstrap/gradle-8.13-bin.zip .gradle/bootstrap/gradle-8.13-bin.zip.sha256
fi
"$GRADLE_DIR/bin/gradle" --no-daemon :app:assembleDebug
printf '\nAPK: app/build/outputs/apk/debug/app-debug.apk\n'
