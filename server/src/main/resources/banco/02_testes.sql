-- Testes das regras do banco (rodar depois do 01_schema.sql, com ou sem os dados do 03_dados.sql)
-- Tudo termina em ROLLBACK, então nada fica gravado

BEGIN;

-- Dados de apoio
INSERT INTO setor (nome_setor) VALUES ('Produção teste');
INSERT INTO cargo (nome_cargo, salario_base) VALUES ('Confeiteiro teste', 2000);
INSERT INTO funcionario (id_setor, id_cargo, nome, cpf, email,
                         data_nascimento, data_admissao,
                         login, senha_hash, papel_acesso)
VALUES ((SELECT id_setor FROM setor WHERE nome_setor = 'Produção teste'),
        (SELECT id_cargo FROM cargo WHERE nome_cargo = 'Confeiteiro teste'),
        'Func Teste', '12345678901', 'func@teste.com',
        '2000-01-01', '2024-01-01', 'func.teste', 'hash', 'OPERACIONAL');
INSERT INTO cliente (nome, cpf_cnpj) VALUES ('Cliente Teste', '12345678901');
INSERT INTO pedido (id_cliente, tipo_pedido, forma_entrega)
VALUES ((SELECT id_cliente FROM cliente WHERE nome = 'Cliente Teste'),
        'TESTE', 'TESTE');
INSERT INTO insumo (nome, unidade_medida, custo_unitario)
VALUES ('Farinha teste', 'g', 0.0045);
INSERT INTO fornecedor (nome, cpf_cnpj)
VALUES ('Fornecedor Teste', '12345678000199');

-- TESTE 1: entrada de compra SEM fornecedor deve ser recusada
DO $$
BEGIN
  BEGIN
    INSERT INTO movimentacao_estoque (id_insumo, tipo, quantidade)
    VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'),
            'ENTRADA_COMPRA', 5);
    RAISE EXCEPTION 'TESTE 1 FALHOU: aceitou entrada sem fornecedor';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 1 OK: entrada sem fornecedor recusada';
  END;
END $$;

-- TESTE 2: quantidade zero deve ser recusada
DO $$
BEGIN
  BEGIN
    INSERT INTO movimentacao_estoque (id_insumo, tipo, quantidade)
    VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'),
            'PERDA', 0);
    RAISE EXCEPTION 'TESTE 2 FALHOU: aceitou quantidade zero';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 2 OK: quantidade zero recusada';
  END;
END $$;

-- TESTE 3: tipo de movimentação inválido deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO movimentacao_estoque (id_insumo, tipo, quantidade)
    VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'),
            'ROUBO', 1);
    RAISE EXCEPTION 'TESTE 3 FALHOU: aceitou tipo inválido';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 3 OK: tipo inválido recusado';
  END;
END $$;

-- TESTE 4: entrada de compra COM fornecedor deve ser aceita
DO $$
BEGIN
  INSERT INTO movimentacao_estoque
      (id_insumo, id_fornecedor, tipo, quantidade, custo_unitario)
  VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'),
          (SELECT id_fornecedor FROM fornecedor
            WHERE nome = 'Fornecedor Teste'),
          'ENTRADA_COMPRA', 5000, 0.0045);
  RAISE NOTICE 'TESTE 4 OK: entrada com fornecedor aceita';
END $$;

-- TESTE 5: estoque negativo deve ser aceito (RN10)
DO $$
BEGIN
  UPDATE insumo SET quantidade_estoque = -3
   WHERE nome = 'Farinha teste';
  RAISE NOTICE 'TESTE 5 OK: estoque negativo aceito';
END $$;

-- TESTE 6: CNPJ de fornecedor inválido deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO fornecedor (nome, cpf_cnpj) VALUES ('Ruim', '123');
    RAISE EXCEPTION 'TESTE 6 FALHOU: aceitou CNPJ inválido';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 6 OK: CNPJ inválido recusado';
  END;
