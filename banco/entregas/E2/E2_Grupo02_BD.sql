-- CoreERP (Sabor e Magia) - Banco de Dados I - Grupo 02
-- Script completo: DDL + DML + consultas (PostgreSQL 17)
-- Rodar em um banco vazio, por exemplo: psql -U erpcore_user -d erpcore -f E2_Grupo02_BD.sql

-- ============================================================
-- PARTE 1: DDL (criação das tabelas)
-- ============================================================

-- ERPCore - modelo físico (PostgreSQL 17)
-- Totais e subtotais não são guardados: são calculados nas consultas
-- Banco: erpcore | Usuário: erpcore_user

BEGIN;

-- Tabelas independentes
CREATE TABLE cargo (
    id_cargo      INTEGER GENERATED ALWAYS AS IDENTITY,
    nome_cargo    VARCHAR(80)   NOT NULL,
    salario_base  NUMERIC(12,2) NOT NULL,
    CONSTRAINT pk_cargo PRIMARY KEY (id_cargo),
    CONSTRAINT uq_cargo_nome UNIQUE (nome_cargo),
    CONSTRAINT ck_cargo_salario CHECK (salario_base >= 0)
);

CREATE TABLE setor (
    id_setor    INTEGER GENERATED ALWAYS AS IDENTITY,
    nome_setor  VARCHAR(80) NOT NULL,
    CONSTRAINT pk_setor PRIMARY KEY (id_setor),
    CONSTRAINT uq_setor_nome UNIQUE (nome_setor)
);

CREATE TABLE cliente (
    id_cliente       INTEGER GENERATED ALWAYS AS IDENTITY,
    nome             VARCHAR(120) NOT NULL,
    cpf_cnpj         VARCHAR(14)  NOT NULL,   -- só dígitos
    data_nascimento  DATE,                    -- opcional (empresa)
    CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_cpf_cnpj UNIQUE (cpf_cnpj),
    CONSTRAINT ck_cliente_cpf_cnpj
        CHECK (cpf_cnpj ~ '^([0-9]{11}|[0-9]{14})$')
);

CREATE TABLE produto (
    id_produto      INTEGER GENERATED ALWAYS AS IDENTITY,
    nome            VARCHAR(120)  NOT NULL,
    preco_unitario  NUMERIC(12,2) NOT NULL,
    quantidade      INTEGER       NOT NULL DEFAULT 0,
    data_validade   DATE,
    CONSTRAINT pk_produto PRIMARY KEY (id_produto),
    CONSTRAINT ck_produto_preco CHECK (preco_unitario >= 0),
    CONSTRAINT ck_produto_qtd CHECK (quantidade >= 0)
);

CREATE TABLE insumo (
    id_insumo           INTEGER GENERATED ALWAYS AS IDENTITY,
    nome                VARCHAR(120)  NOT NULL,
    unidade_medida      VARCHAR(20)   NOT NULL,   -- kg, g, l, un...
    quantidade_estoque  NUMERIC(12,3) NOT NULL DEFAULT 0,  -- pode ficar negativo (RN10)
    estoque_minimo      NUMERIC(12,3) NOT NULL DEFAULT 0,
    custo_unitario      NUMERIC(12,4) NOT NULL,   -- 4 casas: custo por g/ml
    data_validade       DATE,
    CONSTRAINT pk_insumo PRIMARY KEY (id_insumo),
    CONSTRAINT ck_insumo_estoque_minimo CHECK (estoque_minimo >= 0),
    CONSTRAINT ck_insumo_custo CHECK (custo_unitario >= 0)
);

CREATE TABLE fornecedor (
    id_fornecedor  INTEGER GENERATED ALWAYS AS IDENTITY,
    nome           VARCHAR(120) NOT NULL,
    cpf_cnpj       VARCHAR(14)  NOT NULL,   -- só dígitos
    email          VARCHAR(150),
    CONSTRAINT pk_fornecedor PRIMARY KEY (id_fornecedor),
    CONSTRAINT uq_fornecedor_cpf_cnpj UNIQUE (cpf_cnpj),
    CONSTRAINT ck_fornecedor_cpf_cnpj
        CHECK (cpf_cnpj ~ '^([0-9]{11}|[0-9]{14})$')
);

