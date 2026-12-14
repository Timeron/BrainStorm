@echo off
rem BrainStorm release: bumps the version, builds BrainStorm.exe (no installer) and zips it into
rem C:\__Programowanie\__Projekty\__Releases\BrainStorm-<version>.zip
rem Extra arguments are passed on, e.g.:  deploy.bat --minor
python "%~dp0deploy.py" %*
if errorlevel 1 (
    echo.
    echo Deploy FAILED.
    if "%~1"=="" pause
    exit /b 1
)
if "%~1"=="" pause
