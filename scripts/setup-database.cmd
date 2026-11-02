@echo off
rem ---------------------------------------------------------------------
rem  Creates the reclaim_db database and its tables (safe to re-run).
rem  Usage:  scripts\setup-database.cmd            (creates schema only)
rem          scripts\setup-database.cmd sample     (also loads demo data)
rem  Logs in with the private admin file set in config.cmd.
rem ---------------------------------------------------------------------
call "%~dp0config.cmd"
if not exist "%DB_ADMIN_CNF%" (
    echo ERROR: Database login file not found: %DB_ADMIN_CNF%
    exit /b 1
)
"%MYSQL_BIN%\mysql.exe" --defaults-file="%DB_ADMIN_CNF%" < "%RECLAIM_ROOT%\database\schema.sql"
if errorlevel 1 (
    echo ERROR: Could not create the schema. Is the database running on port %DB_PORT%?
    exit /b 1
)
echo Schema ready.
if /i "%~1"=="sample" (
    "%MYSQL_BIN%\mysql.exe" --defaults-file="%DB_ADMIN_CNF%" < "%RECLAIM_ROOT%\database\sample_data.sql"
    echo Sample data loaded.
)
