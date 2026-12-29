@echo off
title Vailor Server
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "starter\start.ps1"
echo.
pause
