@echo off
rem Starts the application from the sources (development mode).
setlocal
cd /d "%~dp0.."
call mvnw.cmd -q javafx:run
endlocal
