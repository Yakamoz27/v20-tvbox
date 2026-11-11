#!/usr/bin/env bash
set -uo pipefail

PKG="com.v20.tvbox"

echo "=== V20 TvBox restore ==="

adb shell wm size reset
adb shell wm density reset
adb shell settings put system screen_off_timeout 600000
adb shell settings put secure lockscreen_disabled 0
adb shell settings put global animator_duration_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global window_animation_scale 1
adb shell pm revoke "${PKG}" android.permission.WRITE_SECURE_SETTINGS || true

echo
echo "本机的桌面候选："
adb shell cmd package resolve-activity --brief -c android.intent.category.HOME
echo
echo "如果按 Home 仍进入 V20 TvBox，去「设置 › 应用 › 默认应用 › 桌面」改回原桌面。"
echo "彻底卸载：adb uninstall ${PKG}"
