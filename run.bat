@ECHO OFF
chcp 65001 >nul
cd /d "%~dp0"
set "JVM_OPTS=-Xms2G -Xmx4G -XX:+UseG1GC -XX:MaxGCPauseMillis=25 -XX:+ParallelRefProcEnabled -XX:+UseStringDeduplication -XX:+ExplicitGCInvokesConcurrent -Dfile.encoding=UTF-8"
if exist "build\classes\server\ServerManager.class" (
    java %JVM_OPTS% -cp "build\classes;lib\*" server.ServerManager
) else (
    java %JVM_OPTS% -jar "dist\vutrunrobear.jar"
)
