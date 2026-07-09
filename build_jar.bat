@echo off
title NRO 237 Jar Builder
cls
echo ======================================================================
echo                         NRO 237 Jar Builder
echo ======================================================================
echo.

echo 1. Cleaning old build files...
if exist out rmdir /s /q out
mkdir out\production\Mod-NRO237-Java
mkdir out\artifacts\237

echo 2. Finding Java source files...
dir /s /b src\*.java > sources.txt

echo 3. Compiling Java source files...
javac -source 1.8 -target 1.8 -encoding UTF-8 -cp "lib/cldcapi10-2.0.4.jar;lib/midp_2.1.jar;AngelChipEmulator.jar" -d out/production/Mod-NRO237-Java @sources.txt
if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Compilation failed!
    if exist sources.txt del sources.txt
    pause
    exit /b %errorlevel%
)
if exist sources.txt del sources.txt

echo 4. Copying resources...
xcopy /e /y /q data out\production\Mod-NRO237-Java\ >nul

echo 5. Locating jar tool...
where jar >nul 2>&1
if %errorlevel% equ 0 (
    set JAR_CMD=jar
) else (
    for /d %%d in ("C:\Program Files\Java\jdk*") do (
        if exist "%%d\bin\jar.exe" (
            set JAR_CMD="%%d\bin\jar.exe"
        )
    )
)
if not defined JAR_CMD (
    echo [ERROR] jar command not found in PATH or standard JDK paths!
    pause
    exit /b 1
)

echo 6. Packaging JAR...
%JAR_CMD% cfm out\artifacts\237\237.jar data\META-INF\MANIFEST.MF -C out\production\Mod-NRO237-Java .
if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Packaging failed!
    pause
    exit /b %errorlevel%
)

echo.
echo ======================================================================
echo [SUCCESS] Jar built successfully at:
echo out\artifacts\237\237.jar
echo ======================================================================
echo.
pause
