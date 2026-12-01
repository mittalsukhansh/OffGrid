@echo off
rem Changes one limit at a time to see what causes lost messages. Writes results\whatif.md.
setlocal
cd /d "%~dp0"
if not exist out\classes\sim\WhatIf.class call .\build.cmd
if errorlevel 1 exit /b 1
java -cp "out\classes;lib\json-20250517.jar" sim.WhatIf
