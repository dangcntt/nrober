@ECHO OFF
chcp 65001 >nul
cd /d "%~dp0"
if exist "build\classes\server\ServerManager.class" (
    java -Xmx4G -Dfile.encoding=UTF-8 -cp "build\classes;lib\*" server.ServerManager
) else (
    java -Xmx4G -Dfile.encoding=UTF-8 -jar "dist\vutrunrobear.jar"
)
