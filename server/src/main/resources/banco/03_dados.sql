-- ERPCore - dados de teste (Sabor e Magia)
-- Rodar depois do 01_schema.sql, com o banco vazio (00_reset.sql + 01_schema.sql)
-- Os ids seguem a ordem dos INSERTs (colunas IDENTITY começam em 1)

BEGIN;

-- Cargos
INSERT INTO cargo (nome_cargo, salario_base) VALUES
    ('Confeiteiro Chefe', 3800.00),
    ('Auxiliar de Confeitaria', 2200.00),
    ('Atendente', 1900.00),
    ('Entregador', 1800.00),
    ('Gerente Administrativo', 4500.00);

-- Setores
INSERT INTO setor (nome_setor) VALUES
    ('Produção'),
    ('Atendimento'),
    ('Entrega'),
    ('Administrativo'),
    ('Estoque');

-- Funcionários: as 3 pessoas da loja (escopo, seção 1.1 e RN01). José (produção e estoque) e
-- Leonor (atendimento, auxilia na produção) são Operacionais; Lucas acumula Administrativo e
-- Super Admin. As entregas são de motoboys terceiros, que não são funcionários.
-- senha_hash = SHA-256 de uma senha de teste não divulgada: no primeiro acesso, o Lucas define a
-- dele (README, "Primeiro acesso") e redefine a do José e a da Leonor pela tela.
INSERT INTO funcionario (id_setor, id_cargo, nome, cpf, email, data_nascimento, data_admissao, n_dependentes, login, senha_hash, papel_acesso) VALUES
    (1, 1, 'José', '12345678909', 'jose@saboremagia.com.br', '1988-03-14', '2021-02-01', 2, 'jose', '9c87ec40f39cb7db38fbf74f7e50be0ef053ffe39f1f635e3dc488fda5eec2aa', 'OPERACIONAL'),
    (2, 3, 'Leonor', '34567891228', 'leonor@saboremagia.com.br', '1999-11-05', '2024-01-08', 1, 'leonor', 'bb2f9006ada5fc349598f3b3da4f64efbd5ab0028f3ba3a25a874b3e85e5becb', 'OPERACIONAL'),
    (4, 5, 'Lucas', '56789123482', 'lucas@saboremagia.com.br', '1985-01-18', '2020-06-01', 2, 'lucas', 'c8bf88abfbe2b7c67c242031dd9a6ed4d65308d0ff3c5399d2f4c10a04dba8df', 'SUPER_ADMIN');

-- Telefones dos funcionários (o último é o fixo da loja)
INSERT INTO telefone_funcionario (id_funcionario, telefone) VALUES
    (1, '19981110001'),
    (2, '19981110003'),
    (3, '19981110005'),
    (3, '1938870001');

-- Clientes (o último é pessoa jurídica)
INSERT INTO cliente (nome, cpf_cnpj, data_nascimento) VALUES
    ('Ana Paula Ribeiro', '32165498791', '1990-04-12'),
    ('Carlos Eduardo Menezes', '45612378955', '1985-08-27'),
    ('Fernanda Lopes Barbosa', '78945612319', '1992-02-03'),
    ('Juliana Prado Siqueira', '14725836982', '1988-10-19'),
    ('Roberto Almeida Santos', '25836914737', '1979-06-30'),
    ('Mariana Duarte Campos', '36914725837', '1995-12-25'),
    ('Buffet Encanto Festas Ltda', '11222333000181', NULL);