-- Tabelas dependentes
CREATE TABLE endereco (
    id_endereco  INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cliente   INTEGER      NOT NULL,
    cep          CHAR(8)      NOT NULL,   -- texto: preserva o zero
    rua          VARCHAR(120) NOT NULL,
    numero       VARCHAR(10)  NOT NULL,   -- aceita "123A", "S/N"
    complemento  VARCHAR(80),             -- opcional
    bairro       VARCHAR(80)  NOT NULL,
    cidade       VARCHAR(80)  NOT NULL,
    uf           CHAR(2)      NOT NULL,
    CONSTRAINT pk_endereco PRIMARY KEY (id_endereco),
    CONSTRAINT fk_endereco_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente (id_cliente) ON DELETE CASCADE,
    CONSTRAINT ck_endereco_cep CHECK (cep ~ '^[0-9]{8}$'),
    CONSTRAINT ck_endereco_uf CHECK (uf ~ '^[A-Z]{2}$')
);

CREATE TABLE telefone_cliente (
    id_telefone  INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cliente   INTEGER     NOT NULL,
    telefone     VARCHAR(11) NOT NULL,   -- DDD + número, só dígitos
    CONSTRAINT pk_telefone_cliente PRIMARY KEY (id_telefone),
    CONSTRAINT fk_telefone_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente (id_cliente) ON DELETE CASCADE,
    CONSTRAINT uq_telefone_cliente UNIQUE (id_cliente, telefone),
    CONSTRAINT ck_telefone_cliente CHECK (telefone ~ '^[0-9]{10,11}$')
);

CREATE TABLE telefone_fornecedor (
    id_telefone    INTEGER GENERATED ALWAYS AS IDENTITY,
    id_fornecedor  INTEGER     NOT NULL,
    telefone       VARCHAR(11) NOT NULL,
    CONSTRAINT pk_telefone_fornecedor PRIMARY KEY (id_telefone),
    CONSTRAINT fk_telefone_fornecedor FOREIGN KEY (id_fornecedor)
        REFERENCES fornecedor (id_fornecedor) ON DELETE CASCADE,
    CONSTRAINT uq_telefone_fornecedor UNIQUE (id_fornecedor, telefone),
    CONSTRAINT ck_telefone_fornecedor
        CHECK (telefone ~ '^[0-9]{10,11}$')
);

CREATE TABLE funcionario (
    id_funcionario   INTEGER GENERATED ALWAYS AS IDENTITY,
    id_setor         INTEGER      NOT NULL,
    id_cargo         INTEGER      NOT NULL,
    nome             VARCHAR(120) NOT NULL,
    cpf              CHAR(11)     NOT NULL,
    email            VARCHAR(150) NOT NULL,
    data_nascimento  DATE         NOT NULL,
    data_admissao    DATE         NOT NULL,
    n_dependentes    SMALLINT,               -- opcional
    login            VARCHAR(50)  NOT NULL,
    senha_hash       VARCHAR(255) NOT NULL,  -- nunca a senha pura
    papel_acesso     VARCHAR(30)  NOT NULL,  -- perfil de acesso
    CONSTRAINT pk_funcionario PRIMARY KEY (id_funcionario),
    CONSTRAINT fk_funcionario_setor FOREIGN KEY (id_setor)
        REFERENCES setor (id_setor),
    CONSTRAINT fk_funcionario_cargo FOREIGN KEY (id_cargo)
        REFERENCES cargo (id_cargo),
    CONSTRAINT uq_funcionario_cpf UNIQUE (cpf),
    CONSTRAINT uq_funcionario_email UNIQUE (email),
    CONSTRAINT uq_funcionario_login UNIQUE (login),
    CONSTRAINT ck_funcionario_cpf CHECK (cpf ~ '^[0-9]{11}$'),
    CONSTRAINT ck_funcionario_email CHECK (position('@' IN email) > 1),
    CONSTRAINT ck_funcionario_deps CHECK (n_dependentes >= 0)
);

