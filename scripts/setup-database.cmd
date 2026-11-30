@echo off
rem ---------------------------------------------------------------------
rem  Creates the reclaim_db database and its tables, then applies every
rem  migration in database\migrations in name order (all safe to re-run).
rem  Take a backup before running it on a database that holds real data.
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
for %%F in ("%RECLAIM_ROOT%\database\migrations\*.sql") do (
    echo Applying migration %%~nxF...
    "%MYSQL_BIN%\mysql.exe" --defaults-file="%DB_ADMIN_CNF%" < "%%F"
    if errorlevel 1 (
        echo ERROR: Migration %%~nxF failed. Nothing after it was applied.
        exit /b 1
    )
)
echo Migrations applied.
if /i "%~1"=="sample" (
    "%MYSQL_BIN%\mysql.exe" --defaults-file="%DB_ADMIN_CNF%" < "%RECLAIM_ROOT%\database\sample_data.sql"
    echo Sample data loaded.
)
