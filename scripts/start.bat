@echo off
echo Initializing environment and condensing windows...

:: 1. 配置免安裝工具路徑
set JAVA_HOME=C:\jdk-17.0.19+10
set NODE_HOME=C:\node-v22.20.0-win-x64\node-v22.20.0-win-x64
set MVND_HOME=C:\maven-mvnd-1.0.6-windows-amd64
:: 新增 Git 路徑 (請確認路徑與你解壓縮的位置一致)
set GIT_HOME=C:\PortableGit

:: 2. 定義精確專案路徑
set BACKEND_DIR=C:\Users\aws\Downloads\expense-claim-ai-agent-v0.2\backend
set FRONTEND_DIR=C:\Users\aws\Downloads\expense-claim-ai-agent-v0.2\frontend

:: ===================================================
:: 雙視窗整合啟動邏輯 (Tunnel 跑背景，Server 跑前景)
:: ===================================================

echo [1/2] Launching Backend + Tunnel in ONE window...
start "Backend Workspace" cmd /k "set JAVA_HOME=%JAVA_HOME%&& set PATH=%JAVA_HOME%\bin;%MVND_HOME%\bin;%NODE_HOME%;%GIT_HOME%\cmd;%%PATH%%&& cd /d %BACKEND_DIR%&& start /B npx localtunnel --port 8080 --subdomain my-expense-api-123 && mvnd spring-boot:run"

echo Waiting 5 seconds for backend to initialize...
timeout /t 5 /nobreak > nul

echo [2/2] Launching Frontend + Tunnel in ONE window...
start "Frontend Workspace" cmd /k "set PATH=%NODE_HOME%;%GIT_HOME%\cmd;%%PATH%%&& cd /d %FRONTEND_DIR%&& start /B npx localtunnel --port 5173 --subdomain my-expense-web-123 && npm run dev"

exit