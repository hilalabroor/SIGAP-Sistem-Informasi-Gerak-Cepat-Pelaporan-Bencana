@echo off
cd /d "%~dp0"
if not exist bin\client\BencanaGUI.class call Compile.bat
java -cp bin client.BencanaGUI
pause
