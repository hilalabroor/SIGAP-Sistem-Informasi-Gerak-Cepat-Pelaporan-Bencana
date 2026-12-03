@echo off
cd /d "%~dp0"
if not exist bin\server\BencanaServer.class call Compile.bat
java -cp bin server.BencanaServer
pause
