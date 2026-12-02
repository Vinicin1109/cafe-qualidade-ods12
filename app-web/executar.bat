@echo off
REM ============================================================
REM  Compila e inicia a aplicacao Web (Windows)
REM  Requisitos: JDK 8+ instalado e o driver MySQL Connector/J
REM  (arquivo .jar) copiado para a pasta lib\
REM ============================================================
cd /d "%~dp0"
if not exist build mkdir build
javac -encoding UTF-8 -d build src\web\*.java
if errorlevel 1 (
  echo Erro ao compilar. Verifique se o JDK esta instalado.
  pause
  exit /b
)
java -cp "build;lib\*" web.Servidor config.properties
pause
