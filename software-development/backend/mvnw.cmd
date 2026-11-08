@echo off
setlocal
rem DailyLife Maven wrapper (Windows). Downloads Apache Maven 3.9.11 once, then runs it.
set "MVN_VERSION=3.9.11"
set "MVN_DIR=%USERPROFILE%\.m2\wrapper\apache-maven-%MVN_VERSION%"
if not exist "%MVN_DIR%\bin\mvn.cmd" (
  echo Downloading Apache Maven %MVN_VERSION% ...
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference='Stop';" ^
    "$z=Join-Path $env:TEMP 'apache-maven-%MVN_VERSION%-bin.zip';" ^
    "Invoke-WebRequest -UseBasicParsing -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip' -OutFile $z;" ^
    "New-Item -ItemType Directory -Force -Path (Join-Path $env:USERPROFILE '.m2\wrapper') | Out-Null;" ^
    "Expand-Archive -Force -Path $z -DestinationPath (Join-Path $env:USERPROFILE '.m2\wrapper');" ^
    "Remove-Item $z"
  if errorlevel 1 (
    echo Failed to download Maven. Check your internet connection.
    exit /b 1
  )
)
call "%MVN_DIR%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
