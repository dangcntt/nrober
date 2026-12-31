@ECHO OFF
cd /d "%~dp0"
echo Server se tu khoi dong lai sau 15 giay nua...
timeout /t 15 /nobreak >nul
call run.bat
