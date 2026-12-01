@echo off
rem Runs the app's own unit tests that need neither the Android SDK nor extra libraries.
rem 16 of the 20 test files qualify. IdentityBackupTest and PacketFuzzTest need Bouncy Castle;
rem NicknamePolicyTest and WifiDirectPermissionsTest need the Android SDK.
setlocal
cd /d "%~dp0"
set LIBS=lib\json-20250517.jar;lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar
set SRC=..\app\src\test\java
set P=com\example\offgrid
set R=com.example.offgrid
if exist out\app-tests rmdir /s /q out\app-tests
mkdir out\app-tests
javac -nowarn -encoding UTF-8 -cp "%LIBS%" -sourcepath "..\app\src\main\java;%SRC%" -d out\app-tests stubs\androidx\annotation\*.java ^
 %SRC%\%P%\DeliveryReceiptTest.java %SRC%\%P%\ExampleUnitTest.java %SRC%\%P%\FloodGuardTest.java ^
 %SRC%\%P%\PacketSecurityTest.java %SRC%\%P%\SequenceWindowTest.java ^
 %SRC%\%P%\mesh\protocol\InventoryExchangeTest.java ^
 %SRC%\%P%\mesh\relay\MeshSimulationTest.java %SRC%\%P%\mesh\relay\RelaySchedulerTest.java ^
 %SRC%\%P%\mesh\transport\CocAdvertisementTest.java %SRC%\%P%\mesh\transport\CombinedTransportTest.java ^
 %SRC%\%P%\mesh\transport\DirectGroupPolicyTest.java %SRC%\%P%\mesh\transport\DirectHelloTest.java ^
 %SRC%\%P%\mesh\transport\FrameCodecTest.java %SRC%\%P%\mesh\transport\LanFramesTest.java ^
 %SRC%\%P%\mesh\transport\LanSubnetTest.java %SRC%\%P%\mesh\transport\TransportMetricsTest.java
if errorlevel 1 (
  echo Build failed.
  exit /b 1
)
java -cp "out\app-tests;%LIBS%" org.junit.runner.JUnitCore ^
 %R%.DeliveryReceiptTest %R%.ExampleUnitTest %R%.FloodGuardTest %R%.PacketSecurityTest ^
 %R%.SequenceWindowTest %R%.mesh.protocol.InventoryExchangeTest ^
 %R%.mesh.relay.MeshSimulationTest %R%.mesh.relay.RelaySchedulerTest ^
 %R%.mesh.transport.CocAdvertisementTest %R%.mesh.transport.CombinedTransportTest ^
 %R%.mesh.transport.DirectGroupPolicyTest %R%.mesh.transport.DirectHelloTest ^
 %R%.mesh.transport.FrameCodecTest %R%.mesh.transport.LanFramesTest ^
 %R%.mesh.transport.LanSubnetTest %R%.mesh.transport.TransportMetricsTest