END $$;

-- TESTE 7: fornecedor repetido deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO fornecedor (nome, cpf_cnpj)
    VALUES ('Repetido', '12345678000199');
    RAISE EXCEPTION 'TESTE 7 FALHOU: aceitou fornecedor repetido';
  EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'TESTE 7 OK: fornecedor repetido recusado';
  END;
END $$;

-- TESTE 8: duas entregas para o mesmo pedido devem ser recusadas
DO $$
BEGIN
  INSERT INTO entrega (id_pedido, entregador)
  VALUES ((SELECT id_pedido FROM pedido WHERE tipo_pedido = 'TESTE' AND forma_entrega = 'TESTE' ORDER BY id_pedido LIMIT 1), 'Entregador 1');
  BEGIN
    INSERT INTO entrega (id_pedido, entregador)
    VALUES ((SELECT id_pedido FROM pedido WHERE tipo_pedido = 'TESTE' AND forma_entrega = 'TESTE' ORDER BY id_pedido LIMIT 1), 'Entregador 2');
    RAISE EXCEPTION 'TESTE 8 FALHOU: aceitou 2 entregas no pedido';
  EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'TESTE 8 OK: segunda entrega recusada';
  END;
END $$;

-- TESTE 9: login repetido de funcionário deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO funcionario (id_setor, id_cargo, nome, cpf, email,
                             data_nascimento, data_admissao,
                             login, senha_hash, papel_acesso)
    VALUES ((SELECT min(id_setor) FROM setor),
            (SELECT min(id_cargo) FROM cargo),
            'Outro', '10987654321', 'outro@teste.com',
            '2000-01-01', '2024-01-01', 'func.teste', 'hash', 'ADMIN');
    RAISE EXCEPTION 'TESTE 9 FALHOU: aceitou login repetido';
  EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'TESTE 9 OK: login repetido recusado';
  END;
END $$;

-- TESTE 10: pagamento de pedido que não existe deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO pagamento (id_pedido, valor_pago, forma_pagamento,
                           valor_liquido, tipo_pagamento)
    VALUES (999999, 10, 'PIX', 10, 'TOTAL');
    RAISE EXCEPTION 'TESTE 10 FALHOU: aceitou pagamento sem pedido';
  EXCEPTION WHEN foreign_key_violation THEN
    RAISE NOTICE 'TESTE 10 OK: pagamento sem pedido recusado';
  END;
END $$;

-- TESTE 11: telefone de fornecedor inválido deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO telefone_fornecedor (id_fornecedor, telefone)
    VALUES ((SELECT id_fornecedor FROM fornecedor
              WHERE nome = 'Fornecedor Teste'), '123');
    RAISE EXCEPTION 'TESTE 11 FALHOU: aceitou telefone inválido';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 11 OK: telefone inválido recusado';
  END;
END $$;

-- TESTE 12: status antigo (ABERTO) deve ser recusado
DO $$
BEGIN
  BEGIN
    UPDATE pedido SET status = 'ABERTO' WHERE tipo_pedido = 'TESTE';
    RAISE EXCEPTION 'TESTE 12 FALHOU: aceitou status ABERTO';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 12 OK: status inválido recusado';
  END;
END $$;

-- TESTE 13: os 6 status do sistema devem ser aceitos
DO $$
DECLARE
  s TEXT;
BEGIN
  FOREACH s IN ARRAY ARRAY['AGUARDANDO_PAGAMENTO', 'EM_PRODUCAO', 'PRONTO',
                           'EM_ROTA', 'CONCLUIDO', 'CANCELADO'] LOOP
    UPDATE pedido SET status = s WHERE tipo_pedido = 'TESTE';
  END LOOP;
  RAISE NOTICE 'TESTE 13 OK: os 6 status foram aceitos';
END $$;

-- TESTE 14: pedido novo nasce AGUARDANDO_PAGAMENTO e com data/hora
DO $$
DECLARE
  r pedido%ROWTYPE;
