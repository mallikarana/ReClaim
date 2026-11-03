@echo off
rem ---------------------------------------------------------------------
rem  Shared settings for the ReClaim helper scripts.
rem  Edit these paths if your tools are installed somewhere else.
rem ---------------------------------------------------------------------

rem Project root (folder above this scripts folder)
for %%I in ("%~dp0..") do set "RECLAIM_ROOT=%%~fI"

rem Apache Tomcat 10.1 (portable copy inside the project, git-ignored)
set "CATALINA_HOME=%RECLAIM_ROOT%\.tools\apache-tomcat-10.1.60"
rem Keep the JDK's internal NIO socket file in Tomcat's temp folder. Without this,
rem restricted Windows temp folders can stop Tomcat's HTTP connector from starting.
set "CATALINA_OPTS=-Djdk.net.unixdomain.tmpdir=%CATALINA_HOME%\temp"

rem Maven: use "mvn" from PATH if available, otherwise IntelliJ's bundled Maven
set "MVN=mvn"
where mvn >nul 2>nul
if errorlevel 1 set "MVN=C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2023.3.2\plugins\maven\lib\maven3\bin\mvn.cmd"

rem MariaDB programs come from XAMPP, but the data lives in an independent instance.
rem These scripts must never start MySQL on XAMPP's own data directory.
set "MYSQL_BIN=C:\xampp\mysql\bin"
set "DB_PORT=3400"
set "DB_INI=%RECLAIM_ROOT%\.tools\mariadb-3400\my.ini"
rem Admin login file (git-ignored, private). The password is only ever kept in this file.
set "DB_ADMIN_CNF=%RECLAIM_ROOT%\.tools\mariadb-3400\admin.cnf"
set "DB_LOG=%RECLAIM_ROOT%\.tools\mariadb-3400\data\mariadb-3400.err"
set "DB_DATADIR=%RECLAIM_ROOT%\.tools\mariadb-3400\data"
set "DB_PID=%RECLAIM_ROOT%\.tools\mariadb-3400\data\mariadb-3400.pid"
rem Anything the server prints before its own log is open. Normally stays empty.
set "DB_LAUNCH_LOG=%RECLAIM_ROOT%\.tools\mariadb-3400\launch.log"
rem The application's restricted database login (git-ignored).
set "DB_APP_PROPS=%RECLAIM_ROOT%\src\main\resources\db.properties"

rem Full paths so the Windows tools are used even if Git's Unix tools are on PATH
set "FINDSTR=%SystemRoot%\System32\findstr.exe"
set "CURL=%SystemRoot%\System32\curl.exe"
set "FIND=%SystemRoot%\System32\find.exe"
set "TASKLIST=%SystemRoot%\System32\tasklist.exe"
set "POWERSHELL=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
