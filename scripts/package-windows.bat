@echo off
rem ---------------------------------------------------------------------------
rem Builds a portable Windows application in dist\MicroPythonTester.
rem
rem The result is a self-contained folder: it bundles its own Java runtime, so
rem the target computer does not need Java installed. Copy the folder anywhere
rem (for example to a USB drive) and run MicroPythonTester.exe.
rem
rem Requirements: JDK 21 or newer, with JAVA_HOME set or jpackage on the PATH.
rem ---------------------------------------------------------------------------
setlocal
cd /d "%~dp0.."

set "APP_NAME=MicroPythonTester"
set "APP_VERSION=0.1.0"
set "MAIN_JAR=micropython-tester-%APP_VERSION%.jar"
set "MAIN_CLASS=dev.mpytester.Launcher"

if defined JAVA_HOME (
    set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
) else (
    set "JPACKAGE=jpackage"
)

echo [1/2] Building and testing the project...
call mvnw.cmd -q clean package
if errorlevel 1 goto :failed

echo [2/2] Creating the portable application image...
if exist "dist\%APP_NAME%" rmdir /s /q "dist\%APP_NAME%"

rem target\dist holds the application jar plus every dependency (see pom.xml).
rem The listed modules are the parts of the JDK the application needs at run time.
"%JPACKAGE%" ^
    --type app-image ^
    --name "%APP_NAME%" ^
    --app-version "%APP_VERSION%" ^
    --input "target\dist" ^
    --main-jar "%MAIN_JAR%" ^
    --main-class "%MAIN_CLASS%" ^
    --add-modules java.base,java.desktop,java.logging,java.naming,java.net.http,java.xml,jdk.crypto.ec,jdk.unsupported ^
    --dest "dist"
if errorlevel 1 goto :failed

echo.
echo Done: dist\%APP_NAME%\%APP_NAME%.exe
endlocal
exit /b 0

:failed
echo.
echo Packaging failed.
endlocal
exit /b 1