CREATE TABLE telefone_funcionario (
    id_telefone     INTEGER GENERATED ALWAYS AS IDENTITY,
    id_funcionario  INTEGER     NOT NULL,
    telefone        VARCHAR(11) NOT NULL,
    CONSTRAINT pk_telefone_funcionario PRIMARY KEY (id_telefone),
    CONSTRAINT fk_telefone_funcionario FOREIGN KEY (id_funcionario)
        REFERENCES funcionario (id_funcionario) ON DELETE CASCADE,
    CONSTRAINT uq_telefone_funcionario
        UNIQUE (id_funcionario, telefone),
    CONSTRAINT ck_telefone_funcionario
        CHECK (telefone ~ '^[0-9]{10,11}$')
);

-- tipo_pedido e forma_entrega: valores ainda a definir, sem CHECK
CREATE TABLE pedido (
    id_pedido         INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cliente        INTEGER       NOT NULL,
    id_endereco       INTEGER,                 -- vazio em retirada
    data_hora_pedido  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tipo_pedido       VARCHAR(30)   NOT NULL,
    forma_entrega     VARCHAR(30)   NOT NULL,
    descricao_pedido  VARCHAR(500),
    status            VARCHAR(30)   NOT NULL DEFAULT 'AGUARDANDO_PAGAMENTO',
    CONSTRAINT pk_pedido PRIMARY KEY (id_pedido),
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente (id_cliente),
    CONSTRAINT fk_pedido_endereco FOREIGN KEY (id_endereco)
        REFERENCES endereco (id_endereco),
    CONSTRAINT ck_pedido_status CHECK (status IN
        ('AGUARDANDO_PAGAMENTO', 'EM_PRODUCAO', 'PRONTO', 'EM_ROTA',
         'CONCLUIDO', 'CANCELADO'))
);

CREATE TABLE pagamento (
    id_pagamento         INTEGER GENERATED ALWAYS AS IDENTITY,
    id_pedido            INTEGER       NOT NULL,
    valor_pago           NUMERIC(12,2) NOT NULL,
    forma_pagamento      VARCHAR(20)   NOT NULL,
    taxa_aplicada        NUMERIC(12,2) NOT NULL DEFAULT 0,
    valor_liquido        NUMERIC(12,2) NOT NULL,
    data_hora_pagamento  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tipo_pagamento       VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_pagamento PRIMARY KEY (id_pagamento),
    CONSTRAINT fk_pagamento_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido),
    CONSTRAINT ck_pagamento_valor CHECK (valor_pago > 0),
    CONSTRAINT ck_pagamento_taxa CHECK (taxa_aplicada >= 0),
    CONSTRAINT ck_pagamento_liquido CHECK (valor_liquido >= 0),
    CONSTRAINT ck_pagamento_forma CHECK (forma_pagamento IN
        ('DINHEIRO', 'PIX', 'CARTAO_CREDITO', 'CARTAO_DEBITO',
         'BOLETO'))
);

CREATE TABLE entrega (
    id_entrega            INTEGER GENERATED ALWAYS AS IDENTITY,
    id_pedido             INTEGER       NOT NULL,
    entregador            VARCHAR(120)  NOT NULL,
    custo_entrega         NUMERIC(12,2) NOT NULL DEFAULT 0,
    taxa_cobrada_cliente  NUMERIC(12,2) NOT NULL DEFAULT 0,
    data_hora_saida       TIMESTAMP,              -- vazia até sair
    CONSTRAINT pk_entrega PRIMARY KEY (id_entrega),
    CONSTRAINT fk_entrega_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido),
    CONSTRAINT uq_entrega_pedido UNIQUE (id_pedido),
    CONSTRAINT ck_entrega_custo CHECK (custo_entrega >= 0),
    CONSTRAINT ck_entrega_taxa CHECK (taxa_cobrada_cliente >= 0)
);