BEGIN
  INSERT INTO pedido (id_cliente, tipo_pedido, forma_entrega)
  VALUES ((SELECT min(id_cliente) FROM cliente), 'TESTE', 'TESTE')
  RETURNING * INTO r;
  IF r.status <> 'AGUARDANDO_PAGAMENTO' OR r.data_hora_pedido IS NULL THEN
    RAISE EXCEPTION 'TESTE 14 FALHOU: padrões do pedido errados';
  END IF;
  RAISE NOTICE 'TESTE 14 OK: padrões do pedido corretos';
END $$;

-- TESTE 15: adicional com preço negativo deve ser recusado
DO $$
BEGIN
  BEGIN
    INSERT INTO adicional (id_insumo, quantidade, preco)
    VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'), 50, -1);
    RAISE EXCEPTION 'TESTE 15 FALHOU: aceitou adicional com preço negativo';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 15 OK: adicional com preço negativo recusado';
  END;
END $$;

-- TESTE 16: o mesmo insumo duas vezes no cardápio de adicionais deve ser recusado
DO $$
BEGIN
  INSERT INTO adicional (id_insumo, quantidade, preco)
  VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'), 50, 2);
  BEGIN
    INSERT INTO adicional (id_insumo, quantidade, preco)
    VALUES ((SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'), 80, 3);
    RAISE EXCEPTION 'TESTE 16 FALHOU: aceitou o mesmo insumo duas vezes no cardápio';
  EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'TESTE 16 OK: insumo repetido no cardápio recusado';
  END;
END $$;

-- TESTE 17: tirar um ingrediente com preço deve ser recusado (RN07)
DO $$
BEGIN
  INSERT INTO produto (nome, preco_unitario) VALUES ('Produto teste', 10);
  INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco_venda)
  VALUES ((SELECT max(id_pedido) FROM pedido WHERE tipo_pedido = 'TESTE'),
          (SELECT id_produto FROM produto WHERE nome = 'Produto teste'), 1, 10);
  BEGIN
    INSERT INTO personalizacao_item (id_pedido, id_produto, id_insumo, tipo, quantidade, preco_adicional)
    VALUES ((SELECT max(id_pedido) FROM pedido WHERE tipo_pedido = 'TESTE'),
            (SELECT id_produto FROM produto WHERE nome = 'Produto teste'),
            (SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'), 'REMOVER', 50, 2);
    RAISE EXCEPTION 'TESTE 17 FALHOU: aceitou remoção com preço';
  EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'TESTE 17 OK: remoção com preço recusada';
  END;
END $$;

-- TESTE 18: personalização apaga junto com o item do pedido
DO $$
DECLARE
  restantes INTEGER;
BEGIN
  INSERT INTO personalizacao_item (id_pedido, id_produto, id_insumo, tipo, quantidade, preco_adicional)
  VALUES ((SELECT max(id_pedido) FROM pedido WHERE tipo_pedido = 'TESTE'),
          (SELECT id_produto FROM produto WHERE nome = 'Produto teste'),
          (SELECT id_insumo FROM insumo WHERE nome = 'Farinha teste'), 'ADICIONAR', 50, 2);
  DELETE FROM item_pedido
  WHERE id_pedido = (SELECT max(id_pedido) FROM pedido WHERE tipo_pedido = 'TESTE')
    AND id_produto = (SELECT id_produto FROM produto WHERE nome = 'Produto teste');
  SELECT count(*) INTO restantes FROM personalizacao_item
  WHERE id_produto = (SELECT id_produto FROM produto WHERE nome = 'Produto teste');
  IF restantes <> 0 THEN
    RAISE EXCEPTION 'TESTE 18 FALHOU: a personalização ficou sem o item';
  END IF;
  RAISE NOTICE 'TESTE 18 OK: personalização apagada com o item';
END $$;

ROLLBACK;
