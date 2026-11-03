@echo off
rem ---------------------------------------------------------------------
rem  Gives an existing ReClaim account the administrator role.
rem  Usage:  scripts\make-admin.cmd name@example.com
rem
rem  There is no built-in administrator and no default password: register
rem  the account normally on the website (with its own strong password),
rem  then run this once. It logs in with the private admin file set in
rem  config.cmd and records the change in the audit log.
rem ---------------------------------------------------------------------
setlocal
call "%~dp0config.cmd"
if "%~1"=="" (
    echo Usage: scripts\make-admin.cmd name@example.com
    exit /b 1
)
set "EMAIL=%~1"
rem Only plain email characters are accepted, so the value is safe inside the SQL below.
echo %EMAIL%| "%FINDSTR%" /R /X /C:"[A-Za-z0-9._+-][A-Za-z0-9._+-]*@[A-Za-z0-9.-][A-Za-z0-9.-]*" >nul
if errorlevel 1 (
    echo ERROR: "%EMAIL%" is not a valid email address.
    exit /b 1
)
if not exist "%DB_ADMIN_CNF%" (
    echo ERROR: Database login file not found: %DB_ADMIN_CNF%
    exit /b 1
)
set "CHANGED="
for /f %%N in ('call "%MYSQL_BIN%\mysql.exe" --defaults-file^="%DB_ADMIN_CNF%" -N -e "UPDATE reclaim_db.users SET role='ADMIN' WHERE email='%EMAIL%' AND is_active=1 AND role='USER'; SET @n=ROW_COUNT(); INSERT INTO reclaim_db.audit_log (action, entity, entity_id, details) SELECT 'ADMIN_GRANTED', 'USER', id, 'Granted with scripts/make-admin.cmd' FROM reclaim_db.users WHERE email='%EMAIL%' AND @n=1; SELECT @n;"') do set "CHANGED=%%N"
if "%CHANGED%"=="1" (
    echo %EMAIL% is now an administrator. The change applies on that user's next page load.
    exit /b 0
)
echo ERROR: No active, non-admin account with the email %EMAIL% was found, or the database is not running.
exit /b 1
