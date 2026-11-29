@echo off
chcp 65001 >nul
setlocal
title CoreERP - Servidor
cd /d "%~dp0servidor"

where java >nul 2>nul
if errorlevel 1 (
    echo O Java nao foi encontrado neste computador.
    echo Instale o Java 25 ^(JDK ou JRE^) e abra este arquivo de novo.
    pause
    exit /b 1
)

echo CoreERP - Servidor
echo.
echo O banco padrao e jdbc:postgresql://localhost:5432/sabor_magia, usuario erpcore_user.
echo Para trocar, defina COREERP_BANCO_URL e COREERP_BANCO_USUARIO antes de abrir.
echo.
if not defined COREERP_BANCO_SENHA (
    set /p "COREERP_BANCO_SENHA=Senha do banco (Enter = usar o arquivo de senhas do PostgreSQL): "
)
echo.

java %COREERP_OPCOES% -jar coreerp-servidor.jar
echo.
echo O servidor foi encerrado.
echo Se apareceu UnsupportedClassVersionError, o Java deste computador e antigo: instale o Java 25.
pause
