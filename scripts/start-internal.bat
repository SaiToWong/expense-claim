@echo off
setlocal EnableExtensions

set "JAVA_HOME=C:\jdk-17.0.19+10"
set "PGBIN=C:\Users\aws\Downloads\pgsql\bin"
set "PGDATA=C:\Users\aws\Downloads\pgdata"

if not exist "%JAVA_HOME%\bin\java.exe" (
  echo Missing "%JAVA_HOME%\bin\java.exe"
  exit /b 1
)
if not exist "%PGBIN%\pg_ctl.exe" (
  echo Missing "%PGBIN%\pg_ctl.exe"
  exit /b 1
)
if not exist "%PGDATA%\PG_VERSION" (
  echo PostgreSQL data directory is not initialized. Run scripts\init-postgres-zip.bat once.
  exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"

pushd "%~dp0.."
set "REPO=%CD%"
popd

"%PGBIN%\pg_ctl.exe" -D "%PGDATA%" status >nul 2>&1
if errorlevel 1 (
  echo Starting PostgreSQL on localhost:5432 only.
  "%PGBIN%\pg_ctl.exe" -D "%PGDATA%" -l "%PGDATA%\postgres.log" -o "-h localhost -p 5432" start
  if errorlevel 1 exit /b 1
)

set "PGPASSWORD=expense"
set "LISTEN_FILE=%TEMP%\expense-claim-listen.txt"
"%PGBIN%\psql.exe" -U expense -h 127.0.0.1 -p 5432 -d expense_claim -tAc "SHOW listen_addresses;" > "%LISTEN_FILE%"
if errorlevel 1 (
  echo Cannot query PostgreSQL on 127.0.0.1:5432 as user expense, database expense_claim.
  exit /b 1
)
findstr /L "*" "%LISTEN_FILE%" >nul
if not errorlevel 1 (
  echo Refusing to start: PostgreSQL listen_addresses is not localhost-only.
  echo Do not expose port 5432. Set listen_addresses to localhost and restart PostgreSQL.
  exit /b 1
)

set "SERVER_PORT=80"
set "SERVER_ADDRESS=0.0.0.0"
set "APP_DB_URL=jdbc:postgresql://127.0.0.1:5432/expense_claim"
set "APP_DB_USERNAME=expense"
set "APP_DB_PASSWORD=expense"
set "APP_DB_DRIVER=org.postgresql.Driver"
set "APP_STATIC_DIR=%REPO%\frontend\dist"
set "APP_STORAGE_ROOT=%REPO%\data\object-storage"

if not exist "%APP_STATIC_DIR%\index.html" (
  echo Missing "%APP_STATIC_DIR%\index.html". Run scripts\build-internal.bat first.
  exit /b 1
)
if not exist "%REPO%\backend\target\expense-claim-ai-agent-backend-0.2.0.jar" (
  echo Missing the jar. Run scripts\build-internal.bat first.
  exit /b 1
)
if not exist "%APP_STORAGE_ROOT%" mkdir "%APP_STORAGE_ROOT%"

echo.
echo Expense Claim is starting. UI and API are this one Java process on port 80.
echo Colleagues open http://^<company-ip^>/ from ipconfig. Not localhost:8080.
echo Keep this window open. Signing out, sleep, or shutdown stops the site.
echo PostgreSQL stays on localhost:5432. Do not publish that port or the DB password.
echo.

java -jar "%REPO%\backend\target\expense-claim-ai-agent-backend-0.2.0.jar"
set "APP_ERR=%ERRORLEVEL%"
if not "%APP_ERR%"=="0" (
  echo.
  echo The app exited with code %APP_ERR%.
  echo If the log says "Address already in use" or "Access is denied", port 80 did not open.
  echo Windows does not normally require Administrator for Java to listen on port 80.
  echo It fails when another program already has the port, or the listen is blocked.
  echo Caddy in your user folder also has to bind port 80, so it does not bypass that.
  echo Ask IT to free TCP 80 or allow inbound TCP 80. Do not ask them to open 5432.
  echo See README section: 公司内网部署.
)
exit /b %APP_ERR%