CREATE TABLE despesa (
    id_despesa       INTEGER GENERATED ALWAYS AS IDENTITY,
    id_setor         INTEGER       NOT NULL,
    id_funcionario   INTEGER       NOT NULL,
    valor_despesa    NUMERIC(12,2) NOT NULL,
    tipo_despesa     VARCHAR(50)   NOT NULL,
    status_despesa   VARCHAR(20)   NOT NULL DEFAULT 'PENDENTE',
    data_vencimento  DATE          NOT NULL,
    data_pagamento   DATE,                  -- vazia até ser paga
    CONSTRAINT pk_despesa PRIMARY KEY (id_despesa),
    CONSTRAINT fk_despesa_setor FOREIGN KEY (id_setor)
        REFERENCES setor (id_setor),
    CONSTRAINT fk_despesa_funcionario FOREIGN KEY (id_funcionario)
        REFERENCES funcionario (id_funcionario),
    CONSTRAINT ck_despesa_valor CHECK (valor_despesa >= 0),
    CONSTRAINT ck_despesa_status CHECK (status_despesa IN
        ('PENDENTE', 'PAGA', 'CANCELADA')),
    -- despesa paga precisa ter a data do pagamento
    CONSTRAINT ck_despesa_pagamento CHECK
        (status_despesa <> 'PAGA' OR data_pagamento IS NOT NULL)
);

CREATE TABLE log_auditoria (
    id_log          INTEGER GENERATED ALWAYS AS IDENTITY,
    id_funcionario  INTEGER      NOT NULL,
    acao_realizada  VARCHAR(200) NOT NULL,
    tabela_afetada  VARCHAR(60)  NOT NULL,
    data_hora       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_log_auditoria PRIMARY KEY (id_log),
    CONSTRAINT fk_log_funcionario FOREIGN KEY (id_funcionario)
        REFERENCES funcionario (id_funcionario)
);

-- quantidade sempre positiva; o tipo define se soma ou subtrai
CREATE TABLE movimentacao_estoque (
    id_movimentacao  INTEGER GENERATED ALWAYS AS IDENTITY,
    id_insumo        INTEGER       NOT NULL,
    id_fornecedor    INTEGER,                 -- só na entrada de compra
    id_pedido        INTEGER,                 -- só na saída de produção
    id_funcionario   INTEGER,                 -- quem registrou (auditoria)
    tipo             VARCHAR(20)   NOT NULL,
    quantidade       NUMERIC(12,3) NOT NULL,
    custo_unitario   NUMERIC(12,4),           -- custo pago na entrada
    motivo           VARCHAR(200),
    data_hora        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_movimentacao PRIMARY KEY (id_movimentacao),
    CONSTRAINT fk_mov_insumo FOREIGN KEY (id_insumo)
        REFERENCES insumo (id_insumo),
    CONSTRAINT fk_mov_fornecedor FOREIGN KEY (id_fornecedor)
        REFERENCES fornecedor (id_fornecedor),
    CONSTRAINT fk_mov_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido),
    CONSTRAINT fk_mov_funcionario FOREIGN KEY (id_funcionario)
        REFERENCES funcionario (id_funcionario),
    CONSTRAINT ck_mov_tipo CHECK (tipo IN
        ('ENTRADA_COMPRA', 'AJUSTE_ENTRADA', 'AJUSTE_SAIDA',
         'PERDA', 'SAIDA_PRODUCAO')),
    CONSTRAINT ck_mov_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_mov_custo CHECK (custo_unitario IS NULL
                                   OR custo_unitario >= 0),
    -- entrada de compra precisa de fornecedor
    CONSTRAINT ck_mov_fornecedor CHECK
        (tipo <> 'ENTRADA_COMPRA' OR id_fornecedor IS NOT NULL)
);

-- Tabelas associativas (N:N)
CREATE TABLE item_pedido (
    id_pedido             INTEGER       NOT NULL,
    id_produto            INTEGER       NOT NULL,
    quantidade            INTEGER       NOT NULL,
    preco_venda           NUMERIC(12,2) NOT NULL,   -- preço no ato da venda
    observacao_restricao  VARCHAR(200),             -- ex.: sem lactose
    CONSTRAINT pk_item_pedido PRIMARY KEY (id_pedido, id_produto),
    CONSTRAINT fk_item_pedido_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido) ON DELETE CASCADE,
    CONSTRAINT fk_item_pedido_produto FOREIGN KEY (id_produto)
        REFERENCES produto (id_produto),
    CONSTRAINT ck_item_pedido_qtd CHECK (quantidade > 0),
    CONSTRAINT ck_item_pedido_preco CHECK (preco_venda >= 0)
);

