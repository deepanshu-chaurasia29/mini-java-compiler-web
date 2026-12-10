@echo off
setlocal
cd /d "%~dp0"

echo Checking Node.js and npm...
where node >nul 2>nul
if errorlevel 1 (
  echo ERROR: Node.js was not found. Install Node.js 20+ and add it to PATH.
  pause
  exit /b 1
)
where npm >nul 2>nul
if errorlevel 1 (
  echo ERROR: npm was not found. Reinstall Node.js with npm.
  pause
  exit /b 1
)

if not exist "node_modules" (
  echo Installing frontend dependencies for the first run...
  call npm install
  if errorlevel 1 (
    echo Dependency installation failed. Check your internet connection and npm output.
    pause
    exit /b 1
  )
)

echo Starting MiniJava frontend at http://localhost:5173 ...
call npm run dev
if errorlevel 1 (
  echo Frontend failed to start. Read the npm error above.
  pause
  exit /b 1
)
endlocal
