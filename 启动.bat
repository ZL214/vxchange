@echo off
chcp 65001 >nul
title VXCHANGE 游戏账号担保交易平台
cd /d "%~dp0backend"

set "JAVA_EXE="

:: 1. 优先用 JAVA_HOME
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)

:: 2. 再试常见安装路径
if not defined JAVA_EXE (
    for %%p in (
        "D:\dev\envs\jdk-21\bin\java.exe"
        "C:\Program Files\Java\jdk-21\bin\java.exe"
        "C:\Program Files\Eclipse Adoptium\jdk-21*\bin\java.exe"
    ) do (
        if not defined JAVA_EXE if exist %%p set "JAVA_EXE=%%~p"
    )
)

:: 3. 最后用 PATH 里的 java
if not defined JAVA_EXE (
    where java >nul 2>nul
    if not errorlevel 1 set "JAVA_EXE=java"
)

if not defined JAVA_EXE goto nojava
if not exist "target\vxchange-server-1.0.0.jar" goto nojar

echo.
echo   ============================================
echo    VXCHANGE 游戏账号担保交易平台
echo    正在启动，请稍等 10 秒左右...
echo   ============================================
echo.

start "" "%JAVA_EXE%" -jar "target\vxchange-server-1.0.0.jar"

echo   启动后浏览器会自动打开 http://localhost:8080
echo   关闭本窗口不会停止服务，停止服务请双击「停止.bat」
echo.
timeout /t 12 >nul
start http://localhost:8080
exit /b

:nojava
echo.
echo   [错误] 没有找到 Java。
echo   请安装 JDK 21：https://adoptium.net/temurin/releases/?version=21
echo   安装后如果还是不行，把 Java 的 bin 目录加入系统环境变量 PATH。
echo.
pause
exit /b

:nojar
echo.
echo   [错误] 没有找到 target\vxchange-server-1.0.0.jar
echo   说明后端还没编译。请在 backend 目录执行：
echo.
echo       mvn -DskipTests package
echo.
echo   （前端也需要先打包，详见 README）
echo.
pause
exit /b