CREATE TABLE receita (
    id_produto            INTEGER       NOT NULL,
    id_insumo             INTEGER       NOT NULL,
    quantidade_utilizada  NUMERIC(12,3) NOT NULL,
    CONSTRAINT pk_receita PRIMARY KEY (id_produto, id_insumo),
    CONSTRAINT fk_receita_produto FOREIGN KEY (id_produto)
        REFERENCES produto (id_produto) ON DELETE CASCADE,
    CONSTRAINT fk_receita_insumo FOREIGN KEY (id_insumo)
        REFERENCES insumo (id_insumo),
    CONSTRAINT ck_receita_qtd CHECK (quantidade_utilizada > 0)
);

CREATE TABLE producao_pedido (
    id_pedido       INTEGER     NOT NULL,
    id_funcionario  INTEGER     NOT NULL,
    funcao          VARCHAR(60) NOT NULL,
    data_hora       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- "funcao" na chave: o mesmo funcionário pode ter 2 funções
    -- no mesmo pedido
    CONSTRAINT pk_producao_pedido
        PRIMARY KEY (id_pedido, id_funcionario, funcao),
    CONSTRAINT fk_producao_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido) ON DELETE CASCADE,
    CONSTRAINT fk_producao_funcionario FOREIGN KEY (id_funcionario)
        REFERENCES funcionario (id_funcionario)
);

-- Índices nas chaves estrangeiras
CREATE INDEX idx_endereco_cliente     ON endereco (id_cliente);
CREATE INDEX idx_funcionario_setor    ON funcionario (id_setor);
CREATE INDEX idx_funcionario_cargo    ON funcionario (id_cargo);
CREATE INDEX idx_pedido_cliente       ON pedido (id_cliente);
CREATE INDEX idx_pedido_endereco      ON pedido (id_endereco);
CREATE INDEX idx_pagamento_pedido     ON pagamento (id_pedido);
CREATE INDEX idx_despesa_setor        ON despesa (id_setor);
CREATE INDEX idx_despesa_funcionario  ON despesa (id_funcionario);
CREATE INDEX idx_log_funcionario      ON log_auditoria (id_funcionario);
CREATE INDEX idx_mov_insumo           ON movimentacao_estoque (id_insumo);
CREATE INDEX idx_mov_fornecedor       ON movimentacao_estoque (id_fornecedor);
CREATE INDEX idx_mov_pedido           ON movimentacao_estoque (id_pedido);
CREATE INDEX idx_mov_funcionario      ON movimentacao_estoque (id_funcionario);
CREATE INDEX idx_item_pedido_produto  ON item_pedido (id_produto);
CREATE INDEX idx_receita_insumo       ON receita (id_insumo);
CREATE INDEX idx_producao_funcionario ON producao_pedido (id_funcionario);

COMMIT;

-- ============================================================
-- PARTE 2: DML (dados de teste)
-- ============================================================

-- ERPCore - dados de teste (Sabor e Magia)
-- Rodar depois do 01_schema.sql, com o banco vazio (00_reset.sql + 01_schema.sql)
-- Os ids seguem a ordem dos INSERTs (colunas IDENTITY começam em 1)

BEGIN;

-- Cargos
INSERT INTO cargo (nome_cargo, salario_base) VALUES
    ('Confeiteira Chefe', 3800.00),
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

