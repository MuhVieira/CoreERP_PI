#!/usr/bin/env bash
cd "$(dirname "$0")/servidor" || exit 1

if ! command -v java >/dev/null 2>&1; then
    echo "O Java não foi encontrado neste computador. Instale o Java 25 e rode de novo."
    exit 1
fi

echo "CoreERP - Servidor"
echo
echo "O banco padrão é jdbc:postgresql://localhost:5432/sabor_magia, usuário erpcore_user."
echo "Para trocar, defina COREERP_BANCO_URL e COREERP_BANCO_USUARIO antes de rodar."
echo
if [ -z "${COREERP_BANCO_SENHA:-}" ]; then
    read -r -s -p "Senha do banco (Enter = usar o arquivo de senhas do PostgreSQL): " senha
    echo
    if [ -n "$senha" ]; then
        export COREERP_BANCO_SENHA="$senha"
    fi
fi
echo

# shellcheck disable=SC2086
java ${COREERP_OPCOES:-} -jar coreerp-servidor.jar
