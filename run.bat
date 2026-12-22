@ECHO OFF
chcp 65001 >nul
java -server -Dfile.encoding=UTF-8 -jar dist/vutrunrobear.jar
PAUSE
