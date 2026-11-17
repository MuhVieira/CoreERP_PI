-- ERPCore - consultas SQL (rodar depois do 03_dados.sql)
-- Totais e subtotais são calculados aqui, não ficam guardados nas tabelas

-- 1) Valor total de cada pedido (JOIN + GROUP BY + ORDER BY)
SELECT p.id_pedido,
       c.nome            AS cliente,
       p.status,
       SUM(ip.quantidade * ip.preco_venda) AS valor_itens
FROM pedido p
JOIN cliente c      ON c.id_cliente = p.id_cliente
JOIN item_pedido ip ON ip.id_pedido = p.id_pedido
GROUP BY p.id_pedido, c.nome, p.status
ORDER BY valor_itens DESC;

-- 2) Insumos com estoque abaixo do mínimo (WHERE + ORDER BY)
SELECT nome,
       unidade_medida,
       quantidade_estoque,
       estoque_minimo,
       estoque_minimo - quantidade_estoque AS falta
FROM insumo
WHERE quantidade_estoque < estoque_minimo
ORDER BY falta DESC;

-- 3) Clientes com mais de um pedido e quanto compraram (GROUP BY + HAVING)
SELECT c.nome,
       COUNT(DISTINCT p.id_pedido)         AS qtd_pedidos,
       SUM(ip.quantidade * ip.preco_venda) AS total_comprado
FROM cliente c
JOIN pedido p       ON p.id_cliente = c.id_cliente
JOIN item_pedido ip ON ip.id_pedido = p.id_pedido
WHERE p.status <> 'CANCELADO'
GROUP BY c.nome
HAVING COUNT(DISTINCT p.id_pedido) > 1
ORDER BY total_comprado DESC;

-- 4) Custo dos insumos de cada produto e margem sobre o preço (JOIN + soma)
SELECT pr.nome AS produto,
       pr.preco_unitario,
       ROUND(SUM(r.quantidade_utilizada * i.custo_unitario), 2) AS custo_insumos,
       ROUND(pr.preco_unitario
             - SUM(r.quantidade_utilizada * i.custo_unitario), 2) AS margem
FROM produto pr
JOIN receita r ON r.id_produto = pr.id_produto
JOIN insumo i  ON i.id_insumo  = r.id_insumo
GROUP BY pr.id_produto, pr.nome, pr.preco_unitario
ORDER BY margem DESC;

-- 5) Pedidos que já receberam pagamento, mas ainda não foram quitados (subconsulta)
SELECT p.id_pedido,
       p.status,
       (SELECT SUM(ip.quantidade * ip.preco_venda)
          FROM item_pedido ip WHERE ip.id_pedido = p.id_pedido)
         + COALESCE((SELECT e.taxa_cobrada_cliente
                       FROM entrega e WHERE e.id_pedido = p.id_pedido), 0)
         AS valor_a_receber,
       (SELECT SUM(pg.valor_pago)
          FROM pagamento pg WHERE pg.id_pedido = p.id_pedido) AS valor_pago
FROM pedido p
WHERE p.status <> 'CANCELADO'
  AND (SELECT SUM(pg.valor_pago)
         FROM pagamento pg WHERE pg.id_pedido = p.id_pedido)
      < (SELECT SUM(ip.quantidade * ip.preco_venda)
           FROM item_pedido ip WHERE ip.id_pedido = p.id_pedido)
        + COALESCE((SELECT e.taxa_cobrada_cliente
                      FROM entrega e WHERE e.id_pedido = p.id_pedido), 0)
ORDER BY p.id_pedido;

-- 6) Total comprado de cada fornecedor (JOIN + GROUP BY)
SELECT f.nome AS fornecedor,
       COUNT(*) AS compras,
       ROUND(SUM(m.quantidade * m.custo_unitario), 2) AS total_gasto
FROM movimentacao_estoque m
JOIN fornecedor f ON f.id_fornecedor = m.id_fornecedor
WHERE m.tipo = 'ENTRADA_COMPRA'
GROUP BY f.nome
ORDER BY total_gasto DESC;

-- 7) Receita líquida por forma de pagamento (GROUP BY)
SELECT forma_pagamento,
       COUNT(*)           AS pagamentos,
       SUM(valor_pago)    AS valor_bruto,
       SUM(taxa_aplicada) AS taxas,
       SUM(valor_liquido) AS valor_liquido
FROM pagamento
GROUP BY forma_pagamento
ORDER BY valor_liquido DESC;

-- 8) Perdas de estoque com o valor perdido (JOIN + WHERE)
SELECT i.nome AS insumo,
       m.tipo,
       m.quantidade,
       ROUND(m.quantidade * i.custo_unitario, 2) AS valor_perdido,
       m.motivo,
       m.data_hora
FROM movimentacao_estoque m
JOIN insumo i ON i.id_insumo = m.id_insumo
WHERE m.tipo = 'PERDA'
ORDER BY valor_perdido DESC;

-- 9) Despesas por setor, só as pagas (JOIN + GROUP BY + HAVING)
SELECT s.nome_setor,
       COUNT(*)              AS qtd,
       SUM(d.valor_despesa)  AS total_pago
FROM despesa d
JOIN setor s ON s.id_setor = d.id_setor
WHERE d.status_despesa = 'PAGA'
GROUP BY s.nome_setor
HAVING SUM(d.valor_despesa) > 100
ORDER BY total_pago DESC;

-- 10) Quem trabalhou em cada pedido em produção (JOIN em tabela N:N)
SELECT pp.id_pedido,
       f.nome  AS funcionario,
       pp.funcao,
       pp.data_hora
FROM producao_pedido pp
JOIN funcionario f ON f.id_funcionario = pp.id_funcionario
JOIN pedido p      ON p.id_pedido = pp.id_pedido
WHERE p.status = 'EM_PRODUCAO'
ORDER BY pp.id_pedido, f.nome;
