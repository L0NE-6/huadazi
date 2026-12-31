#!/usr/bin/env bash
# 一键发布：跑全部测试 → 来源自检 → 构建 Debug APK → 打源码包。
# 用法：ANDROID_HOME=/path/to/sdk bash scripts/make_release.sh
set -euo pipefail
cd "$(dirname "$0")/.."

: "${ANDROID_HOME:?请先设置 ANDROID_HOME}"
GRADLE="${GRADLE_HOME:+$GRADLE_HOME/bin/}gradle"

"$GRADLE" \
  :core:config:test \
  :core:prompt:test \
  :core:engine:test \
  :core:data:testDebugUnitTest \
  :hook:common:testDebugUnitTest \
  :hook:wechat:testDebugUnitTest \
  :app:assembleDebug --console=plain

python3 scripts/provenance_check.py

mkdir -p dist
cp -f app/build/outputs/apk/debug/app-debug.apk dist/echoreply-debug.apk

rm -f dist/echoreply-source.zip
zip -qr dist/echoreply-source.zip . \
  -x '*/build/*' 'build/*' '.gradle/*' '.kotlin/*' 'local.properties' \
     'dist/*' '*.keystore' '*.jks' '.git/*' '*.iml'

echo "OK:"
echo "  dist/echoreply-debug.apk"
echo "  dist/echoreply-source.zip"