-- Endereços
INSERT INTO endereco (id_cliente, cep, rua, numero, complemento, bairro, cidade, uf) VALUES
    (1, '13330010', 'Rua Pedro Gonçalves', '120', NULL, 'Centro', 'Indaiatuba', 'SP'),
    (1, '13334170', 'Av. Presidente Vargas', '850', 'Apto 42', 'Cidade Nova', 'Indaiatuba', 'SP'),
    (2, '13338100', 'Rua das Acácias', '45', NULL, 'Jardim Esplanada', 'Indaiatuba', 'SP'),
    (3, '13331330', 'Rua Bernardino de Campos', '310', 'Casa 2', 'Vila Vitória', 'Indaiatuba', 'SP'),
    (4, '13335220', 'Rua Ipê Amarelo', '77', NULL, 'Jardim Morada do Sol', 'Indaiatuba', 'SP'),
    (5, '13330400', 'Rua Quinze de Novembro', '598', NULL, 'Centro', 'Indaiatuba', 'SP'),
    (6, '13336050', 'Rua dos Jasmins', '233', 'Bloco B', 'Jardim Pau Preto', 'Indaiatuba', 'SP'),
    (7, '13334500', 'Av. Engenheiro Fábio Roberto Barnabé', '1500', 'Sala 3', 'Distrito Industrial', 'Indaiatuba', 'SP');

-- Telefones dos clientes
INSERT INTO telefone_cliente (id_cliente, telefone) VALUES
    (1, '19991234567'),
    (1, '1938751234'),
    (2, '19998765432'),
    (3, '19997412589'),
    (4, '19996325874'),
    (5, '19995147852'),
    (6, '19994785213'),
    (7, '1938859900'),
    (7, '19993001122');

-- Fornecedores
INSERT INTO fornecedor (nome, cpf_cnpj, email) VALUES
    ('Atacadão Doce Insumos Ltda', '44555666000181', 'vendas@atacadaodoce.com.br'),
    ('Laticínios Vale Verde Ltda', '55666777000181', 'pedidos@valeverde.com.br'),
    ('Granja Ovos do Sol', '66777888000181', 'contato@ovosdosol.com.br'),
    ('Casa do Chocolate Distribuidora', '77888999000181', 'comercial@casadochocolate.com.br'),
    ('Embalagens Pacote Certo Ltda', '88999000000198', 'atendimento@pacotecerto.com.br'),
    ('Frutas do Campo Hortifruti', '99000111000165', NULL);

-- Telefones dos fornecedores
INSERT INTO telefone_fornecedor (id_fornecedor, telefone) VALUES
    (1, '19991234001'),
    (2, '19991234002'),
    (3, '19991234003'),
    (4, '19991234004'),
    (5, '19991234005'),
    (6, '19991234006');

-- Insumos (quantidade_estoque = soma das movimentações abaixo)
INSERT INTO insumo (nome, unidade_medida, quantidade_estoque, estoque_minimo, custo_unitario, data_validade) VALUES
    ('Farinha de trigo', 'g', 14880, 5000, 0.0045, NULL),
    ('Açúcar refinado', 'g', 20740, 5000, 0.0038, NULL),
    ('Chocolate ao leite', 'g', 3200, 3000, 0.0420, '2027-03-15'),
    ('Chocolate meio amargo', 'g', 3350, 3000, 0.0480, '2027-02-10'),
    ('Ovos', 'un', 94, 30, 0.9000, '2026-12-05'),
    ('Manteiga', 'g', 5780, 2000, 0.0420, '2027-01-20'),
    ('Leite integral', 'ml', 14360, 5000, 0.0049, '2026-12-01'),
    ('Creme de leite', 'ml', 2300, 2000, 0.0140, '2026-12-20'),
    ('Leite condensado', 'g', 3605, 3000, 0.0160, '2027-05-30'),
    ('Fermento químico', 'g', 384, 300, 0.0200, '2027-04-01'),
    ('Morango', 'g', 2550, 1000, 0.0200, '2026-11-20'),
    ('Cacau em pó', 'g', 310, 500, 0.0380, '2027-06-30'),
    ('Caixa para bolo', 'un', 32, 20, 3.5000, NULL);

-- Produtos (feitos sob encomenda, sem estoque pronto)
INSERT INTO produto (nome, preco_unitario, quantidade, data_validade) VALUES
    ('Bolo de Chocolate 1kg', 89.90, 0, NULL),
    ('Brigadeiro Gourmet (cento)', 120.00, 0, NULL),
    ('Torta de Morango', 95.00, 0, NULL),
    ('Cupcake de Baunilha', 8.50, 0, NULL),
    ('Brownie', 9.00, 0, NULL),
    ('Pudim de Leite Condensado', 45.00, 0, NULL),
    ('Caixa de Trufas (12 un)', 54.00, 0, NULL);

