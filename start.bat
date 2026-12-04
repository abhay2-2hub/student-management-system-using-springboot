@echo off
setlocal
cd /d "%~dp0"

set "PYTHON_EXE=%~dp0venv\Scripts\python.exe"
if not exist "%PYTHON_EXE%" (
    where python >nul 2>&1
    if errorlevel 1 (
        echo Python virtual environment not found at "%~dp0venv".
        pause
        exit /b 1
    )
    set "PYTHON_EXE=python"
)

echo Starting Student Management System...
echo Backend:  http://127.0.0.1:8000
echo Frontend: http://127.0.0.1:3000

start "SMS Backend" cmd /k "cd /d "%~dp0" && "%PYTHON_EXE%" manage.py runserver 127.0.0.1:8000"
start "SMS Frontend" cmd /k "cd /d "%~dp0" && "%PYTHON_EXE%" -m http.server 3000 --bind 127.0.0.1 --directory frontend"

timeout /t 2 /nobreak >nul
start "" "http://127.0.0.1:3000"
