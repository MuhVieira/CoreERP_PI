@echo off
chcp 65001 >nul
setlocal
title CoreERP - Estacao
cd /d "%~dp0estacao"

where java >nul 2>nul
if errorlevel 1 (
    echo O Java nao foi encontrado neste computador.
    echo Instale o Java 25 ^(JDK ou JRE^) e abra este arquivo de novo.
    pause
    exit /b 1
)

set "SERVIDOR=%~1"
if "%SERVIDOR%"=="" (
    echo CoreERP - Estacao
    echo.
    echo O IP do servidor aparece no console do servidor, na linha "IP:".
    set /p "SERVIDOR=IP do servidor (Enter = este computador): "
)
if "%SERVIDOR%"=="" set "SERVIDOR=localhost"

java -Dcoreerp.servidor=%SERVIDOR% %COREERP_OPCOES% -jar coreerp-estacao.jar
if errorlevel 1 (
    echo.
    echo A estacao fechou com erro.
    echo Se apareceu UnsupportedClassVersionError, o Java deste computador e antigo: instale o Java 25.
    pause
)