-- Receitas (ficha técnica por unidade de produto)
INSERT INTO receita (id_produto, id_insumo, quantidade_utilizada) VALUES
    (1, 1, 300),
    (1, 2, 250),
    (1, 5, 4),
    (1, 3, 200),
    (1, 6, 150),
    (1, 7, 200),
    (1, 10, 15),
    (1, 13, 1),
    (2, 9, 800),
    (2, 12, 120),
    (2, 6, 50),
    (3, 1, 250),
    (3, 2, 150),
    (3, 6, 120),
    (3, 8, 400),
    (3, 11, 500),
    (3, 5, 2),
    (3, 13, 1),
    (4, 1, 40),
    (4, 2, 35),
    (4, 5, 1),
    (4, 6, 25),
    (4, 7, 30),
    (4, 10, 2),
    (5, 4, 40),
    (5, 6, 30),
    (5, 2, 40),
    (5, 5, 1),
    (5, 1, 20),
    (6, 9, 395),
    (6, 7, 500),
    (6, 5, 4),
    (6, 2, 100),
    (7, 4, 250),
    (7, 8, 100),
    (7, 12, 30),
    (7, 13, 1);

-- Cardápio de adicionais (porção na unidade do insumo e preço por unidade do produto)
INSERT INTO adicional (id_insumo, quantidade, preco) VALUES
    (11, 100, 6.00),
    (4, 80, 5.00),
    (9, 100, 4.00),
    (8, 100, 3.00);

-- Pedidos (todos os status)
INSERT INTO pedido (id_cliente, id_endereco, data_hora_pedido, data_hora_entrega, tipo_pedido, forma_entrega, descricao_pedido, status) VALUES
    (1, 1, '2026-10-20 10:15', '2026-10-22 15:00', 'ENCOMENDA', 'ENTREGA', 'Bolo de aniversário com a frase "Parabéns Ana"', 'CONCLUIDO'),
    (2, NULL, '2026-10-22 14:40', '2026-10-22 14:40', 'PRONTA_ENTREGA', 'RETIRADA', NULL, 'CONCLUIDO'),
    (3, 4, '2026-10-25 09:05', '2026-10-26 16:00', 'ENCOMENDA', 'ENTREGA', 'Cento de brigadeiro para festa infantil', 'CONCLUIDO'),
    (2, 3, '2026-10-28 13:25', '2026-10-30 10:00', 'ENCOMENDA', 'ENTREGA', 'Cancelado pelo cliente após a produção', 'CANCELADO'),
    (1, NULL, '2026-11-05 10:50', '2026-11-05 10:50', 'PRONTA_ENTREGA', 'RETIRADA', NULL, 'CONCLUIDO'),
    (4, 5, '2026-11-09 16:20', '2026-11-11 18:00', 'ENCOMENDA', 'ENTREGA', 'Torta para reunião de família', 'EM_ROTA'),
    (5, NULL, '2026-11-10 11:00', '2026-11-10 17:00', 'ENCOMENDA', 'RETIRADA', 'Retirada no balcão às 17h', 'PRONTO'),
    (7, 8, '2026-11-12 08:30', '2026-11-19 08:00', 'ENCOMENDA', 'ENTREGA', 'Evento corporativo dia 19/11', 'EM_PRODUCAO'),
    (6, NULL, '2026-11-14 15:10', '2026-12-05 15:00', 'ENCOMENDA', 'RETIRADA', NULL, 'AGUARDANDO_PAGAMENTO');

-- Itens dos pedidos
INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco_venda, observacao_restricao) VALUES
    (1, 1, 1, 89.90, NULL),
    (1, 4, 12, 8.50, NULL),
    (2, 5, 6, 9.00, NULL),
    (2, 4, 6, 8.50, NULL),
    (3, 2, 2, 120.00, NULL),
    (3, 7, 1, 54.00, NULL),
    (4, 1, 1, 89.90, NULL),
    (5, 7, 2, 54.00, NULL),
    (5, 5, 4, 9.00, NULL),
    (6, 3, 1, 95.00, NULL),
    (7, 1, 2, 89.90, 'sem nozes'),
    (7, 6, 1, 45.00, NULL),
    (8, 4, 60, 8.00, 'metade sem lactose'),
    (8, 2, 3, 115.00, NULL),
    (9, 3, 1, 95.00, NULL);

