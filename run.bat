@echo off
setlocal
cd /d "%~dp0"
set "APP_JAR=%~dp0build\libs\text-macro-1.0.0-all.jar"
set "APP_JAVA="

for %%I in (javaw.exe) do set "APP_JAVA=%%~$PATH:I"
if not defined APP_JAVA if exist "C:\Program Files\Java\jdk-17\bin\javaw.exe" set "APP_JAVA=C:\Program Files\Java\jdk-17\bin\javaw.exe"

if not exist "%APP_JAR%" (
    call build.bat
    if errorlevel 1 exit /b 1
)

if not defined APP_JAVA (
    echo Java 17 or newer was not found.
    pause
    exit /b 1
)

start "" "%APP_JAVA%" -Xms16m -Xmx256m -XX:+UseSerialGC -Dfile.encoding=UTF-8 -jar "%APP_JAR%"
