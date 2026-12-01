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
    data_hora_entrega TIMESTAMP,               -- entrega ou retirada combinada (RF01)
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
    categoria        VARCHAR(30),           -- categoria da tela do Financeiro (RF03)
    favorecido       VARCHAR(120),          -- quem recebe o pagamento
    forma_pagamento  VARCHAR(30),           -- como foi paga
    comprovante      VARCHAR(200),          -- nome do arquivo do comprovante
    motivo_cancelamento VARCHAR(200),       -- por que foi cancelada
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

-- Cardápio de adicionais (RN07, RF14): o insumo que o cliente pode acrescentar a um
-- produto, com a porção e o preço definidos pela gestão
CREATE TABLE adicional (
    id_adicional  INTEGER GENERATED ALWAYS AS IDENTITY,
    id_insumo     INTEGER       NOT NULL,
    quantidade    NUMERIC(12,3) NOT NULL,   -- porção, na unidade do insumo
    preco         NUMERIC(12,2) NOT NULL,   -- por unidade do produto
    CONSTRAINT pk_adicional PRIMARY KEY (id_adicional),
    CONSTRAINT fk_adicional_insumo FOREIGN KEY (id_insumo)
        REFERENCES insumo (id_insumo),
    CONSTRAINT uq_adicional_insumo UNIQUE (id_insumo),
    CONSTRAINT ck_adicional_qtd CHECK (quantidade > 0),
    CONSTRAINT ck_adicional_preco CHECK (preco >= 0)
);

-- Personalização de um item do pedido (RN07): ingrediente acrescentado (com o preço
-- da época, já somado no preco_venda do item) ou tirado da ficha técnica (sem custo)
CREATE TABLE personalizacao_item (
    id_pedido        INTEGER       NOT NULL,
    id_produto       INTEGER       NOT NULL,
    id_insumo        INTEGER       NOT NULL,
    tipo             VARCHAR(10)   NOT NULL,   -- ADICIONAR ou REMOVER
    quantidade       NUMERIC(12,3) NOT NULL,   -- por unidade do produto
    preco_adicional  NUMERIC(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT pk_personalizacao_item PRIMARY KEY (id_pedido, id_produto, id_insumo),
    CONSTRAINT fk_personalizacao_item FOREIGN KEY (id_pedido, id_produto)
        REFERENCES item_pedido (id_pedido, id_produto) ON DELETE CASCADE,
    CONSTRAINT fk_personalizacao_insumo FOREIGN KEY (id_insumo)
        REFERENCES insumo (id_insumo),
    CONSTRAINT ck_personalizacao_tipo CHECK (tipo IN ('ADICIONAR', 'REMOVER')),
    CONSTRAINT ck_personalizacao_qtd CHECK (quantidade > 0),
    CONSTRAINT ck_personalizacao_preco CHECK (preco_adicional >= 0),
    CONSTRAINT ck_personalizacao_remover_sem_custo
        CHECK (tipo = 'ADICIONAR' OR preco_adicional = 0)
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
CREATE INDEX idx_personalizacao_insumo ON personalizacao_item (id_insumo);
CREATE INDEX idx_producao_funcionario ON producao_pedido (id_funcionario);

COMMIT;
