@echo off
rem Runs the load test and writes results\. Add --quick for a shorter run up to 250 phones.
rem The full run goes up to 2000 phones and takes several minutes.
setlocal
cd /d "%~dp0"
if not exist out\classes\sim\LoadTest.class call .\build.cmd
if errorlevel 1 exit /b 1
java -cp "out\classes;lib\json-20250517.jar" sim.LoadTest %*
