@echo off
chcp 65001 >nul
title VXCHANGE 开发模式
cd /d "%~dp0"

where mvn >nul 2>nul
if errorlevel 1 (
    echo [错误] 没有找到 Maven 命令。
    echo 请安装 Maven：https://maven.apache.org/download.cgi
    echo 并把 bin 目录加入系统环境变量 PATH。
    pause
    exit /b 1
)

where npm >nul 2>nul
if errorlevel 1 (
    echo [错误] 没有找到 Node.js / npm。
    echo 请安装 Node.js 18 以上版本：https://nodejs.org
    pause
    exit /b 1
)

echo 开发模式：后端 8080 + 前端 5173（改代码自动生效）
echo 关掉两个黑色窗口即可停止。
echo.

start "VXCHANGE-后端" cmd /k "cd /d %~dp0backend && mvn spring-boot:run"

timeout /t 8 >nul

start "VXCHANGE-前端" cmd /k "cd /d %~dp0frontend && npm run dev"

timeout /t 12 >nul
start http://127.0.0.1:5173
