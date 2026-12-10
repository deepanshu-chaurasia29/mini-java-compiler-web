@echo off
setlocal
cd /d "%~dp0"

echo Checking Java and Maven...
where java >nul 2>nul
if errorlevel 1 (
  echo ERROR: Java was not found. Install JDK 21 and configure JAVA_HOME/PATH.
  pause
  exit /b 1
)
where mvn >nul 2>nul
if errorlevel 1 (
  echo ERROR: Maven was not found. Install Apache Maven 3.9+ and add it to PATH.
  pause
  exit /b 1
)

if not defined PORT set "PORT=8081"
echo Starting MiniJava backend at http://localhost:%PORT% ...
call mvn spring-boot:run
if errorlevel 1 (
  echo Backend failed to start. Read the Maven error above.
  pause
  exit /b 1
)
endlocal
