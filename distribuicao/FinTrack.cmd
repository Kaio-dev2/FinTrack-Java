@echo off
setlocal
title FinTrack - Financas pessoais
set "APP=%~dp0"
if not exist "%APP%runtime\bin\java.exe" goto missing
if not exist "%APP%FinTrack.jar" goto missing
if not exist "%LOCALAPPDATA%\FinTrack" mkdir "%LOCALAPPDATA%\FinTrack"
cd /d "%LOCALAPPDATA%\FinTrack" || goto fail
echo Iniciando o FinTrack. Mantenha esta janela aberta durante o uso.
echo Se o navegador nao abrir, acesse http://127.0.0.1:8095/entrar
set "MODE=--browser"
if /i "%~1"=="desktop" set "MODE=--desktop"
"%APP%runtime\bin\java.exe" -Dfile.encoding=UTF-8 -jar "%APP%FinTrack.jar" %MODE%
if errorlevel 1 goto fail
exit /b 0
:missing
echo Extraia todo o ZIP antes de iniciar o FinTrack.
pause
exit /b 1
:fail
echo Nao foi possivel iniciar. Confira se o FinTrack ja esta aberto.
pause
exit /b 1
