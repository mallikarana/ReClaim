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
netstat -an | "%FINDSTR%" /R /C:":%DB_PORT% .*LISTENING" >nul
if not errorlevel 1 goto db_wait

rem The port is closed, but the database may still be starting or shutting down.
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

rem Logging in, on the right port and data directory, proves this really is our database.
:db_wait
set /a TRIES=0
:db_try
"%MYSQL_BIN%\mysql.exe" --defaults-file="%DB_ADMIN_CNF%" --connect-timeout=2 -N -e "SELECT @@port, @@datadir" 2>nul | "%FINDSTR%" /I /R /C:"^%DB_PORT%.*mariadb-3400" >nul
if not errorlevel 1 goto db_ok
set /a TRIES+=1
if %TRIES% geq 30 (
    echo ERROR: Could not log in to the ReClaim database on port %DB_PORT%.
    echo Either it failed to start, or another program is using that port.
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
pushd "%RECLAIM_ROOT%"
call "%MVN%" -B -q clean package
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

netstat -an | "%FINDSTR%" /R /C:":8080 .*LISTENING" >nul
if errorlevel 1 (
    call "%CATALINA_HOME%\bin\startup.bat"
) else (
    echo       Port 8080 is already in use. Using the Tomcat that is running.
)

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
