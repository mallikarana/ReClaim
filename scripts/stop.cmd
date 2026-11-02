@echo off
rem ---------------------------------------------------------------------
rem  Stops Tomcat, then shuts the ReClaim database down gracefully so that
rem  it does not need crash recovery on its next start. It only reports
rem  success once the process has exited and the log records a clean stop.
rem ---------------------------------------------------------------------
setlocal
call "%~dp0config.cmd"
set "RESULT=0"

echo [1/2] Stopping Tomcat...
netstat -an | "%FINDSTR%" /R /C:":8080 .*LISTENING" >nul
if errorlevel 1 (
    echo       Tomcat is not running.
    goto stop_db
)
call "%CATALINA_HOME%\bin\shutdown.bat" >nul 2>nul
set /a TRIES=0
:tomcat_wait
netstat -an | "%FINDSTR%" /R /C:":8080 .*LISTENING" >nul
if errorlevel 1 (
    echo       Tomcat stopped.
    goto stop_db
)
set /a TRIES+=1
if %TRIES% geq 20 (
    echo WARNING: Port 8080 is still in use. Another program, such as XAMPP's Tomcat, may hold it.
    set "RESULT=1"
    goto stop_db
)
ping -n 2 127.0.0.1 >nul
goto tomcat_wait

:stop_db
echo [2/2] Stopping the database on port %DB_PORT%...
call :db_process_alive
set "DB_ALIVE=%errorlevel%"
netstat -an | "%FINDSTR%" /R /C:":%DB_PORT% .*LISTENING" >nul
if errorlevel 1 if not "%DB_ALIVE%"=="0" (
    echo       The database is not running.
    if exist "%DB_PID%" echo WARNING: Its last shutdown was not clean. MariaDB will check its files on the next start.
    goto done
)
if not exist "%DB_ADMIN_CNF%" (
    echo ERROR: Database login file not found: %DB_ADMIN_CNF%
    set "RESULT=1"
    goto done
)
call :count_clean_stops
set "CLEAN_BEFORE=%CLEAN_STOPS%"
set "STOP_PID=%DB_RUNNING_PID%"
"%MYSQL_BIN%\mysqladmin.exe" --defaults-file="%DB_ADMIN_CNF%" shutdown
if errorlevel 1 (
    echo ERROR: The database refused the shutdown request. It is still running.
    set "RESULT=1"
    goto done
)
rem MariaDB releases the port before it finishes writing its data, so the port is not enough.
rem Wait for the process to exit and for the PID file it removes at the end of a clean stop.
set /a TRIES=0
:db_wait
"%TASKLIST%" /FI "PID eq %STOP_PID%" /FI "IMAGENAME eq mysqld.exe" /NH 2>nul | "%FINDSTR%" /I "mysqld.exe" >nul
if errorlevel 1 if not exist "%DB_PID%" goto db_exited
set /a TRIES+=1
if %TRIES% geq 45 (
    echo ERROR: The database has not finished stopping after 45 seconds. Process: %STOP_PID%
    echo It was not forced to stop. Check the log: %DB_LOG%
    set "RESULT=1"
    goto done
)
ping -n 2 127.0.0.1 >nul
goto db_wait
:db_exited
call :count_clean_stops
if "%CLEAN_STOPS%"=="%CLEAN_BEFORE%" (
    echo ERROR: The database exited, but its log does not record a clean shutdown. Check: %DB_LOG%
    set "RESULT=1"
    goto done
)
echo       The database stopped cleanly.

:done
endlocal & exit /b %RESULT%

rem Succeeds if the process named in the database's PID file is alive.
:db_process_alive
set "DB_RUNNING_PID="
if not exist "%DB_PID%" exit /b 1
set /p DB_RUNNING_PID=<"%DB_PID%"
"%TASKLIST%" /FI "PID eq %DB_RUNNING_PID%" /FI "IMAGENAME eq mysqld.exe" /NH 2>nul | "%FINDSTR%" /I "mysqld.exe" >nul
exit /b %errorlevel%

:count_clean_stops
set "CLEAN_STOPS=0"
if not exist "%DB_LOG%" exit /b 0
for /f %%N in ('%FINDSTR% /C:"mysqld.exe: Shutdown complete" "%DB_LOG%" ^| %FIND% /C /V ""') do set "CLEAN_STOPS=%%N"
exit /b 0
