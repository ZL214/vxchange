@echo off
chcp 65001 >nul
title 停止 VXCHANGE 服务

set "FOUND="
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
    set "FOUND=1"
    echo 正在停止进程 PID=%%a
    taskkill /f /pid %%a >nul 2>nul
)

if not defined FOUND (
    echo 8080 端口没有在运行的服务，可能已经停止了。
) else (
    echo.
    echo 服务已停止。
)
echo.
pause
