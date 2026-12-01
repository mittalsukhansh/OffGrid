@echo off
rem Compiles the simulator together with the app classes it reuses. Needs only a JDK.
setlocal
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out\classes
mkdir out\test-classes
set UI=
if exist src\sim\ui\*.java set UI=src\sim\ui\*.java
javac -encoding UTF-8 -cp lib\json-20250517.jar -sourcepath ..\app\src\main\java -d out\classes stubs\androidx\annotation\*.java src\sim\*.java %UI%
if errorlevel 1 (
  echo Build failed.
  exit /b 1
)
javac -encoding UTF-8 -cp "out\classes;lib\json-20250517.jar;lib\junit-4.13.2.jar" -d out\test-classes test\sim\*.java
if errorlevel 1 (
  echo Test build failed.
  exit /b 1
)
echo Build finished.
