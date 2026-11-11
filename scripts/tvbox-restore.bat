@echo off
setlocal
set PKG=com.v20.tvbox

echo.
echo === V20 TvBox restore ===
echo.

adb get-state >nul 2>&1
if errorlevel 1 (
  echo [!] No device. Connect the phone with USB debugging on.
  exit /b 1
)

echo [1/5] Restoring native resolution
adb shell wm size reset
adb shell wm density reset

echo [2/5] Restoring screen timeout (10 min)
adb shell settings put system screen_off_timeout 600000

echo [3/5] Re-enabling lockscreen and animations
adb shell settings put secure lockscreen_disabled 0
adb shell settings put global animator_duration_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global window_animation_scale 1

echo [4/5] Revoking app permission
adb shell pm revoke %PKG% android.permission.WRITE_SECURE_SETTINGS

echo [5/5] Home screen candidates on this device:
adb shell cmd package resolve-activity --brief -c android.intent.category.HOME
echo.
echo If Home still opens V20 TvBox, pick the stock launcher in:
echo   Settings - Apps - Default apps - Home app
echo   (or press Home and choose the stock launcher, then "Always")
echo.
echo Optional: remove the app entirely
echo   adb uninstall %PKG%
echo.