-- Funcionários (senha_hash = SHA-256 de uma senha de teste)
INSERT INTO funcionario (id_setor, id_cargo, nome, cpf, email, data_nascimento, data_admissao, n_dependentes, login, senha_hash, papel_acesso) VALUES
    (1, 1, 'Marina Albuquerque Costa', '12345678909', 'marina.costa@saboremagia.com.br', '1988-03-14', '2021-02-01', 2, 'marina.costa', '9c87ec40f39cb7db38fbf74f7e50be0ef053ffe39f1f635e3dc488fda5eec2aa', 'PRODUCAO'),
    (1, 2, 'Rafael Souza Lima', '23456789173', 'rafael.lima@saboremagia.com.br', '1996-07-22', '2023-05-15', 0, 'rafael.lima', 'bf8e52ab8c5c158436a06e0941b32b16011342a802d9379f62d71982c22b3f78', 'PRODUCAO'),
    (2, 3, 'Camila Ferreira Rocha', '34567891228', 'camila.rocha@saboremagia.com.br', '1999-11-05', '2024-01-08', 1, 'camila.rocha', 'bb2f9006ada5fc349598f3b3da4f64efbd5ab0028f3ba3a25a874b3e85e5becb', 'ATENDIMENTO'),
    (3, 4, 'Diego Martins Pereira', '45678912364', 'diego.pereira@saboremagia.com.br', '1994-09-30', '2022-08-22', 3, 'diego.pereira', 'c87f4e996210b98682c5b9f4281a5f9519b997c8d9b08bc61eec9943d458ac99', 'ENTREGA'),
    (4, 5, 'Patrícia Nogueira Alves', '56789123482', 'patricia.alves@saboremagia.com.br', '1985-01-18', '2020-06-01', 2, 'patricia.alves', 'c8bf88abfbe2b7c67c242031dd9a6ed4d65308d0ff3c5399d2f4c10a04dba8df', 'GERENTE'),
    (5, 2, 'Bruno Teixeira Gomes', '67891234582', 'bruno.gomes@saboremagia.com.br', '1997-12-09', '2024-03-11', 0, 'bruno.gomes', '3d81f020e4a3910e01694169b862b102de50416722a916c0c0a196edf540aad0', 'ESTOQUE');

-- Telefones dos funcionários
INSERT INTO telefone_funcionario (id_funcionario, telefone) VALUES
    (1, '19981110001'),
    (2, '19981110002'),
    (3, '19981110003'),
    (4, '19981110004'),
    (5, '19981110005'),
    (5, '1938870001'),
    (6, '19981110006');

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

-- Pedidos (todos os status)
INSERT INTO pedido (id_cliente, id_endereco, data_hora_pedido, tipo_pedido, forma_entrega, descricao_pedido, status) VALUES
    (1, 1, '2026-10-20 10:15', 'ENCOMENDA', 'ENTREGA', 'Bolo de aniversário com a frase "Parabéns Ana"', 'CONCLUIDO'),
    (2, NULL, '2026-10-22 14:40', 'PRONTA_ENTREGA', 'RETIRADA', NULL, 'CONCLUIDO'),
    (3, 4, '2026-10-25 09:05', 'ENCOMENDA', 'ENTREGA', 'Cento de brigadeiro para festa infantil', 'CONCLUIDO'),
    (2, 3, '2026-10-28 13:25', 'ENCOMENDA', 'ENTREGA', 'Cancelado pelo cliente após a produção', 'CANCELADO'),
    (1, NULL, '2026-11-05 10:50', 'PRONTA_ENTREGA', 'RETIRADA', NULL, 'CONCLUIDO'),
    (4, 5, '2026-11-09 16:20', 'ENCOMENDA', 'ENTREGA', 'Torta para reunião de família', 'EM_ROTA'),
    (5, NULL, '2026-11-10 11:00', 'ENCOMENDA', 'RETIRADA', 'Retirada no balcão às 17h', 'PRONTO'),
    (7, 8, '2026-11-12 08:30', 'ENCOMENDA', 'ENTREGA', 'Evento corporativo dia 19/11', 'EM_PRODUCAO'),
    (6, NULL, '2026-11-14 15:10', 'ENCOMENDA', 'RETIRADA', NULL, 'AGUARDANDO_PAGAMENTO');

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
    (1, 1, 'Confeiteira', '2026-10-20 17:00'),
    (1, 2, 'Auxiliar de produção', '2026-10-20 17:00'),
    (2, 1, 'Confeiteira', '2026-10-22 17:00'),
    (2, 2, 'Auxiliar de produção', '2026-10-22 17:00'),
    (3, 1, 'Confeiteira', '2026-10-25 17:00'),
    (3, 2, 'Auxiliar de produção', '2026-10-25 17:00'),
    (4, 1, 'Confeiteira', '2026-10-28 17:00'),
    (4, 2, 'Auxiliar de produção', '2026-10-28 17:00'),
    (5, 1, 'Confeiteira', '2026-11-05 17:00'),
    (5, 2, 'Auxiliar de produção', '2026-11-05 17:00'),
    (6, 1, 'Confeiteira', '2026-11-09 17:00'),
    (6, 2, 'Auxiliar de produção', '2026-11-09 17:00'),
    (7, 1, 'Confeiteira', '2026-11-10 17:00'),
    (7, 2, 'Auxiliar de produção', '2026-11-10 17:00'),
    (8, 1, 'Confeiteira', '2026-11-13 07:30'),
    (8, 2, 'Auxiliar de produção', '2026-11-13 07:30');

