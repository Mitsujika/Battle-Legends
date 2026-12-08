@echo off
setlocal
cd /d "%~dp0"
set "BL_JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "BL_JAVA=%JAVA_HOME%\bin\java.exe"
if not exist "%~dp0ejecutable\BattleLegends.jar" (
    echo No se encuentra ejecutable\BattleLegends.jar.
    echo Descomprime la carpeta completa o ejecuta construir.bat para generarlo.
    pause
    exit /b 1
)
"%BL_JAVA%" -jar "%~dp0ejecutable\BattleLegends.jar" %*
if errorlevel 1 (
    echo.
    echo No se pudo iniciar Battle Legends. Comprueba que tienes Java 21 o superior.
    echo El mensaje anterior indica el motivo del error.
    pause
    exit /b 1
)
endlocal
