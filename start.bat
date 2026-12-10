@echo off
setlocal
cd /d "%~dp0"

set "JAVA_EXE=java"
if exist "C:\Program Files\Java\jdk-25.0.2\bin\java.exe" (
    set "JAVA_EXE=C:\Program Files\Java\jdk-25.0.2\bin\java.exe"
)

set "JAR_FILE=%~dp0backend\target\student-management-backend-1.0.0.jar"
if not exist "%JAR_FILE%" (
    echo Spring Boot JAR not found at "%JAR_FILE%".
    echo Building backend JAR...
    pushd "%~dp0backend"
    call "C:\Program Files\JetBrains\IntelliJ IDEA 2025.3.1.1\plugins\maven\lib\maven3\bin\mvn.cmd" -o package -DskipTests
    popd
)

set "PYTHON_EXE=%~dp0venv\Scripts\python.exe"
if not exist "%PYTHON_EXE%" (
    set "PYTHON_EXE=python"
)

echo Starting Student Management System (Spring Boot + Blue/White SPA)...
echo Backend:  http://127.0.0.1:8000
echo Frontend: http://127.0.0.1:3000

start "SMS Spring Boot Backend" cmd /k "cd /d "%~dp0backend" && set MEDIA_DIR=%~dp0media && "%JAVA_EXE%" -jar "%JAR_FILE%""
start "SMS Frontend" cmd /k "cd /d "%~dp0" && "%PYTHON_EXE%" -m http.server 3000 --bind 127.0.0.1 --directory frontend"

timeout /t 3 /nobreak >nul
start "" "http://127.0.0.1:3000"
