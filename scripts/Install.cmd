@echo off
cd /d "%~dp0"
where py >nul 2>&1
if errorlevel 1 (
  python "%~dp0device.py" install
) else (
  py -3 "%~dp0device.py" install
)
pause