-- Despesas
INSERT INTO despesa (id_setor, id_funcionario, valor_despesa, tipo_despesa, status_despesa, data_vencimento, data_pagamento) VALUES
    (4, 5, 2400.00, 'Aluguel', 'PAGA', '2026-11-05', '2026-11-04'),
    (4, 5, 487.30, 'Energia elétrica', 'PAGA', '2026-11-10', '2026-11-09'),
    (4, 5, 142.80, 'Água e esgoto', 'PAGA', '2026-11-12', '2026-11-12'),
    (4, 5, 119.90, 'Internet', 'PENDENTE', '2026-11-20', NULL),
    (1, 1, 185.00, 'Gás de cozinha', 'PAGA', '2026-11-03', '2026-11-03'),
    (1, 1, 350.00, 'Manutenção do forno', 'PENDENTE', '2026-11-25', NULL),
    (3, 4, 210.00, 'Combustível das entregas', 'PAGA', '2026-11-08', '2026-11-08'),
    (2, 3, 90.00, 'Material de divulgação', 'CANCELADA', '2026-11-15', NULL);

-- Logs de auditoria
INSERT INTO log_auditoria (id_funcionario, acao_realizada, tabela_afetada, data_hora) VALUES
    (5, 'Cadastro de insumo: Morango', 'insumo', '2026-10-15 08:20'),
    (6, 'Entrada de compra de farinha de trigo', 'movimentacao_estoque', '2026-10-15 08:30'),
    (3, 'Pedido cancelado a pedido do cliente', 'pedido', '2026-10-29 10:05'),
    (6, 'Perda registrada: ovos quebrados', 'movimentacao_estoque', '2026-10-30 18:10'),
    (5, 'Alteração de preço do produto Torta de Morango', 'produto', '2026-11-01 09:30'),
    (6, 'Perda registrada: morangos estragados', 'movimentacao_estoque', '2026-11-02 17:30'),
    (5, 'Alteração de status de despesa para PAGA', 'despesa', '2026-11-04 17:00'),
    (6, 'Ajuste de estoque: farinha de trigo (inventário)', 'movimentacao_estoque', '2026-11-06 09:00');