-- Entregas
INSERT INTO entrega (id_pedido, entregador, custo_entrega, taxa_cobrada_cliente, data_hora_saida) VALUES
    (1, 'Diego Martins Pereira', 8.00, 12.00, '2026-10-21 15:30'),
    (3, 'Diego Martins Pereira', 8.00, 12.00, '2026-10-26 10:45'),
    (6, 'Diego Martins Pereira', 10.00, 15.00, '2026-11-16 14:20'),
    (8, 'Diego Martins Pereira', 9.00, 14.00, NULL);

-- Pagamentos (sinal, quitação ou integral)
INSERT INTO pagamento (id_pedido, valor_pago, forma_pagamento, taxa_aplicada, valor_liquido, data_hora_pagamento, tipo_pagamento) VALUES
    (1, 203.90, 'PIX', 0.00, 203.90, '2026-10-20 10:40', 'INTEGRAL'),
    (2, 105.00, 'DINHEIRO', 0.00, 105.00, '2026-10-22 14:45', 'INTEGRAL'),
    (3, 153.00, 'PIX', 0.00, 153.00, '2026-10-25 09:20', 'SINAL'),
    (3, 153.00, 'CARTAO_CREDITO', 5.36, 147.64, '2026-10-26 10:30', 'QUITACAO'),
    (4, 44.95, 'PIX', 0.00, 44.95, '2026-10-28 13:40', 'SINAL'),
    (5, 144.00, 'CARTAO_DEBITO', 2.16, 141.84, '2026-11-05 11:00', 'INTEGRAL'),
    (6, 110.00, 'CARTAO_CREDITO', 3.85, 106.15, '2026-11-09 16:35', 'INTEGRAL'),
    (7, 112.40, 'PIX', 0.00, 112.40, '2026-11-10 11:10', 'SINAL'),
    (8, 419.50, 'BOLETO', 4.20, 415.30, '2026-11-12 09:00', 'SINAL'),
    (7, 112.40, 'PIX', 0.00, 112.40, '2026-11-14 16:50', 'QUITACAO');

-- Produção dos pedidos
INSERT INTO producao_pedido (id_pedido, id_funcionario, funcao, data_hora) VALUES
    (1, 1, 'Confeiteiro', '2026-10-20 17:00'),
    (1, 2, 'Auxiliar de produção', '2026-10-20 17:00'),
    (2, 1, 'Confeiteiro', '2026-10-22 17:00'),
    (2, 2, 'Auxiliar de produção', '2026-10-22 17:00'),
    (3, 1, 'Confeiteiro', '2026-10-25 17:00'),
    (3, 2, 'Auxiliar de produção', '2026-10-25 17:00'),
    (4, 1, 'Confeiteiro', '2026-10-28 17:00'),
    (4, 2, 'Auxiliar de produção', '2026-10-28 17:00'),
    (5, 1, 'Confeiteiro', '2026-11-05 17:00'),
    (5, 2, 'Auxiliar de produção', '2026-11-05 17:00'),
    (6, 1, 'Confeiteiro', '2026-11-09 17:00'),
    (6, 2, 'Auxiliar de produção', '2026-11-09 17:00'),
    (7, 1, 'Confeiteiro', '2026-11-10 17:00'),
    (7, 2, 'Auxiliar de produção', '2026-11-10 17:00'),
    (8, 1, 'Confeiteiro', '2026-11-13 07:30'),
    (8, 2, 'Auxiliar de produção', '2026-11-13 07:30');

