@echo off
set "JAVA_HOME=%APPDATA%\.minecraft\runtime\java-runtime-epsilon\windows-x64\25.0.1"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0"
call gradlew.bat runClient --no-daemon
pause