-- Movimentações de estoque (compras, baixas de produção, perdas e ajustes)
INSERT INTO movimentacao_estoque (id_insumo, id_fornecedor, id_pedido, id_funcionario, tipo, quantidade, custo_unitario, motivo, data_hora) VALUES
    (1, 1, NULL, 6, 'ENTRADA_COMPRA', 20000, 0.0045, 'Compra de insumos', '2026-10-15 08:30'),
    (2, 1, NULL, 6, 'ENTRADA_COMPRA', 15000, 0.0038, 'Compra de insumos', '2026-10-15 08:30'),
    (10, 1, NULL, 6, 'ENTRADA_COMPRA', 600, 0.0200, 'Compra de insumos', '2026-10-15 08:40'),
    (12, 4, NULL, 6, 'ENTRADA_COMPRA', 1000, 0.0380, 'Compra de insumos', '2026-10-15 08:50'),
    (3, 4, NULL, 6, 'ENTRADA_COMPRA', 4000, 0.0420, 'Compra de insumos', '2026-10-15 09:10'),
    (4, 4, NULL, 6, 'ENTRADA_COMPRA', 4500, 0.0480, 'Compra de insumos', '2026-10-15 09:10'),
    (6, 2, NULL, 6, 'ENTRADA_COMPRA', 6000, 0.0420, 'Compra de insumos', '2026-10-15 09:40'),
    (7, 2, NULL, 6, 'ENTRADA_COMPRA', 12000, 0.0049, 'Compra de insumos', '2026-10-15 09:40'),
    (8, 2, NULL, 6, 'ENTRADA_COMPRA', 3000, 0.0140, 'Compra de insumos', '2026-10-15 09:40'),
    (9, 2, NULL, 6, 'ENTRADA_COMPRA', 6000, 0.0160, 'Compra de insumos', '2026-10-15 09:40'),
    (5, 3, NULL, 6, 'ENTRADA_COMPRA', 120, 0.9000, 'Compra de insumos', '2026-10-15 10:20'),
    (13, 5, NULL, 6, 'ENTRADA_COMPRA', 40, 3.5000, 'Compra de insumos', '2026-10-15 11:00'),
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
    (11, 6, NULL, 6, 'ENTRADA_COMPRA', 1500, 0.0200, 'Compra de insumos', '2026-10-24 08:15'),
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
    (5, NULL, NULL, 6, 'PERDA', 6, NULL, 'Ovos quebrados no transporte', '2026-10-30 18:10'),
    (11, NULL, NULL, 6, 'PERDA', 250, NULL, 'Morangos estragados', '2026-11-02 17:30'),
    (5, 3, NULL, 6, 'ENTRADA_COMPRA', 90, 0.9200, 'Compra de insumos', '2026-11-03 08:20'),
    (7, 2, NULL, 6, 'ENTRADA_COMPRA', 6000, 0.0052, 'Compra de insumos', '2026-11-03 08:50'),
    (1, NULL, 5, 2, 'SAIDA_PRODUCAO', 80, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (2, NULL, 5, 2, 'SAIDA_PRODUCAO', 160, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (4, NULL, 5, 2, 'SAIDA_PRODUCAO', 660, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (5, NULL, 5, 2, 'SAIDA_PRODUCAO', 4, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (6, NULL, 5, 2, 'SAIDA_PRODUCAO', 120, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (8, NULL, 5, 2, 'SAIDA_PRODUCAO', 200, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (12, NULL, 5, 2, 'SAIDA_PRODUCAO', 60, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (13, NULL, 5, 2, 'SAIDA_PRODUCAO', 2, NULL, 'Baixa automática na produção', '2026-11-05 17:00'),
    (1, NULL, NULL, 6, 'AJUSTE_SAIDA', 350, NULL, 'Ajuste de inventário: contagem menor que o sistema', '2026-11-06 09:00'),
    (2, NULL, NULL, 6, 'AJUSTE_ENTRADA', 120, NULL, 'Ajuste de inventário: contagem maior que o sistema', '2026-11-06 09:05'),
    (11, 6, NULL, 6, 'ENTRADA_COMPRA', 1800, 0.0210, 'Compra de insumos', '2026-11-08 09:00'),
    (2, 1, NULL, 6, 'ENTRADA_COMPRA', 10000, 0.0040, 'Compra de insumos', '2026-11-08 09:15'),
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
    (6, 2, NULL, 6, 'ENTRADA_COMPRA', 3000, 0.0440, 'Compra de insumos', '2026-11-11 08:40'),
    (9, 2, NULL, 6, 'ENTRADA_COMPRA', 2000, 0.0165, 'Compra de insumos', '2026-11-11 08:40'),
    (1, NULL, 8, 2, 'SAIDA_PRODUCAO', 2400, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (2, NULL, 8, 2, 'SAIDA_PRODUCAO', 2100, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (5, NULL, 8, 2, 'SAIDA_PRODUCAO', 60, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (6, NULL, 8, 2, 'SAIDA_PRODUCAO', 1650, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (7, NULL, 8, 2, 'SAIDA_PRODUCAO', 1800, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (9, NULL, 8, 2, 'SAIDA_PRODUCAO', 2400, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (10, NULL, 8, 2, 'SAIDA_PRODUCAO', 120, NULL, 'Baixa automática na produção', '2026-11-13 07:30'),
    (12, NULL, 8, 2, 'SAIDA_PRODUCAO', 360, NULL, 'Baixa automática na produção', '2026-11-13 07:30');

COMMIT;

-- ============================================================
-- PARTE 3: Consultas
-- ============================================================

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
