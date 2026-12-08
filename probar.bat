@echo off
setlocal
call "%~dp0construir.bat" --test
exit /b %errorlevel%
