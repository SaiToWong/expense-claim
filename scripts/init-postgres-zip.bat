@echo off
setlocal EnableExtensions

rem First-time setup for the unzipped PostgreSQL on the company VM.
rem Refuses to run again once PG_VERSION exists, so it will not wipe pgdata.

set "PGBIN=C:\Users\aws\Downloads\pgsql\bin"
set "PGDATA=C:\Users\aws\Downloads\pgdata"
set "PWFILE=%TEMP%\expense-claim-pg-init-password.txt"

if not exist "%PGBIN%\initdb.exe" (
  echo Missing "%PGBIN%\initdb.exe"
  exit /b 1
)

if exist "%PGDATA%\PG_VERSION" (
  echo Data directory already initialized: "%PGDATA%"
  echo Refusing to run initdb again. Start with scripts\start-internal.bat
  exit /b 1
)

if not exist "%PGDATA%" mkdir "%PGDATA%"

powershell -NoProfile -Command "$p = Join-Path $env:TEMP 'expense-claim-pg-init-password.txt'; [IO.File]::WriteAllText($p, 'expense', (New-Object System.Text.UTF8Encoding $false))"
if errorlevel 1 exit /b 1

"%PGBIN%\initdb.exe" -D "%PGDATA%" -U expense --pwfile="%PWFILE%" -A scram-sha-256 -E UTF8 --no-locale
set "INIT_ERR=%ERRORLEVEL%"
del /q "%PWFILE%" 2>nul
if not "%INIT_ERR%"=="0" exit /b %INIT_ERR%

echo listen_addresses = 'localhost'>>"%PGDATA%\postgresql.auto.conf"
echo port = 5432>>"%PGDATA%\postgresql.auto.conf"

"%PGBIN%\pg_ctl.exe" -D "%PGDATA%" -l "%PGDATA%\postgres.log" -o "-h localhost -p 5432" start
if errorlevel 1 exit /b 1

set "PGPASSWORD=expense"
"%PGBIN%\psql.exe" -U expense -h 127.0.0.1 -p 5432 -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE expense_claim OWNER expense;"
if errorlevel 1 exit /b 1

echo PostgreSQL is listening on localhost:5432 only. Database expense_claim, user expense.
echo Do not change listen_addresses to * and do not open port 5432.
exit /b 0
