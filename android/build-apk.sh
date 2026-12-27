#!/usr/bin/env bash
# Gera o APK assinado e copia para ../letras.apk (https://letras.l1nea.com.br/letras.apk).
# Versão nova: suba versionCode/versionName em app/build.gradle antes de rodar.
set -e
TC="${ANDROID_TOOLCHAIN:-$HOME/android-toolchain}"
export JAVA_HOME="$(cygpath -w "$TC"/jdk-17*)"
export ANDROID_HOME="$(cygpath -w "$TC/sdk")"
cd "$(dirname "$0")"
echo "sdk.dir=$(cygpath -m "$TC/sdk")" > local.properties
"$TC"/gradle-8.7/bin/gradle --no-daemon --console=plain :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk ../letras.apk
echo "OK -> letras.apk"
