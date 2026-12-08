@echo off
setlocal
cd /d "%~dp0"
set "BL_JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "BL_JAVA=%JAVA_HOME%\bin\java.exe"
"%BL_JAVA%" tools\ConstruirProyecto.java %*
exit /b %errorlevel%
