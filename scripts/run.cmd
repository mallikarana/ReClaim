@echo off
rem ---------------------------------------------------------------------
rem  One-click demo start:
rem    1. starts the ReClaim MariaDB instance if it is not already running,
rem       then proves it is the right database and that its tables are healthy
rem    2. builds the WAR with Maven (this also runs the unit tests)
rem    3. deploys it to Tomcat, starts Tomcat and waits for the application
rem  Then open http://localhost:8080/reclaim/
rem ---------------------------------------------------------------------
setlocal
call "%~dp0config.cmd"

echo [1/3] Checking the database on port %DB_PORT%...
if not exist "%DB_ADMIN_CNF%" (
    echo ERROR: Database login file not found: %DB_ADMIN_CNF%
    echo Set up the database instance first. See docs\ReClaim_Team_Guide.md, Part 13.
    goto fail
)
rem Already running? Decided by logging in and by the server's own process, not by
rem netstat: Windows can list a port as LISTENING for a while after the server exits.
call :db_is_ours
if not errorlevel 1 goto db_ok
if defined RUNNING_DATADIR (
    echo ERROR: Another database is using port %DB_PORT%: %RUNNING_DATADIR%
    echo Stop it first. This script only starts and uses this project's own database.
    goto fail
)
call :db_process_alive
if not errorlevel 1 (
    echo       The database process already exists. Waiting for it, not starting a second one.
    goto db_wait
)
if exist "%DB_PID%" echo WARNING: The last database shutdown was not clean. MariaDB will check its files while starting.

if not exist "%DB_INI%" (
    echo ERROR: Database settings not found: %DB_INI%
    echo Set up the database instance first. See docs\ReClaim_Team_Guide.md, Part 13.
    goto fail
)
rem Safety guard: never start MariaDB on XAMPP's own data directory or on another port.
rem Checks settings such as datadir= and innodb_data_home_dir=, but not # comment lines.
"%FINDSTR%" /I /R /C:"^[^#]*data[^=]*=.*xampp" "%DB_INI%" >nul
if not errorlevel 1 (
    echo ERROR: %DB_INI% points at XAMPP's data directory. Refusing to start.
    goto fail
)
"%FINDSTR%" /R /C:"^port=%DB_PORT%" "%DB_INI%" >nul
if errorlevel 1 (
    echo ERROR: %DB_INI% does not use port %DB_PORT%. Refusing to start.
    goto fail
)
echo       Starting the ReClaim database...
rem Do not change this line without re-testing it. MariaDB needs standard handles that stay
rem valid. If they depend on a console that disappears (mysqld.exe started directly by "start"
rem or hidden), table files can take them over and log lines are written into the tables.
rem Here stdin, stdout and stderr are real files, and cmd.exe keeps the console alive.
start "ReClaim Database" /min cmd /c ""%MYSQL_BIN%\mysqld.exe" --defaults-file="%DB_INI%" --standalone <nul >>"%DB_LAUNCH_LOG%" 2>&1"

rem Logging in and finding this project's own data directory proves this really is our database.
:db_wait
set /a TRIES=0
:db_try
call :db_is_ours
if not errorlevel 1 goto db_ok
set /a TRIES+=1
if %TRIES% geq 30 (
    echo ERROR: Could not log in to the ReClaim database on port %DB_PORT%.
    echo Either it failed to start, or another program or database is using that port.
    if defined RUNNING_DATADIR echo The database on that port uses a different data directory: %RUNNING_DATADIR%
    echo Check the log: %DB_LOG%
    goto fail
)
ping -n 2 127.0.0.1 >nul
goto db_try
:db_ok

rem Any line that does not end in OK is a problem, and is shown on screen.
"%MYSQL_BIN%\mysqlcheck.exe" --defaults-file="%DB_ADMIN_CNF%" --check --databases mysql reclaim_db 2>&1 | "%FINDSTR%" /V /R /C:"OK$"
if not errorlevel 1 (
    echo ERROR: The database failed its table check. Do not use it until this is resolved.
    echo See docs\ReClaim_Team_Guide.md, Part 13.
    goto fail
)

