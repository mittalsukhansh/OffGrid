@echo off
rem Opens the visual demo. Builds first if needed.
setlocal
cd /d "%~dp0"
if not exist out\classes\sim\ui\SimulatorApp.class call .\build.cmd
if errorlevel 1 (
  pause
  exit /b 1
)
java -cp "out\classes;lib\json-20250517.jar" sim.ui.SimulatorApp
if errorlevel 1 pause
