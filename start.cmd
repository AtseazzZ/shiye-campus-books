@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java 17 or later is required. Check your PATH.
  pause
  exit /b 1
)
if not exist "shiye.jar" (
  echo Cannot find shiye.jar. Extract the entire ZIP or build the project first.
  pause
  exit /b 1
)
if not defined APP_PORT set "APP_PORT=8186"
echo Open http://127.0.0.1:%APP_PORT%/ after startup. Press Ctrl+C to stop.
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; if(-not $env:DB_PASSWORD){$secret=Read-Host 'MySQL password' -AsSecureString; $env:DB_PASSWORD=[Net.NetworkCredential]::new('', $secret).Password}; java -jar shiye.jar; exit $LASTEXITCODE"
if errorlevel 1 pause
