@echo off
title NRO 237 Java Mod Debug Launcher
cls

echo ======================================================================
echo             NRO 237 Java Mod Debug Launcher (MicroEmulator)
echo ======================================================================
echo.
echo Select debug target:
echo [1] Debug compiled class files (Fastest, no need to rebuild JAR)
echo [2] Debug packaged JAR (out/artifacts/237/237.jar)
echo.

set /p choice="Enter your choice (1 or 2): "

if "%choice%"=="1" goto classdebug
if "%choice%"=="2" goto jardebug
goto error

:classdebug
echo.
echo Launching emulator using compiled class files...
echo Debugger listening on port 5005 (suspend=y). Connect your IDE now.
echo.
java -agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 -cp "AngelChipEmulator.jar;out/production/Mod-NRO237-Java;data" org.microemu.app.Main main.GameMidlet
goto end

:jardebug
echo.
echo Launching emulator using packaged JAR...
echo Debugger listening on port 5005 (suspend=y). Connect your IDE now.
echo.
java -agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 -jar AngelChipEmulator.jar out/artifacts/237/237.jar
goto end

:error
echo Invalid selection. Exiting.
pause
exit

:end
echo.
echo Execution finished.
pause
