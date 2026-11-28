@echo off
setlocal

if "%JAVA_HOME%"=="" (
    for /f "delims=" %%I in ('powershell -NoProfile -Command "(Get-Command java -ErrorAction SilentlyContinue).Source | Split-Path | Split-Path"') do set "JAVA_HOME=%%I"
)

where mvn >nul 2>nul
if %errorlevel% equ 0 (
    mvn %*
    exit /b %errorlevel%
)

set "WRAPPER_DIR=%USERPROFILE%\.m2\wrapper"
set "MVN_VERSION=3.9.9"
set "MVN_HOME=%WRAPPER_DIR%\apache-maven-%MVN_VERSION%"
set "MVN_BIN=%MVN_HOME%\bin\mvn.cmd"

if not exist "%MVN_BIN%" (
    echo Maven not found on PATH. Downloading Apache Maven %MVN_VERSION%...
    if not exist "%WRAPPER_DIR%" mkdir "%WRAPPER_DIR%"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip' -OutFile '%WRAPPER_DIR%\apache-maven-%MVN_VERSION%-bin.zip'; Expand-Archive -Path '%WRAPPER_DIR%\apache-maven-%MVN_VERSION%-bin.zip' -DestinationPath '%WRAPPER_DIR%' -Force; Remove-Item '%WRAPPER_DIR%\apache-maven-%MVN_VERSION%-bin.zip'"
    if not exist "%MVN_BIN%" (
        echo Failed to download Apache Maven. Please install Maven or run from IntelliJ/VS Code Maven panel.
        pause
        exit /b 1
    )
)

call "%MVN_BIN%" %*
exit /b %errorlevel%
