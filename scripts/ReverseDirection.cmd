@echo off
setlocal
for /f "delims=" %%i in ('adb shell am get-current-user') do set "USERID=%%i"
if not defined USERID exit /b 1
adb shell "echo 270 > /storage/emulated/%USERID%/Android/data/com.limelight.vivopad2edition/files/vivopad-rotation"
echo Disconnect and reconnect the stream. Run AutoDirection.cmd to revert.
pause