-- Despesas
INSERT INTO despesa (id_setor, id_funcionario, valor_despesa, tipo_despesa, status_despesa, data_vencimento, data_pagamento, categoria, favorecido, forma_pagamento, motivo_cancelamento) VALUES
    (4, 3, 2400.00, 'Aluguel', 'PAGA', '2026-11-05', '2026-11-04', 'ALUGUEL', 'Imobiliária Central', 'Boleto', NULL),
    (4, 3, 487.30, 'Energia elétrica', 'PAGA', '2026-11-10', '2026-11-09', 'ENERGIA', 'CPFL', 'Boleto', NULL),
    (4, 3, 142.80, 'Água e esgoto', 'PAGA', '2026-11-12', '2026-11-12', 'AGUA', 'SAAE Indaiatuba', 'Pix', NULL),
    (4, 3, 119.90, 'Internet', 'PENDENTE', '2026-11-20', NULL, 'INTERNET', 'Vivo', NULL, NULL),
    (1, 1, 185.00, 'Gás de cozinha', 'PAGA', '2026-11-03', '2026-11-03', 'GAS', 'Distribuidora de gás', 'Dinheiro', NULL),
    (1, 1, 350.00, 'Manutenção do forno', 'PENDENTE', '2026-11-25', NULL, 'OUTRAS', 'Assistência técnica', NULL, NULL),
    (3, 3, 210.00, 'Combustível das entregas', 'PAGA', '2026-11-08', '2026-11-08', 'ENTREGAS', 'Posto Indaiatuba', 'Pix', NULL),
    (2, 2, 90.00, 'Material de divulgação', 'CANCELADA', '2026-11-15', NULL, 'OUTRAS', 'Gráfica', NULL, 'Campanha adiada');

-- Logs de auditoria
INSERT INTO log_auditoria (id_funcionario, acao_realizada, tabela_afetada, data_hora) VALUES
    (3, 'Cadastro de insumo: Morango', 'insumo', '2026-10-15 08:20'),
    (1, 'Entrada de compra de farinha de trigo', 'movimentacao_estoque', '2026-10-15 08:30'),
    (2, 'Pedido cancelado a pedido do cliente', 'pedido', '2026-10-29 10:05'),
    (1, 'Perda registrada: ovos quebrados', 'movimentacao_estoque', '2026-10-30 18:10'),
    (3, 'Alteração de preço do produto Torta de Morango', 'produto', '2026-11-01 09:30'),
    (1, 'Perda registrada: morangos estragados', 'movimentacao_estoque', '2026-11-02 17:30'),
    (3, 'Alteração de status de despesa para PAGA', 'despesa', '2026-11-04 17:00'),
    (1, 'Ajuste de estoque: farinha de trigo (inventário)', 'movimentacao_estoque', '2026-11-06 09:00');

