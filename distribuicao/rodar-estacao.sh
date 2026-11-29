#!/usr/bin/env bash
cd "$(dirname "$0")/estacao" || exit 1

if ! command -v java >/dev/null 2>&1; then
    echo "O Java não foi encontrado neste computador. Instale o Java 25 e rode de novo."
    exit 1
fi

servidor="${1:-}"
if [ -z "$servidor" ]; then
    echo "CoreERP - Estação"
    echo
    echo "O IP do servidor aparece no console do servidor, na linha \"IP:\"."
    read -r -p "IP do servidor (Enter = este computador): " servidor
fi
servidor="${servidor:-localhost}"

# shellcheck disable=SC2086
java -Dcoreerp.servidor="$servidor" ${COREERP_OPCOES:-} -jar coreerp-estacao.jar
