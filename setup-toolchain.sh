#!/bin/sh
# Recreates the build toolchain under /tmp (scratch) if the box was rebuilt.
set -e
ROOT=/tmp/android
mkdir -p "$ROOT" && cd "$ROOT"
[ -d sdk ] || {
  curl -sSL -o cmdline-tools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  mkdir -p sdk/cmdline-tools/latest
  unzip -q cmdline-tools.zip -d sdk/cmdline-tools/tmp
  cp -a sdk/cmdline-tools/tmp/cmdline-tools/. sdk/cmdline-tools/latest/
  rm -rf sdk/cmdline-tools/tmp cmdline-tools.zip
}
[ -d jdk17 ] || {
  curl -sSL -o jdk17.tar.gz "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
  mkdir -p jdk17 && tar xzf jdk17.tar.gz -C jdk17 --strip-components=1 && rm jdk17.tar.gz
}
[ -d gradle-8.7 ] || {
  curl -sSL -o gradle.zip https://services.gradle.org/distributions/gradle-8.7-bin.zip
  unzip -q gradle.zip && rm gradle.zip
}
export JAVA_HOME="$ROOT/jdk17"
yes | "$ROOT/sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ROOT/sdk" --licenses >/dev/null 2>&1 || true
"$ROOT/sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ROOT/sdk" "platforms;android-34" "build-tools;34.0.0" >/dev/null
echo "toolchain ready in $ROOT"
