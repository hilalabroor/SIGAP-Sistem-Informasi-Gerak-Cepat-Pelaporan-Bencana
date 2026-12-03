@echo off
chcp 65001 >nul
if not exist bin mkdir bin
javac -encoding UTF-8 -d bin server\*.java client\*.java model\*.java manager\*.java
if errorlevel 1 (
  echo.
  echo KOMPILASI GAGAL. Periksa pesan error di atas.
) else (
  echo.
  echo KOMPILASI BERHASIL.
)
pause
