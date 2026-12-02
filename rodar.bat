@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist out mkdir out
echo Compilando...
javac -encoding UTF-8 -d out src\studystack\*.java
if errorlevel 1 (
  echo.
  echo Erro de compilacao. Verifique se o JDK esta instalado ^(javac -version^).
  pause
  exit /b 1
)
echo Iniciando o servidor...
start "" http://localhost:8080
java -Dfile.encoding=UTF-8 -cp out studystack.Servidor
pause
