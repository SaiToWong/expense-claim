@echo off
setlocal EnableExtensions

set "JAVA_HOME=C:\jdk-17.0.19+10"
set "NODE_HOME=C:\node-v22.20.0-win-x64\node-v22.20.0-win-x64"
set "MVND_HOME=C:\maven-mvnd-1.0.6-windows-amd64"

if not exist "%JAVA_HOME%\bin\java.exe" (
  echo Missing "%JAVA_HOME%\bin\java.exe"
  exit /b 1
)
if not exist "%NODE_HOME%\node.exe" (
  echo Missing "%NODE_HOME%\node.exe"
  exit /b 1
)
if not exist "%NODE_HOME%\npm.cmd" (
  echo Missing "%NODE_HOME%\npm.cmd"
  exit /b 1
)
if not exist "%MVND_HOME%\bin" (
  echo Missing "%MVND_HOME%\bin"
  exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%MVND_HOME%\bin;%NODE_HOME%;%PATH%"

pushd "%~dp0.."
set "REPO=%CD%"
popd

cd /d "%REPO%\frontend"
call npm ci
if errorlevel 1 exit /b 1
call npm run build
if errorlevel 1 exit /b 1

node "%REPO%\scripts\check-same-origin.mjs"
if errorlevel 1 exit /b 1

if exist "%REPO%\backend\src\main\resources\static" rmdir /s /q "%REPO%\backend\src\main\resources\static"
mkdir "%REPO%\backend\src\main\resources\static"
xcopy /e /i /y "%REPO%\frontend\dist\*" "%REPO%\backend\src\main\resources\static\"
if errorlevel 1 exit /b 1

cd /d "%REPO%\backend"
call mvnd -B -DskipTests package
if errorlevel 1 exit /b 1

echo Built "%REPO%\backend\target\expense-claim-ai-agent-backend-0.2.0.jar"
echo UI files are in frontend\dist and copied into the jar.
exit /b 0
