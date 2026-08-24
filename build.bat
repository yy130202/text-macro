@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat test fatJar --no-daemon
if errorlevel 1 (
    echo Build failed.
    exit /b 1
)
echo.
echo Build complete: build\libs\text-macro-1.0.0-all.jar
