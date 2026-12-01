@echo off
rem Builds and runs the simulator's own tests.
setlocal
cd /d "%~dp0"
call .\build.cmd
if errorlevel 1 exit /b 1
java -cp "out\classes;out\test-classes;lib\json-20250517.jar;lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar" org.junit.runner.JUnitCore sim.SimulatorTest
