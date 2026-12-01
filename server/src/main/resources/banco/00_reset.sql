-- Apaga todas as tabelas (usar só no banco local)

BEGIN;

DROP TABLE IF EXISTS
    movimentacao_estoque,
    log_auditoria,
    entrega,
    pagamento,
    producao_pedido,
    personalizacao_item,
    adicional,
    receita,
    item_pedido,
    despesa,
    pedido,
    telefone_fornecedor,
    telefone_funcionario,
    funcionario,
    telefone_cliente,
    endereco,
    fornecedor,
    insumo,
    produto,
    cliente,
    setor,
    cargo
CASCADE;

COMMIT;
