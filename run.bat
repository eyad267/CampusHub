@echo off
setlocal enabledelayedexpansion
title CampusHub Backend
REM Make sure Windows PowerShell is reachable (the Maven wrapper needs it)
set "PATH=%PATH%;%SystemRoot%\System32\WindowsPowerShell\v1.0"
cd /d "%~dp0backend"
if errorlevel 1 (
  echo Folder backend not found next to this file.
  pause
  exit /b 1
)

if exist "mvnw.cmd" (
  echo Starting CampusHub with the Maven wrapper...
  echo Open http://localhost:8080 in your browser.
  call mvnw.cmd spring-boot:run
  goto done
)

where mvn >nul 2>nul
if %errorlevel%==0 (
  echo Starting CampusHub with Maven...
  echo Open http://localhost:8080 in your browser.
  call mvn spring-boot:run
  goto done
)

echo Could not find mvnw.cmd or mvn. Make sure Java 21 is installed and check backend\.mvn.
:done
pause
