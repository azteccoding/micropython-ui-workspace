@echo off
rem ---------------------------------------------------------------------------
rem Builds a Windows installer: dist\MicroPythonTester-<version>.exe
rem
rem The installer adds the application to the Start menu, creates a desktop
rem shortcut and registers an uninstaller. Like the portable build, it bundles
rem its own Java runtime.
rem
rem Requirements:
rem   - JDK 21 or newer, with JAVA_HOME set or jpackage on the PATH.
rem   - WiX Toolset on the PATH (jpackage uses it to build installers).
rem     JDK 21 to 23 need WiX 3.x; JDK 24 and newer also accept WiX 4 and 5.
rem     https://wixtoolset.org/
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

echo [2/2] Creating the installer...
if not exist "dist" mkdir "dist"

rem --win-per-user-install installs without administrator rights.
rem --win-upgrade-uuid lets a newer version replace an installed one; never change it.
"%JPACKAGE%" ^
    --type exe ^
    --name "%APP_NAME%" ^
    --app-version "%APP_VERSION%" ^
    --description "Flash and test MicroPython boards" ^
    --input "target\dist" ^
    --main-jar "%MAIN_JAR%" ^
    --main-class "%MAIN_CLASS%" ^
    --add-modules java.base,java.desktop,java.logging,java.naming,java.net.http,java.xml,jdk.crypto.ec,jdk.unsupported ^
    --win-per-user-install ^
    --win-menu ^
    --win-shortcut ^
    --win-dir-chooser ^
    --win-upgrade-uuid 6f0d3c1e-52a7-4b8e-9d7a-2b1c4e8f5a90 ^
    --dest "dist"
if errorlevel 1 goto :failed

echo.
echo Done: dist\%APP_NAME%-%APP_VERSION%.exe
endlocal
exit /b 0

:failed
echo.
echo Building the installer failed. Is WiX Toolset installed and on the PATH?
endlocal
exit /b 1