rem The application's own restricted account must be able to read its database.
set "MYSQL_PWD="
for /f "usebackq tokens=1,* delims==" %%A in ("%DB_APP_PROPS%") do if /I "%%A"=="db.password" set "MYSQL_PWD=%%B"
"%MYSQL_BIN%\mysql.exe" --no-defaults --protocol=tcp --host=127.0.0.1 --port=%DB_PORT% --user=reclaim_app -N -e "SELECT COUNT(*) FROM reclaim_db.users" >nul 2>nul
set "APP_LOGIN=%errorlevel%"
set "MYSQL_PWD="
if not "%APP_LOGIN%"=="0" (
    echo ERROR: The application account could not read reclaim_db. Check %DB_APP_PROPS%
    goto fail
)
echo       The database is running and healthy.

echo [2/3] Building ReClaim...
echo Project root: %RECLAIM_ROOT%
echo Maven command: %MVN%
pushd "%RECLAIM_ROOT%"
call "%MVN%" -B clean package
echo Maven returned: %errorlevel%
if errorlevel 1 (
    popd
    echo ERROR: The build or a unit test failed. See the messages above.
    goto fail
)
popd

echo [3/3] Deploying to Tomcat...
copy /y "%RECLAIM_ROOT%\target\reclaim.war" "%CATALINA_HOME%\webapps\reclaim.war" >nul
if errorlevel 1 (
    echo ERROR: Could not copy reclaim.war into Tomcat.
    goto fail
)

call :tomcat_running
if not errorlevel 1 (
    echo       Tomcat is already running. It picks up the new reclaim.war by itself.
    goto app_wait
)
netstat -an | "%FINDSTR%" /R /C:":8080 .*LISTENING" >nul
if not errorlevel 1 (
    echo ERROR: Port 8080 is used by another program, such as XAMPP's Tomcat. Stop it and try again.
    goto fail
)
call "%CATALINA_HOME%\bin\startup.bat"
:app_wait

rem Only report success when the application itself answers.
set /a TRIES=0
:app_try
"%CURL%" -f -s -m 3 -o nul http://localhost:8080/reclaim/login
if not errorlevel 1 goto app_ok
set /a TRIES+=1
if %TRIES% geq 30 (
    echo ERROR: ReClaim did not answer on http://localhost:8080/reclaim/
    echo Another program may be using port 8080, such as XAMPP's Tomcat. Stop it and try again.
    goto fail
)
ping -n 2 127.0.0.1 >nul
goto app_try
:app_ok

echo.
echo ReClaim is running at: http://localhost:8080/reclaim/
echo Stop it with scripts\stop.cmd
endlocal
exit /b 0

:fail
echo.
echo ReClaim was NOT started.
echo If the database is running, scripts\stop.cmd will shut it down safely.
pause
endlocal
exit /b 1

rem Succeeds if the process named in the database's PID file is alive.
:db_process_alive
set "DB_RUNNING_PID="
if not exist "%DB_PID%" exit /b 1
set /p DB_RUNNING_PID=<"%DB_PID%"
"%TASKLIST%" /FI "PID eq %DB_RUNNING_PID%" /FI "IMAGENAME eq mysqld.exe" /NH 2>nul | "%FINDSTR%" /I "mysqld.exe" >nul
exit /b %errorlevel%

rem Succeeds if the database answering on the port is this project's own instance,
rem by comparing its data directory with DB_DATADIR.
:db_is_ours
set "RUNNING_DATADIR="
for /f "delims=" %%D in ('call "%MYSQL_BIN%\mysql.exe" --defaults-file^="%DB_ADMIN_CNF%" --connect-timeout^=2 -N -r -e "SELECT @@datadir" 2^>nul') do set "RUNNING_DATADIR=%%D"
if /I "%RUNNING_DATADIR%"=="%DB_DATADIR%\" exit /b 0
exit /b 1

rem Succeeds if this project's own Tomcat (java.exe started from CATALINA_HOME) is running.
rem The process is checked, not the port: Windows does not always list a port as LISTENING.
:tomcat_running
"%POWERSHELL%" -NoProfile -Command "if (Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -like '*%CATALINA_HOME%*' }) { exit 0 } else { exit 1 }" >nul 2>nul
exit /b %errorlevel%
