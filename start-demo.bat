@echo off
chcp 65001 >nul
setlocal

set "ROOT=%~dp0"
set "BACKEND=%ROOT%backend"

echo ==========================================
echo   GameLog Sentinel - Local Demo Launcher
echo ==========================================
echo.

if not defined JAVA_HOME (
    if exist "C:\Users\13064\.jdks\corretto-17.0.21\bin\java.exe" (
        set "JAVA_HOME=C:\Users\13064\.jdks\corretto-17.0.21"
    )
)

if not defined JAVA_HOME (
    echo [ERROR] JDK 17 not found.
    echo Please install JDK 17 or set JAVA_HOME.
    pause
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo [OK] JAVA_HOME=%JAVA_HOME%

netstat -ano | findstr ":8080 " | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [INFO] Backend is already running on port 8080.
    start "" "http://localhost:8080/api/"
    goto END
)

echo [START] GameLog Sentinel on http://localhost:8080/api/
echo Keep this window open during the demo.
echo.
start "" /min powershell -NoProfile -WindowStyle Hidden -Command "Start-Sleep -Seconds 18; Start-Process 'http://localhost:8080/api/'"
cd /d "%BACKEND%"
call mvnw.cmd spring-boot:run

:END
echo.
echo Demo accounts:
echo   admin   / admin123
echo   analyst / analyst123
echo   viewer  / viewer123
echo.
ping -n 9 127.0.0.1 >nul
endlocal