-- Movimentações de estoque (compras, baixas de produção, perdas e ajustes)
INSERT INTO movimentacao_estoque (id_insumo, id_fornecedor, id_pedido, id_funcionario, tipo, quantidade, custo_unitario, motivo, data_hora) VALUES
    (1, 1, NULL, 1, 'ENTRADA_COMPRA', 20000, 0.0045, 'Compra de insumos', '2026-10-15 08:30'),
    (2, 1, NULL, 1, 'ENTRADA_COMPRA', 15000, 0.0038, 'Compra de insumos', '2026-10-15 08:30'),
    (10, 1, NULL, 1, 'ENTRADA_COMPRA', 600, 0.0200, 'Compra de insumos', '2026-10-15 08:40'),
    (12, 4, NULL, 1, 'ENTRADA_COMPRA', 1000, 0.0380, 'Compra de insumos', '2026-10-15 08:50'),
    (3, 4, NULL, 1, 'ENTRADA_COMPRA', 4000, 0.0420, 'Compra de insumos', '2026-10-15 09:10'),
    (4, 4, NULL, 1, 'ENTRADA_COMPRA', 4500, 0.0480, 'Compra de insumos', '2026-10-15 09:10'),
    (6, 2, NULL, 1, 'ENTRADA_COMPRA', 6000, 0.0420, 'Compra de insumos', '2026-10-15 09:40'),
    (7, 2, NULL, 1, 'ENTRADA_COMPRA', 12000, 0.0049, 'Compra de insumos', '2026-10-15 09:40'),
    (8, 2, NULL, 1, 'ENTRADA_COMPRA', 3000, 0.0140, 'Compra de insumos', '2026-10-15 09:40'),
    (9, 2, NULL, 1, 'ENTRADA_COMPRA', 6000, 0.0160, 'Compra de insumos', '2026-10-15 09:40'),
    (5, 3, NULL, 1, 'ENTRADA_COMPRA', 120, 0.9000, 'Compra de insumos', '2026-10-15 10:20'),
    (13, 5, NULL, 1, 'ENTRADA_COMPRA', 40, 3.5000, 'Compra de insumos', '2026-10-15 11:00'),
    (1, NULL, 1, 2, 'SAIDA_PRODUCAO', 780, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (2, NULL, 1, 2, 'SAIDA_PRODUCAO', 670, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (3, NULL, 1, 2, 'SAIDA_PRODUCAO', 200, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (5, NULL, 1, 2, 'SAIDA_PRODUCAO', 16, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (6, NULL, 1, 2, 'SAIDA_PRODUCAO', 450, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (7, NULL, 1, 2, 'SAIDA_PRODUCAO', 560, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (10, NULL, 1, 2, 'SAIDA_PRODUCAO', 39, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (13, NULL, 1, 2, 'SAIDA_PRODUCAO', 1, NULL, 'Baixa automática na produção', '2026-10-20 17:00'),
    (1, NULL, 2, 2, 'SAIDA_PRODUCAO', 360, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (2, NULL, 2, 2, 'SAIDA_PRODUCAO', 450, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (4, NULL, 2, 2, 'SAIDA_PRODUCAO', 240, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (5, NULL, 2, 2, 'SAIDA_PRODUCAO', 12, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (6, NULL, 2, 2, 'SAIDA_PRODUCAO', 330, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (7, NULL, 2, 2, 'SAIDA_PRODUCAO', 180, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (10, NULL, 2, 2, 'SAIDA_PRODUCAO', 12, NULL, 'Baixa automática na produção', '2026-10-22 17:00'),
    (11, 6, NULL, 1, 'ENTRADA_COMPRA', 1500, 0.0200, 'Compra de insumos', '2026-10-24 08:15'),
    (4, NULL, 3, 2, 'SAIDA_PRODUCAO', 250, NULL, 'Baixa automática na produção', '2026-10-25 17:00'),
    (6, NULL, 3, 2, 'SAIDA_PRODUCAO', 100, NULL, 'Baixa automática na produção', '2026-10-25 17:00'),
    (8, NULL, 3, 2, 'SAIDA_PRODUCAO', 100, NULL, 'Baixa automática na produção', '2026-10-25 17:00'),
    (9, NULL, 3, 2, 'SAIDA_PRODUCAO', 1600, NULL, 'Baixa automática na produção', '2026-10-25 17:00'),
    (12, NULL, 3, 2, 'SAIDA_PRODUCAO', 270, NULL, 'Baixa automática na produção', '2026-10-25 17:00'),
    (13, NULL, 3, 2, 'SAIDA_PRODUCAO', 1, NULL, 'Baixa automática na produção', '2026-10-25 17:00'),
    (1, NULL, 4, 1, 'PERDA', 300, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (2, NULL, 4, 1, 'PERDA', 250, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (3, NULL, 4, 1, 'PERDA', 200, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (5, NULL, 4, 1, 'PERDA', 4, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (6, NULL, 4, 1, 'PERDA', 150, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (7, NULL, 4, 1, 'PERDA', 200, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (10, NULL, 4, 1, 'PERDA', 15, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (13, NULL, 4, 1, 'PERDA', 1, NULL, 'Perda por cancelamento após produção', '2026-10-28 17:00'),
    (5, NULL, NULL, 1, 'PERDA', 6, NULL, 'Ovos quebrados no transporte', '2026-10-30 18:10'),
    (11, NULL, NULL, 1, 'PERDA', 250, NULL, 'Morangos estragados', '2026-11-02 17:30'),
    (5, 3, NULL, 1, 'ENTRADA_COMPRA', 90, 0.9200, 'Compra de insumos', '2026-11-03 08:20'),
    (7, 2, NULL, 1, 'ENTRADA_COMPRA', 6000, 0.0052, 'Compra de insumos', '2026-11-03 08:50'),
    (1, NULL, 5, 2, 'SAIDA_PRODUCAO', 80, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (2, NULL, 5, 2, 'SAIDA_PRODUCAO', 160, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (4, NULL, 5, 2, 'SAIDA_PRODUCAO', 660, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (5, NULL, 5, 2, 'SAIDA_PRODUCAO', 4, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (6, NULL, 5, 2, 'SAIDA_PRODUCAO', 120, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (8, NULL, 5, 2, 'SAIDA_PRODUCAO', 200, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (12, NULL, 5, 2, 'SAIDA_PRODUCAO', 60, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (13, NULL, 5, 2, 'SAIDA_PRODUCAO', 2, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (1, NULL, NULL, 1, 'AJUSTE_SAIDA', 350, NULL, 'Ajuste de inventário: contagem menor que o sistema', '2026-11-06 09:00'),
    (2, NULL, NULL, 1, 'AJUSTE_ENTRADA', 120, NULL, 'Ajuste de inventário: contagem maior que o sistema', '2026-11-06 09:05'),
    (11, 6, NULL, 1, 'ENTRADA_COMPRA', 1800, 0.0210, 'Compra de insumos', '2026-11-08 09:00'),
    (2, 1, NULL, 1, 'ENTRADA_COMPRA', 10000, 0.0040, 'Compra de insumos', '2026-11-08 09:15'),
    (1, NULL, 6, 2, 'SAIDA_PRODUCAO', 250, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (2, NULL, 6, 2, 'SAIDA_PRODUCAO', 150, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (5, NULL, 6, 2, 'SAIDA_PRODUCAO', 2, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (6, NULL, 6, 2, 'SAIDA_PRODUCAO', 120, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (8, NULL, 6, 2, 'SAIDA_PRODUCAO', 400, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (11, NULL, 6, 2, 'SAIDA_PRODUCAO', 500, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (13, NULL, 6, 2, 'SAIDA_PRODUCAO', 1, NULL, 'Baixa automática na produção', '2026-11-09 17:00'),
    (1, NULL, 7, 2, 'SAIDA_PRODUCAO', 600, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (2, NULL, 7, 2, 'SAIDA_PRODUCAO', 600, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (3, NULL, 7, 2, 'SAIDA_PRODUCAO', 400, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (5, NULL, 7, 2, 'SAIDA_PRODUCAO', 12, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (6, NULL, 7, 2, 'SAIDA_PRODUCAO', 300, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (7, NULL, 7, 2, 'SAIDA_PRODUCAO', 900, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (9, NULL, 7, 2, 'SAIDA_PRODUCAO', 395, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (10, NULL, 7, 2, 'SAIDA_PRODUCAO', 30, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (13, NULL, 7, 2, 'SAIDA_PRODUCAO', 2, NULL, 'Baixa automática na produção', '2026-11-10 17:00'),
    (6, 2, NULL, 1, 'ENTRADA_COMPRA', 3000, 0.0440, 'Compra de insumos', '2026-11-11 08:40'),
    (9, 2, NULL, 1, 'ENTRADA_COMPRA', 2000, 0.0165, 'Compra de insumos', '2026-11-11 08:40'),
    (1, NULL, 8, 2, 'SAIDA_PRODUCAO', 2400, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (2, NULL, 8, 2, 'SAIDA_PRODUCAO', 2100, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (5, NULL, 8, 2, 'SAIDA_PRODUCAO', 60, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (6, NULL, 8, 2, 'SAIDA_PRODUCAO', 1650, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (7, NULL, 8, 2, 'SAIDA_PRODUCAO', 1800, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (9, NULL, 8, 2, 'SAIDA_PRODUCAO', 2400, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (10, NULL, 8, 2, 'SAIDA_PRODUCAO', 120, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (12, NULL, 8, 2, 'SAIDA_PRODUCAO', 360, NULL, 'Baixa automática na produção', '2026-11-13 07:30');

COMMIT;
