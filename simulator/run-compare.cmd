@echo off
rem Compares delivery methods. Writes results\delivery-methods.md.
setlocal
cd /d "%~dp0"
if not exist out\classes\sim\Compare.class call .\build.cmd
if errorlevel 1 exit /b 1
java -cp "out\classes;lib\json-20250517.jar" sim.Compare
