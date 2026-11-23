--
-- PostgreSQL database dump
--

\restrict sOcTjSu3226fIjz4mHimdtSgLiiFdmegzt6ecOuqTAUV4mY48cbIRbMyFQk9nW3

-- Dumped from database version 17.11
-- Dumped by pg_dump version 17.11

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: cargo; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.cargo (
    id_cargo integer NOT NULL,
    nome_cargo character varying(80) NOT NULL,
    salario_base numeric(12,2) NOT NULL,
    CONSTRAINT ck_cargo_salario CHECK ((salario_base >= (0)::numeric))
);


ALTER TABLE public.cargo OWNER TO erpcore_user;

--
-- Name: cargo_id_cargo_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.cargo ALTER COLUMN id_cargo ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.cargo_id_cargo_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cliente; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.cliente (
    id_cliente integer NOT NULL,
    nome character varying(120) NOT NULL,
    cpf_cnpj character varying(14) NOT NULL,
    data_nascimento date,
    CONSTRAINT ck_cliente_cpf_cnpj CHECK (((cpf_cnpj)::text ~ '^([0-9]{11}|[0-9]{14})$'::text))
);


ALTER TABLE public.cliente OWNER TO erpcore_user;

--
-- Name: cliente_id_cliente_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.cliente ALTER COLUMN id_cliente ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.cliente_id_cliente_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: despesa; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.despesa (
    id_despesa integer NOT NULL,
    id_setor integer NOT NULL,
    id_funcionario integer NOT NULL,
    valor_despesa numeric(12,2) NOT NULL,
    tipo_despesa character varying(50) NOT NULL,
    status_despesa character varying(20) DEFAULT 'PENDENTE'::character varying NOT NULL,
    data_vencimento date NOT NULL,
    data_pagamento date,
    CONSTRAINT ck_despesa_pagamento CHECK ((((status_despesa)::text <> 'PAGA'::text) OR (data_pagamento IS NOT NULL))),
    CONSTRAINT ck_despesa_status CHECK (((status_despesa)::text = ANY ((ARRAY['PENDENTE'::character varying, 'PAGA'::character varying, 'CANCELADA'::character varying])::text[]))),
    CONSTRAINT ck_despesa_valor CHECK ((valor_despesa >= (0)::numeric))
);


ALTER TABLE public.despesa OWNER TO erpcore_user;

--
-- Name: despesa_id_despesa_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.despesa ALTER COLUMN id_despesa ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.despesa_id_despesa_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: endereco; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.endereco (
    id_endereco integer NOT NULL,
    id_cliente integer NOT NULL,
    cep character(8) NOT NULL,
    rua character varying(120) NOT NULL,
    numero character varying(10) NOT NULL,
    complemento character varying(80),
    bairro character varying(80) NOT NULL,
    cidade character varying(80) NOT NULL,
    uf character(2) NOT NULL,
    CONSTRAINT ck_endereco_cep CHECK ((cep ~ '^[0-9]{8}$'::text)),
    CONSTRAINT ck_endereco_uf CHECK ((uf ~ '^[A-Z]{2}$'::text))
);


ALTER TABLE public.endereco OWNER TO erpcore_user;

--
-- Name: endereco_id_endereco_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.endereco ALTER COLUMN id_endereco ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.endereco_id_endereco_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: entrega; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.entrega (
    id_entrega integer NOT NULL,
    id_pedido integer NOT NULL,
    entregador character varying(120) NOT NULL,
    custo_entrega numeric(12,2) DEFAULT 0 NOT NULL,
    taxa_cobrada_cliente numeric(12,2) DEFAULT 0 NOT NULL,
    data_hora_saida timestamp without time zone,
    CONSTRAINT ck_entrega_custo CHECK ((custo_entrega >= (0)::numeric)),
    CONSTRAINT ck_entrega_taxa CHECK ((taxa_cobrada_cliente >= (0)::numeric))
);


ALTER TABLE public.entrega OWNER TO erpcore_user;

--
-- Name: entrega_id_entrega_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.entrega ALTER COLUMN id_entrega ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.entrega_id_entrega_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: fornecedor; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.fornecedor (
    id_fornecedor integer NOT NULL,
    nome character varying(120) NOT NULL,
    cpf_cnpj character varying(14) NOT NULL,
    email character varying(150),
    CONSTRAINT ck_fornecedor_cpf_cnpj CHECK (((cpf_cnpj)::text ~ '^([0-9]{11}|[0-9]{14})$'::text))
);


ALTER TABLE public.fornecedor OWNER TO erpcore_user;

--
-- Name: fornecedor_id_fornecedor_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.fornecedor ALTER COLUMN id_fornecedor ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.fornecedor_id_fornecedor_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: funcionario; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.funcionario (
    id_funcionario integer NOT NULL,
    id_setor integer NOT NULL,
    id_cargo integer NOT NULL,
    nome character varying(120) NOT NULL,
    cpf character(11) NOT NULL,
    email character varying(150) NOT NULL,
    data_nascimento date NOT NULL,
    data_admissao date NOT NULL,
    n_dependentes smallint,
    login character varying(50) NOT NULL,
    senha_hash character varying(255) NOT NULL,
    papel_acesso character varying(30) NOT NULL,
    CONSTRAINT ck_funcionario_cpf CHECK ((cpf ~ '^[0-9]{11}$'::text)),
    CONSTRAINT ck_funcionario_deps CHECK ((n_dependentes >= 0)),
    CONSTRAINT ck_funcionario_email CHECK ((POSITION(('@'::text) IN (email)) > 1))
);


ALTER TABLE public.funcionario OWNER TO erpcore_user;

--
-- Name: funcionario_id_funcionario_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.funcionario ALTER COLUMN id_funcionario ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.funcionario_id_funcionario_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: insumo; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.insumo (
    id_insumo integer NOT NULL,
    nome character varying(120) NOT NULL,
    unidade_medida character varying(20) NOT NULL,
    quantidade_estoque numeric(12,3) DEFAULT 0 NOT NULL,
    estoque_minimo numeric(12,3) DEFAULT 0 NOT NULL,
    custo_unitario numeric(12,4) NOT NULL,
    data_validade date,
    CONSTRAINT ck_insumo_custo CHECK ((custo_unitario >= (0)::numeric)),
    CONSTRAINT ck_insumo_estoque_minimo CHECK ((estoque_minimo >= (0)::numeric))
);


ALTER TABLE public.insumo OWNER TO erpcore_user;

--
-- Name: insumo_id_insumo_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.insumo ALTER COLUMN id_insumo ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.insumo_id_insumo_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: item_pedido; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.item_pedido (
    id_pedido integer NOT NULL,
    id_produto integer NOT NULL,
    quantidade integer NOT NULL,
    preco_venda numeric(12,2) NOT NULL,
    observacao_restricao character varying(200),
    CONSTRAINT ck_item_pedido_preco CHECK ((preco_venda >= (0)::numeric)),
    CONSTRAINT ck_item_pedido_qtd CHECK ((quantidade > 0))
);


ALTER TABLE public.item_pedido OWNER TO erpcore_user;

--
-- Name: log_auditoria; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.log_auditoria (
    id_log integer NOT NULL,
    id_funcionario integer NOT NULL,
    acao_realizada character varying(200) NOT NULL,
    tabela_afetada character varying(60) NOT NULL,
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.log_auditoria OWNER TO erpcore_user;

--
-- Name: log_auditoria_id_log_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.log_auditoria ALTER COLUMN id_log ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.log_auditoria_id_log_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: movimentacao_estoque; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.movimentacao_estoque (
    id_movimentacao integer NOT NULL,
    id_insumo integer NOT NULL,
    id_fornecedor integer,
    id_pedido integer,
    id_funcionario integer,
    tipo character varying(20) NOT NULL,
    quantidade numeric(12,3) NOT NULL,
    custo_unitario numeric(12,4),
    motivo character varying(200),
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ck_mov_custo CHECK (((custo_unitario IS NULL) OR (custo_unitario >= (0)::numeric))),
    CONSTRAINT ck_mov_fornecedor CHECK ((((tipo)::text <> 'ENTRADA_COMPRA'::text) OR (id_fornecedor IS NOT NULL))),
    CONSTRAINT ck_mov_quantidade CHECK ((quantidade > (0)::numeric)),
    CONSTRAINT ck_mov_tipo CHECK (((tipo)::text = ANY ((ARRAY['ENTRADA_COMPRA'::character varying, 'AJUSTE_ENTRADA'::character varying, 'AJUSTE_SAIDA'::character varying, 'PERDA'::character varying, 'SAIDA_PRODUCAO'::character varying])::text[])))
);


ALTER TABLE public.movimentacao_estoque OWNER TO erpcore_user;

--
-- Name: movimentacao_estoque_id_movimentacao_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.movimentacao_estoque ALTER COLUMN id_movimentacao ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.movimentacao_estoque_id_movimentacao_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: pagamento; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.pagamento (
    id_pagamento integer NOT NULL,
    id_pedido integer NOT NULL,
    valor_pago numeric(12,2) NOT NULL,
    forma_pagamento character varying(20) NOT NULL,
    taxa_aplicada numeric(12,2) DEFAULT 0 NOT NULL,
    valor_liquido numeric(12,2) NOT NULL,
    data_hora_pagamento timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    tipo_pagamento character varying(30) NOT NULL,
    CONSTRAINT ck_pagamento_forma CHECK (((forma_pagamento)::text = ANY ((ARRAY['DINHEIRO'::character varying, 'PIX'::character varying, 'CARTAO_CREDITO'::character varying, 'CARTAO_DEBITO'::character varying, 'BOLETO'::character varying])::text[]))),
    CONSTRAINT ck_pagamento_liquido CHECK ((valor_liquido >= (0)::numeric)),
    CONSTRAINT ck_pagamento_taxa CHECK ((taxa_aplicada >= (0)::numeric)),
    CONSTRAINT ck_pagamento_valor CHECK ((valor_pago > (0)::numeric))
);


ALTER TABLE public.pagamento OWNER TO erpcore_user;

--
-- Name: pagamento_id_pagamento_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.pagamento ALTER COLUMN id_pagamento ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.pagamento_id_pagamento_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: pedido; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.pedido (
    id_pedido integer NOT NULL,
    id_cliente integer NOT NULL,
    id_endereco integer,
    data_hora_pedido timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    tipo_pedido character varying(30) NOT NULL,
    forma_entrega character varying(30) NOT NULL,
    descricao_pedido character varying(500),
    status character varying(30) DEFAULT 'AGUARDANDO_PAGAMENTO'::character varying NOT NULL,
    CONSTRAINT ck_pedido_status CHECK (((status)::text = ANY ((ARRAY['AGUARDANDO_PAGAMENTO'::character varying, 'EM_PRODUCAO'::character varying, 'PRONTO'::character varying, 'EM_ROTA'::character varying, 'CONCLUIDO'::character varying, 'CANCELADO'::character varying])::text[])))
);


ALTER TABLE public.pedido OWNER TO erpcore_user;

--
-- Name: pedido_id_pedido_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.pedido ALTER COLUMN id_pedido ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.pedido_id_pedido_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: producao_pedido; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.producao_pedido (
    id_pedido integer NOT NULL,
    id_funcionario integer NOT NULL,
    funcao character varying(60) NOT NULL,
    data_hora timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE public.producao_pedido OWNER TO erpcore_user;

--
-- Name: produto; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.produto (
    id_produto integer NOT NULL,
    nome character varying(120) NOT NULL,
    preco_unitario numeric(12,2) NOT NULL,
    quantidade integer DEFAULT 0 NOT NULL,
    data_validade date,
    CONSTRAINT ck_produto_preco CHECK ((preco_unitario >= (0)::numeric)),
    CONSTRAINT ck_produto_qtd CHECK ((quantidade >= 0))
);


ALTER TABLE public.produto OWNER TO erpcore_user;

--
-- Name: produto_id_produto_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.produto ALTER COLUMN id_produto ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.produto_id_produto_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: receita; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.receita (
    id_produto integer NOT NULL,
    id_insumo integer NOT NULL,
    quantidade_utilizada numeric(12,3) NOT NULL,
    CONSTRAINT ck_receita_qtd CHECK ((quantidade_utilizada > (0)::numeric))
);


ALTER TABLE public.receita OWNER TO erpcore_user;

--
-- Name: setor; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.setor (
    id_setor integer NOT NULL,
    nome_setor character varying(80) NOT NULL
);


ALTER TABLE public.setor OWNER TO erpcore_user;

--
-- Name: setor_id_setor_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.setor ALTER COLUMN id_setor ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.setor_id_setor_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: telefone_cliente; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.telefone_cliente (
    id_telefone integer NOT NULL,
    id_cliente integer NOT NULL,
    telefone character varying(11) NOT NULL,
    CONSTRAINT ck_telefone_cliente CHECK (((telefone)::text ~ '^[0-9]{10,11}$'::text))
);


ALTER TABLE public.telefone_cliente OWNER TO erpcore_user;

--
-- Name: telefone_cliente_id_telefone_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.telefone_cliente ALTER COLUMN id_telefone ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.telefone_cliente_id_telefone_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: telefone_fornecedor; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.telefone_fornecedor (
    id_telefone integer NOT NULL,
    id_fornecedor integer NOT NULL,
    telefone character varying(11) NOT NULL,
    CONSTRAINT ck_telefone_fornecedor CHECK (((telefone)::text ~ '^[0-9]{10,11}$'::text))
);


ALTER TABLE public.telefone_fornecedor OWNER TO erpcore_user;

--
-- Name: telefone_fornecedor_id_telefone_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.telefone_fornecedor ALTER COLUMN id_telefone ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.telefone_fornecedor_id_telefone_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: telefone_funcionario; Type: TABLE; Schema: public; Owner: erpcore_user
--

CREATE TABLE public.telefone_funcionario (
    id_telefone integer NOT NULL,
    id_funcionario integer NOT NULL,
    telefone character varying(11) NOT NULL,
    CONSTRAINT ck_telefone_funcionario CHECK (((telefone)::text ~ '^[0-9]{10,11}$'::text))
);


ALTER TABLE public.telefone_funcionario OWNER TO erpcore_user;

--
-- Name: telefone_funcionario_id_telefone_seq; Type: SEQUENCE; Schema: public; Owner: erpcore_user
--

ALTER TABLE public.telefone_funcionario ALTER COLUMN id_telefone ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.telefone_funcionario_id_telefone_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Data for Name: cargo; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.cargo (id_cargo, nome_cargo, salario_base) FROM stdin;
1	Confeiteira Chefe	3800.00
2	Auxiliar de Confeitaria	2200.00
3	Atendente	1900.00
4	Entregador	1800.00
5	Gerente Administrativo	4500.00
\.


--
-- Data for Name: cliente; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.cliente (id_cliente, nome, cpf_cnpj, data_nascimento) FROM stdin;
1	Ana Paula Ribeiro	32165498791	1990-04-12
2	Carlos Eduardo Menezes	45612378955	1985-08-27
3	Fernanda Lopes Barbosa	78945612319	1992-02-03
4	Juliana Prado Siqueira	14725836982	1988-10-19
5	Roberto Almeida Santos	25836914737	1979-06-30
6	Mariana Duarte Campos	36914725837	1995-12-25
7	Buffet Encanto Festas Ltda	11222333000181	\N
\.


--
-- Data for Name: despesa; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.despesa (id_despesa, id_setor, id_funcionario, valor_despesa, tipo_despesa, status_despesa, data_vencimento, data_pagamento) FROM stdin;
1	4	5	2400.00	Aluguel	PAGA	2026-11-05	2026-11-04
2	4	5	487.30	Energia elétrica	PAGA	2026-11-10	2026-11-09
3	4	5	142.80	Água e esgoto	PAGA	2026-11-12	2026-11-12
4	4	5	119.90	Internet	PENDENTE	2026-11-20	\N
5	1	1	185.00	Gás de cozinha	PAGA	2026-11-03	2026-11-03
6	1	1	350.00	Manutenção do forno	PENDENTE	2026-11-25	\N
7	3	4	210.00	Combustível das entregas	PAGA	2026-11-08	2026-11-08
8	2	3	90.00	Material de divulgação	CANCELADA	2026-11-15	\N
\.


--
-- Data for Name: endereco; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.endereco (id_endereco, id_cliente, cep, rua, numero, complemento, bairro, cidade, uf) FROM stdin;
1	1	13330010	Rua Pedro Gonçalves	120	\N	Centro	Indaiatuba	SP
2	1	13334170	Av. Presidente Vargas	850	Apto 42	Cidade Nova	Indaiatuba	SP
3	2	13338100	Rua das Acácias	45	\N	Jardim Esplanada	Indaiatuba	SP
4	3	13331330	Rua Bernardino de Campos	310	Casa 2	Vila Vitória	Indaiatuba	SP
5	4	13335220	Rua Ipê Amarelo	77	\N	Jardim Morada do Sol	Indaiatuba	SP
6	5	13330400	Rua Quinze de Novembro	598	\N	Centro	Indaiatuba	SP
7	6	13336050	Rua dos Jasmins	233	Bloco B	Jardim Pau Preto	Indaiatuba	SP
8	7	13334500	Av. Engenheiro Fábio Roberto Barnabé	1500	Sala 3	Distrito Industrial	Indaiatuba	SP
\.


--
-- Data for Name: entrega; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.entrega (id_entrega, id_pedido, entregador, custo_entrega, taxa_cobrada_cliente, data_hora_saida) FROM stdin;
1	1	Diego Martins Pereira	8.00	12.00	2026-10-21 15:30:00
2	3	Diego Martins Pereira	8.00	12.00	2026-10-26 10:45:00
3	6	Diego Martins Pereira	10.00	15.00	2026-11-16 14:20:00
4	8	Diego Martins Pereira	9.00	14.00	\N
\.


--
-- Data for Name: fornecedor; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.fornecedor (id_fornecedor, nome, cpf_cnpj, email) FROM stdin;
1	Atacadão Doce Insumos Ltda	44555666000181	vendas@atacadaodoce.com.br
2	Laticínios Vale Verde Ltda	55666777000181	pedidos@valeverde.com.br
3	Granja Ovos do Sol	66777888000181	contato@ovosdosol.com.br
4	Casa do Chocolate Distribuidora	77888999000181	comercial@casadochocolate.com.br
5	Embalagens Pacote Certo Ltda	88999000000198	atendimento@pacotecerto.com.br
6	Frutas do Campo Hortifruti	99000111000165	\N
\.


--
-- Data for Name: funcionario; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.funcionario (id_funcionario, id_setor, id_cargo, nome, cpf, email, data_nascimento, data_admissao, n_dependentes, login, senha_hash, papel_acesso) FROM stdin;
1	1	1	Marina Albuquerque Costa	12345678909	marina.costa@saboremagia.com.br	1988-03-14	2021-02-01	2	marina.costa	9c87ec40f39cb7db38fbf74f7e50be0ef053ffe39f1f635e3dc488fda5eec2aa	PRODUCAO
2	1	2	Rafael Souza Lima	23456789173	rafael.lima@saboremagia.com.br	1996-07-22	2023-05-15	0	rafael.lima	bf8e52ab8c5c158436a06e0941b32b16011342a802d9379f62d71982c22b3f78	PRODUCAO
3	2	3	Camila Ferreira Rocha	34567891228	camila.rocha@saboremagia.com.br	1999-11-05	2024-01-08	1	camila.rocha	bb2f9006ada5fc349598f3b3da4f64efbd5ab0028f3ba3a25a874b3e85e5becb	ATENDIMENTO
4	3	4	Diego Martins Pereira	45678912364	diego.pereira@saboremagia.com.br	1994-09-30	2022-08-22	3	diego.pereira	c87f4e996210b98682c5b9f4281a5f9519b997c8d9b08bc61eec9943d458ac99	ENTREGA
5	4	5	Patrícia Nogueira Alves	56789123482	patricia.alves@saboremagia.com.br	1985-01-18	2020-06-01	2	patricia.alves	c8bf88abfbe2b7c67c242031dd9a6ed4d65308d0ff3c5399d2f4c10a04dba8df	GERENTE
6	5	2	Bruno Teixeira Gomes	67891234582	bruno.gomes@saboremagia.com.br	1997-12-09	2024-03-11	0	bruno.gomes	3d81f020e4a3910e01694169b862b102de50416722a916c0c0a196edf540aad0	ESTOQUE
\.


--
-- Data for Name: insumo; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.insumo (id_insumo, nome, unidade_medida, quantidade_estoque, estoque_minimo, custo_unitario, data_validade) FROM stdin;
1	Farinha de trigo	g	14880.000	5000.000	0.0045	\N
2	Açúcar refinado	g	20740.000	5000.000	0.0038	\N
3	Chocolate ao leite	g	3200.000	3000.000	0.0420	2027-03-15
4	Chocolate meio amargo	g	3350.000	3000.000	0.0480	2027-02-10
5	Ovos	un	94.000	30.000	0.9000	2026-12-05
6	Manteiga	g	5780.000	2000.000	0.0420	2027-01-20
7	Leite integral	ml	14360.000	5000.000	0.0049	2026-12-01
8	Creme de leite	ml	2300.000	2000.000	0.0140	2026-12-20
9	Leite condensado	g	3605.000	3000.000	0.0160	2027-05-30
10	Fermento químico	g	384.000	300.000	0.0200	2027-04-01
11	Morango	g	2550.000	1000.000	0.0200	2026-11-20
12	Cacau em pó	g	310.000	500.000	0.0380	2027-06-30
13	Caixa para bolo	un	32.000	20.000	3.5000	\N
\.


--
-- Data for Name: item_pedido; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.item_pedido (id_pedido, id_produto, quantidade, preco_venda, observacao_restricao) FROM stdin;
1	1	1	89.90	\N
1	4	12	8.50	\N
2	5	6	9.00	\N
2	4	6	8.50	\N
3	2	2	120.00	\N
3	7	1	54.00	\N
4	1	1	89.90	\N
5	7	2	54.00	\N
5	5	4	9.00	\N
6	3	1	95.00	\N
7	1	2	89.90	sem nozes
7	6	1	45.00	\N
8	4	60	8.00	metade sem lactose
8	2	3	115.00	\N
9	3	1	95.00	\N
\.


--
-- Data for Name: log_auditoria; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.log_auditoria (id_log, id_funcionario, acao_realizada, tabela_afetada, data_hora) FROM stdin;
1	5	Cadastro de insumo: Morango	insumo	2026-10-15 08:20:00
2	6	Entrada de compra de farinha de trigo	movimentacao_estoque	2026-10-15 08:30:00
3	3	Pedido cancelado a pedido do cliente	pedido	2026-10-29 10:05:00
4	6	Perda registrada: ovos quebrados	movimentacao_estoque	2026-10-30 18:10:00
5	5	Alteração de preço do produto Torta de Morango	produto	2026-11-01 09:30:00
6	6	Perda registrada: morangos estragados	movimentacao_estoque	2026-11-02 17:30:00
7	5	Alteração de status de despesa para PAGA	despesa	2026-11-04 17:00:00
8	6	Ajuste de estoque: farinha de trigo (inventário)	movimentacao_estoque	2026-11-06 09:00:00
\.


--
-- Data for Name: movimentacao_estoque; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.movimentacao_estoque (id_movimentacao, id_insumo, id_fornecedor, id_pedido, id_funcionario, tipo, quantidade, custo_unitario, motivo, data_hora) FROM stdin;
1	1	1	\N	6	ENTRADA_COMPRA	20000.000	0.0045	Compra de insumos	2026-10-15 08:30:00
2	2	1	\N	6	ENTRADA_COMPRA	15000.000	0.0038	Compra de insumos	2026-10-15 08:30:00
3	10	1	\N	6	ENTRADA_COMPRA	600.000	0.0200	Compra de insumos	2026-10-15 08:40:00
4	12	4	\N	6	ENTRADA_COMPRA	1000.000	0.0380	Compra de insumos	2026-10-15 08:50:00
5	3	4	\N	6	ENTRADA_COMPRA	4000.000	0.0420	Compra de insumos	2026-10-15 09:10:00
6	4	4	\N	6	ENTRADA_COMPRA	4500.000	0.0480	Compra de insumos	2026-10-15 09:10:00
7	6	2	\N	6	ENTRADA_COMPRA	6000.000	0.0420	Compra de insumos	2026-10-15 09:40:00
8	7	2	\N	6	ENTRADA_COMPRA	12000.000	0.0049	Compra de insumos	2026-10-15 09:40:00
9	8	2	\N	6	ENTRADA_COMPRA	3000.000	0.0140	Compra de insumos	2026-10-15 09:40:00
10	9	2	\N	6	ENTRADA_COMPRA	6000.000	0.0160	Compra de insumos	2026-10-15 09:40:00
11	5	3	\N	6	ENTRADA_COMPRA	120.000	0.9000	Compra de insumos	2026-10-15 10:20:00
12	13	5	\N	6	ENTRADA_COMPRA	40.000	3.5000	Compra de insumos	2026-10-15 11:00:00
13	1	\N	1	2	SAIDA_PRODUCAO	780.000	\N	Baixa automática na produção	2026-10-20 17:00:00
14	2	\N	1	2	SAIDA_PRODUCAO	670.000	\N	Baixa automática na produção	2026-10-20 17:00:00
15	3	\N	1	2	SAIDA_PRODUCAO	200.000	\N	Baixa automática na produção	2026-10-20 17:00:00
16	5	\N	1	2	SAIDA_PRODUCAO	16.000	\N	Baixa automática na produção	2026-10-20 17:00:00
17	6	\N	1	2	SAIDA_PRODUCAO	450.000	\N	Baixa automática na produção	2026-10-20 17:00:00
18	7	\N	1	2	SAIDA_PRODUCAO	560.000	\N	Baixa automática na produção	2026-10-20 17:00:00
19	10	\N	1	2	SAIDA_PRODUCAO	39.000	\N	Baixa automática na produção	2026-10-20 17:00:00
20	13	\N	1	2	SAIDA_PRODUCAO	1.000	\N	Baixa automática na produção	2026-10-20 17:00:00
21	1	\N	2	2	SAIDA_PRODUCAO	360.000	\N	Baixa automática na produção	2026-10-22 17:00:00
22	2	\N	2	2	SAIDA_PRODUCAO	450.000	\N	Baixa automática na produção	2026-10-22 17:00:00
23	4	\N	2	2	SAIDA_PRODUCAO	240.000	\N	Baixa automática na produção	2026-10-22 17:00:00
24	5	\N	2	2	SAIDA_PRODUCAO	12.000	\N	Baixa automática na produção	2026-10-22 17:00:00
25	6	\N	2	2	SAIDA_PRODUCAO	330.000	\N	Baixa automática na produção	2026-10-22 17:00:00
26	7	\N	2	2	SAIDA_PRODUCAO	180.000	\N	Baixa automática na produção	2026-10-22 17:00:00
27	10	\N	2	2	SAIDA_PRODUCAO	12.000	\N	Baixa automática na produção	2026-10-22 17:00:00
28	11	6	\N	6	ENTRADA_COMPRA	1500.000	0.0200	Compra de insumos	2026-10-24 08:15:00
29	4	\N	3	2	SAIDA_PRODUCAO	250.000	\N	Baixa automática na produção	2026-10-25 17:00:00
30	6	\N	3	2	SAIDA_PRODUCAO	100.000	\N	Baixa automática na produção	2026-10-25 17:00:00
31	8	\N	3	2	SAIDA_PRODUCAO	100.000	\N	Baixa automática na produção	2026-10-25 17:00:00
32	9	\N	3	2	SAIDA_PRODUCAO	1600.000	\N	Baixa automática na produção	2026-10-25 17:00:00
33	12	\N	3	2	SAIDA_PRODUCAO	270.000	\N	Baixa automática na produção	2026-10-25 17:00:00
34	13	\N	3	2	SAIDA_PRODUCAO	1.000	\N	Baixa automática na produção	2026-10-25 17:00:00
35	1	\N	4	1	PERDA	300.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
36	2	\N	4	1	PERDA	250.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
37	3	\N	4	1	PERDA	200.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
38	5	\N	4	1	PERDA	4.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
39	6	\N	4	1	PERDA	150.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
40	7	\N	4	1	PERDA	200.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
41	10	\N	4	1	PERDA	15.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
42	13	\N	4	1	PERDA	1.000	\N	Perda por cancelamento após produção	2026-10-28 17:00:00
43	5	\N	\N	6	PERDA	6.000	\N	Ovos quebrados no transporte	2026-10-30 18:10:00
44	11	\N	\N	6	PERDA	250.000	\N	Morangos estragados	2026-11-02 17:30:00
45	5	3	\N	6	ENTRADA_COMPRA	90.000	0.9200	Compra de insumos	2026-11-03 08:20:00
46	7	2	\N	6	ENTRADA_COMPRA	6000.000	0.0052	Compra de insumos	2026-11-03 08:50:00
47	1	\N	5	2	SAIDA_PRODUCAO	80.000	\N	Baixa automática na produção	2026-11-05 17:00:00
48	2	\N	5	2	SAIDA_PRODUCAO	160.000	\N	Baixa automática na produção	2026-11-05 17:00:00
49	4	\N	5	2	SAIDA_PRODUCAO	660.000	\N	Baixa automática na produção	2026-11-05 17:00:00
50	5	\N	5	2	SAIDA_PRODUCAO	4.000	\N	Baixa automática na produção	2026-11-05 17:00:00
51	6	\N	5	2	SAIDA_PRODUCAO	120.000	\N	Baixa automática na produção	2026-11-05 17:00:00
52	8	\N	5	2	SAIDA_PRODUCAO	200.000	\N	Baixa automática na produção	2026-11-05 17:00:00
53	12	\N	5	2	SAIDA_PRODUCAO	60.000	\N	Baixa automática na produção	2026-11-05 17:00:00
54	13	\N	5	2	SAIDA_PRODUCAO	2.000	\N	Baixa automática na produção	2026-11-05 17:00:00
55	1	\N	\N	6	AJUSTE_SAIDA	350.000	\N	Ajuste de inventário: contagem menor que o sistema	2026-11-06 09:00:00
56	2	\N	\N	6	AJUSTE_ENTRADA	120.000	\N	Ajuste de inventário: contagem maior que o sistema	2026-11-06 09:05:00
57	11	6	\N	6	ENTRADA_COMPRA	1800.000	0.0210	Compra de insumos	2026-11-08 09:00:00
58	2	1	\N	6	ENTRADA_COMPRA	10000.000	0.0040	Compra de insumos	2026-11-08 09:15:00
59	1	\N	6	2	SAIDA_PRODUCAO	250.000	\N	Baixa automática na produção	2026-11-09 17:00:00
60	2	\N	6	2	SAIDA_PRODUCAO	150.000	\N	Baixa automática na produção	2026-11-09 17:00:00
61	5	\N	6	2	SAIDA_PRODUCAO	2.000	\N	Baixa automática na produção	2026-11-09 17:00:00
62	6	\N	6	2	SAIDA_PRODUCAO	120.000	\N	Baixa automática na produção	2026-11-09 17:00:00
63	8	\N	6	2	SAIDA_PRODUCAO	400.000	\N	Baixa automática na produção	2026-11-09 17:00:00
64	11	\N	6	2	SAIDA_PRODUCAO	500.000	\N	Baixa automática na produção	2026-11-09 17:00:00
65	13	\N	6	2	SAIDA_PRODUCAO	1.000	\N	Baixa automática na produção	2026-11-09 17:00:00
66	1	\N	7	2	SAIDA_PRODUCAO	600.000	\N	Baixa automática na produção	2026-11-10 17:00:00
67	2	\N	7	2	SAIDA_PRODUCAO	600.000	\N	Baixa automática na produção	2026-11-10 17:00:00
68	3	\N	7	2	SAIDA_PRODUCAO	400.000	\N	Baixa automática na produção	2026-11-10 17:00:00
69	5	\N	7	2	SAIDA_PRODUCAO	12.000	\N	Baixa automática na produção	2026-11-10 17:00:00
70	6	\N	7	2	SAIDA_PRODUCAO	300.000	\N	Baixa automática na produção	2026-11-10 17:00:00
71	7	\N	7	2	SAIDA_PRODUCAO	900.000	\N	Baixa automática na produção	2026-11-10 17:00:00
72	9	\N	7	2	SAIDA_PRODUCAO	395.000	\N	Baixa automática na produção	2026-11-10 17:00:00
73	10	\N	7	2	SAIDA_PRODUCAO	30.000	\N	Baixa automática na produção	2026-11-10 17:00:00
74	13	\N	7	2	SAIDA_PRODUCAO	2.000	\N	Baixa automática na produção	2026-11-10 17:00:00
75	6	2	\N	6	ENTRADA_COMPRA	3000.000	0.0440	Compra de insumos	2026-11-11 08:40:00
76	9	2	\N	6	ENTRADA_COMPRA	2000.000	0.0165	Compra de insumos	2026-11-11 08:40:00
77	1	\N	8	2	SAIDA_PRODUCAO	2400.000	\N	Baixa automática na produção	2026-11-13 07:30:00
78	2	\N	8	2	SAIDA_PRODUCAO	2100.000	\N	Baixa automática na produção	2026-11-13 07:30:00
79	5	\N	8	2	SAIDA_PRODUCAO	60.000	\N	Baixa automática na produção	2026-11-13 07:30:00
80	6	\N	8	2	SAIDA_PRODUCAO	1650.000	\N	Baixa automática na produção	2026-11-13 07:30:00
81	7	\N	8	2	SAIDA_PRODUCAO	1800.000	\N	Baixa automática na produção	2026-11-13 07:30:00
82	9	\N	8	2	SAIDA_PRODUCAO	2400.000	\N	Baixa automática na produção	2026-11-13 07:30:00
83	10	\N	8	2	SAIDA_PRODUCAO	120.000	\N	Baixa automática na produção	2026-11-13 07:30:00
84	12	\N	8	2	SAIDA_PRODUCAO	360.000	\N	Baixa automática na produção	2026-11-13 07:30:00
\.


--
-- Data for Name: pagamento; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.pagamento (id_pagamento, id_pedido, valor_pago, forma_pagamento, taxa_aplicada, valor_liquido, data_hora_pagamento, tipo_pagamento) FROM stdin;
1	1	203.90	PIX	0.00	203.90	2026-10-20 10:40:00	INTEGRAL
2	2	105.00	DINHEIRO	0.00	105.00	2026-10-22 14:45:00	INTEGRAL
3	3	153.00	PIX	0.00	153.00	2026-10-25 09:20:00	SINAL
4	3	153.00	CARTAO_CREDITO	5.36	147.64	2026-10-26 10:30:00	QUITACAO
5	4	44.95	PIX	0.00	44.95	2026-10-28 13:40:00	SINAL
6	5	144.00	CARTAO_DEBITO	2.16	141.84	2026-11-05 11:00:00	INTEGRAL
7	6	110.00	CARTAO_CREDITO	3.85	106.15	2026-11-09 16:35:00	INTEGRAL
8	7	112.40	PIX	0.00	112.40	2026-11-10 11:10:00	SINAL
9	8	419.50	BOLETO	4.20	415.30	2026-11-12 09:00:00	SINAL
10	7	112.40	PIX	0.00	112.40	2026-11-14 16:50:00	QUITACAO
\.


--
-- Data for Name: pedido; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.pedido (id_pedido, id_cliente, id_endereco, data_hora_pedido, tipo_pedido, forma_entrega, descricao_pedido, status) FROM stdin;
1	1	1	2026-10-20 10:15:00	ENCOMENDA	ENTREGA	Bolo de aniversário com a frase "Parabéns Ana"	CONCLUIDO
2	2	\N	2026-10-22 14:40:00	PRONTA_ENTREGA	RETIRADA	\N	CONCLUIDO
3	3	4	2026-10-25 09:05:00	ENCOMENDA	ENTREGA	Cento de brigadeiro para festa infantil	CONCLUIDO
4	2	3	2026-10-28 13:25:00	ENCOMENDA	ENTREGA	Cancelado pelo cliente após a produção	CANCELADO
5	1	\N	2026-11-05 10:50:00	PRONTA_ENTREGA	RETIRADA	\N	CONCLUIDO
6	4	5	2026-11-09 16:20:00	ENCOMENDA	ENTREGA	Torta para reunião de família	EM_ROTA
7	5	\N	2026-11-10 11:00:00	ENCOMENDA	RETIRADA	Retirada no balcão às 17h	PRONTO
8	7	8	2026-11-12 08:30:00	ENCOMENDA	ENTREGA	Evento corporativo dia 19/11	EM_PRODUCAO
9	6	\N	2026-11-14 15:10:00	ENCOMENDA	RETIRADA	\N	AGUARDANDO_PAGAMENTO
\.


--
-- Data for Name: producao_pedido; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.producao_pedido (id_pedido, id_funcionario, funcao, data_hora) FROM stdin;
1	1	Confeiteira	2026-10-20 17:00:00
1	2	Auxiliar de produção	2026-10-20 17:00:00
2	1	Confeiteira	2026-10-22 17:00:00
2	2	Auxiliar de produção	2026-10-22 17:00:00
3	1	Confeiteira	2026-10-25 17:00:00
3	2	Auxiliar de produção	2026-10-25 17:00:00
4	1	Confeiteira	2026-10-28 17:00:00
4	2	Auxiliar de produção	2026-10-28 17:00:00
5	1	Confeiteira	2026-11-05 17:00:00
5	2	Auxiliar de produção	2026-11-05 17:00:00
6	1	Confeiteira	2026-11-09 17:00:00
6	2	Auxiliar de produção	2026-11-09 17:00:00
7	1	Confeiteira	2026-11-10 17:00:00
7	2	Auxiliar de produção	2026-11-10 17:00:00
8	1	Confeiteira	2026-11-13 07:30:00
8	2	Auxiliar de produção	2026-11-13 07:30:00
\.


--
-- Data for Name: produto; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.produto (id_produto, nome, preco_unitario, quantidade, data_validade) FROM stdin;
1	Bolo de Chocolate 1kg	89.90	0	\N
2	Brigadeiro Gourmet (cento)	120.00	0	\N
3	Torta de Morango	95.00	0	\N
4	Cupcake de Baunilha	8.50	0	\N
5	Brownie	9.00	0	\N
6	Pudim de Leite Condensado	45.00	0	\N
7	Caixa de Trufas (12 un)	54.00	0	\N
\.


--
-- Data for Name: receita; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.receita (id_produto, id_insumo, quantidade_utilizada) FROM stdin;
1	1	300.000
1	2	250.000
1	5	4.000
1	3	200.000
1	6	150.000
1	7	200.000
1	10	15.000
1	13	1.000
2	9	800.000
2	12	120.000
2	6	50.000
3	1	250.000
3	2	150.000
3	6	120.000
3	8	400.000
3	11	500.000
3	5	2.000
3	13	1.000
4	1	40.000
4	2	35.000
4	5	1.000
4	6	25.000
4	7	30.000
4	10	2.000
5	4	40.000
5	6	30.000
5	2	40.000
5	5	1.000
5	1	20.000
6	9	395.000
6	7	500.000
6	5	4.000
6	2	100.000
7	4	250.000
7	8	100.000
7	12	30.000
7	13	1.000
\.


--
-- Data for Name: setor; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.setor (id_setor, nome_setor) FROM stdin;
1	Produção
2	Atendimento
3	Entrega
4	Administrativo
5	Estoque
\.


--
-- Data for Name: telefone_cliente; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.telefone_cliente (id_telefone, id_cliente, telefone) FROM stdin;
1	1	19991234567
2	1	1938751234
3	2	19998765432
4	3	19997412589
5	4	19996325874
6	5	19995147852
7	6	19994785213
8	7	1938859900
9	7	19993001122
\.


--
-- Data for Name: telefone_fornecedor; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.telefone_fornecedor (id_telefone, id_fornecedor, telefone) FROM stdin;
1	1	19991234001
2	2	19991234002
3	3	19991234003
4	4	19991234004
5	5	19991234005
6	6	19991234006
\.


--
-- Data for Name: telefone_funcionario; Type: TABLE DATA; Schema: public; Owner: erpcore_user
--

COPY public.telefone_funcionario (id_telefone, id_funcionario, telefone) FROM stdin;
1	1	19981110001
2	2	19981110002
3	3	19981110003
4	4	19981110004
5	5	19981110005
6	5	1938870001
7	6	19981110006
\.


--
-- Name: cargo_id_cargo_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.cargo_id_cargo_seq', 6, true);


--
-- Name: cliente_id_cliente_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.cliente_id_cliente_seq', 8, true);


--
-- Name: despesa_id_despesa_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.despesa_id_despesa_seq', 8, true);


--
-- Name: endereco_id_endereco_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.endereco_id_endereco_seq', 8, true);


--
-- Name: entrega_id_entrega_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.entrega_id_entrega_seq', 6, true);


--
-- Name: fornecedor_id_fornecedor_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.fornecedor_id_fornecedor_seq', 9, true);


--
-- Name: funcionario_id_funcionario_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.funcionario_id_funcionario_seq', 8, true);


--
-- Name: insumo_id_insumo_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.insumo_id_insumo_seq', 14, true);


--
-- Name: log_auditoria_id_log_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.log_auditoria_id_log_seq', 8, true);


--
-- Name: movimentacao_estoque_id_movimentacao_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.movimentacao_estoque_id_movimentacao_seq', 88, true);


--
-- Name: pagamento_id_pagamento_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.pagamento_id_pagamento_seq', 11, true);


--
-- Name: pedido_id_pedido_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.pedido_id_pedido_seq', 11, true);


--
-- Name: produto_id_produto_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.produto_id_produto_seq', 7, true);


--
-- Name: setor_id_setor_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.setor_id_setor_seq', 6, true);


--
-- Name: telefone_cliente_id_telefone_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.telefone_cliente_id_telefone_seq', 9, true);


--
-- Name: telefone_fornecedor_id_telefone_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.telefone_fornecedor_id_telefone_seq', 7, true);


--
-- Name: telefone_funcionario_id_telefone_seq; Type: SEQUENCE SET; Schema: public; Owner: erpcore_user
--

SELECT pg_catalog.setval('public.telefone_funcionario_id_telefone_seq', 7, true);


--
-- Name: cargo pk_cargo; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.cargo
    ADD CONSTRAINT pk_cargo PRIMARY KEY (id_cargo);


--
-- Name: cliente pk_cliente; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.cliente
    ADD CONSTRAINT pk_cliente PRIMARY KEY (id_cliente);


--
-- Name: despesa pk_despesa; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.despesa
    ADD CONSTRAINT pk_despesa PRIMARY KEY (id_despesa);


--
-- Name: endereco pk_endereco; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.endereco
    ADD CONSTRAINT pk_endereco PRIMARY KEY (id_endereco);


--
-- Name: entrega pk_entrega; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.entrega
    ADD CONSTRAINT pk_entrega PRIMARY KEY (id_entrega);


--
-- Name: fornecedor pk_fornecedor; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.fornecedor
    ADD CONSTRAINT pk_fornecedor PRIMARY KEY (id_fornecedor);


--
-- Name: funcionario pk_funcionario; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.funcionario
    ADD CONSTRAINT pk_funcionario PRIMARY KEY (id_funcionario);


--
-- Name: insumo pk_insumo; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.insumo
    ADD CONSTRAINT pk_insumo PRIMARY KEY (id_insumo);


--
-- Name: item_pedido pk_item_pedido; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.item_pedido
    ADD CONSTRAINT pk_item_pedido PRIMARY KEY (id_pedido, id_produto);


--
-- Name: log_auditoria pk_log_auditoria; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.log_auditoria
    ADD CONSTRAINT pk_log_auditoria PRIMARY KEY (id_log);


--
-- Name: movimentacao_estoque pk_movimentacao; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.movimentacao_estoque
    ADD CONSTRAINT pk_movimentacao PRIMARY KEY (id_movimentacao);


--
-- Name: pagamento pk_pagamento; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.pagamento
    ADD CONSTRAINT pk_pagamento PRIMARY KEY (id_pagamento);


--
-- Name: pedido pk_pedido; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.pedido
    ADD CONSTRAINT pk_pedido PRIMARY KEY (id_pedido);


--
-- Name: producao_pedido pk_producao_pedido; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.producao_pedido
    ADD CONSTRAINT pk_producao_pedido PRIMARY KEY (id_pedido, id_funcionario, funcao);


--
-- Name: produto pk_produto; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.produto
    ADD CONSTRAINT pk_produto PRIMARY KEY (id_produto);


--
-- Name: receita pk_receita; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.receita
    ADD CONSTRAINT pk_receita PRIMARY KEY (id_produto, id_insumo);


--
-- Name: setor pk_setor; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.setor
    ADD CONSTRAINT pk_setor PRIMARY KEY (id_setor);


--
-- Name: telefone_cliente pk_telefone_cliente; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_cliente
    ADD CONSTRAINT pk_telefone_cliente PRIMARY KEY (id_telefone);


--
-- Name: telefone_fornecedor pk_telefone_fornecedor; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_fornecedor
    ADD CONSTRAINT pk_telefone_fornecedor PRIMARY KEY (id_telefone);


--
-- Name: telefone_funcionario pk_telefone_funcionario; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_funcionario
    ADD CONSTRAINT pk_telefone_funcionario PRIMARY KEY (id_telefone);


--
-- Name: cargo uq_cargo_nome; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.cargo
    ADD CONSTRAINT uq_cargo_nome UNIQUE (nome_cargo);


--
-- Name: cliente uq_cliente_cpf_cnpj; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.cliente
    ADD CONSTRAINT uq_cliente_cpf_cnpj UNIQUE (cpf_cnpj);


--
-- Name: entrega uq_entrega_pedido; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.entrega
    ADD CONSTRAINT uq_entrega_pedido UNIQUE (id_pedido);


--
-- Name: fornecedor uq_fornecedor_cpf_cnpj; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.fornecedor
    ADD CONSTRAINT uq_fornecedor_cpf_cnpj UNIQUE (cpf_cnpj);


--
-- Name: funcionario uq_funcionario_cpf; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.funcionario
    ADD CONSTRAINT uq_funcionario_cpf UNIQUE (cpf);


--
-- Name: funcionario uq_funcionario_email; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.funcionario
    ADD CONSTRAINT uq_funcionario_email UNIQUE (email);


--
-- Name: funcionario uq_funcionario_login; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.funcionario
    ADD CONSTRAINT uq_funcionario_login UNIQUE (login);


--
-- Name: setor uq_setor_nome; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.setor
    ADD CONSTRAINT uq_setor_nome UNIQUE (nome_setor);


--
-- Name: telefone_cliente uq_telefone_cliente; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_cliente
    ADD CONSTRAINT uq_telefone_cliente UNIQUE (id_cliente, telefone);


--
-- Name: telefone_fornecedor uq_telefone_fornecedor; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_fornecedor
    ADD CONSTRAINT uq_telefone_fornecedor UNIQUE (id_fornecedor, telefone);


--
-- Name: telefone_funcionario uq_telefone_funcionario; Type: CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_funcionario
    ADD CONSTRAINT uq_telefone_funcionario UNIQUE (id_funcionario, telefone);


--
-- Name: idx_despesa_funcionario; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_despesa_funcionario ON public.despesa USING btree (id_funcionario);


--
-- Name: idx_despesa_setor; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_despesa_setor ON public.despesa USING btree (id_setor);


--
-- Name: idx_endereco_cliente; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_endereco_cliente ON public.endereco USING btree (id_cliente);


--
-- Name: idx_funcionario_cargo; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_funcionario_cargo ON public.funcionario USING btree (id_cargo);


--
-- Name: idx_funcionario_setor; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_funcionario_setor ON public.funcionario USING btree (id_setor);


--
-- Name: idx_item_pedido_produto; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_item_pedido_produto ON public.item_pedido USING btree (id_produto);


--
-- Name: idx_log_funcionario; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_log_funcionario ON public.log_auditoria USING btree (id_funcionario);


--
-- Name: idx_mov_fornecedor; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_mov_fornecedor ON public.movimentacao_estoque USING btree (id_fornecedor);


--
-- Name: idx_mov_funcionario; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_mov_funcionario ON public.movimentacao_estoque USING btree (id_funcionario);


--
-- Name: idx_mov_insumo; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_mov_insumo ON public.movimentacao_estoque USING btree (id_insumo);


--
-- Name: idx_mov_pedido; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_mov_pedido ON public.movimentacao_estoque USING btree (id_pedido);


--
-- Name: idx_pagamento_pedido; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_pagamento_pedido ON public.pagamento USING btree (id_pedido);


--
-- Name: idx_pedido_cliente; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_pedido_cliente ON public.pedido USING btree (id_cliente);


--
-- Name: idx_pedido_endereco; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_pedido_endereco ON public.pedido USING btree (id_endereco);


--
-- Name: idx_producao_funcionario; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_producao_funcionario ON public.producao_pedido USING btree (id_funcionario);


--
-- Name: idx_receita_insumo; Type: INDEX; Schema: public; Owner: erpcore_user
--

CREATE INDEX idx_receita_insumo ON public.receita USING btree (id_insumo);


--
-- Name: despesa fk_despesa_funcionario; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.despesa
    ADD CONSTRAINT fk_despesa_funcionario FOREIGN KEY (id_funcionario) REFERENCES public.funcionario(id_funcionario);


--
-- Name: despesa fk_despesa_setor; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.despesa
    ADD CONSTRAINT fk_despesa_setor FOREIGN KEY (id_setor) REFERENCES public.setor(id_setor);


--
-- Name: endereco fk_endereco_cliente; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.endereco
    ADD CONSTRAINT fk_endereco_cliente FOREIGN KEY (id_cliente) REFERENCES public.cliente(id_cliente) ON DELETE CASCADE;


--
-- Name: entrega fk_entrega_pedido; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.entrega
    ADD CONSTRAINT fk_entrega_pedido FOREIGN KEY (id_pedido) REFERENCES public.pedido(id_pedido);


--
-- Name: funcionario fk_funcionario_cargo; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.funcionario
    ADD CONSTRAINT fk_funcionario_cargo FOREIGN KEY (id_cargo) REFERENCES public.cargo(id_cargo);


--
-- Name: funcionario fk_funcionario_setor; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.funcionario
    ADD CONSTRAINT fk_funcionario_setor FOREIGN KEY (id_setor) REFERENCES public.setor(id_setor);


--
-- Name: item_pedido fk_item_pedido_pedido; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.item_pedido
    ADD CONSTRAINT fk_item_pedido_pedido FOREIGN KEY (id_pedido) REFERENCES public.pedido(id_pedido) ON DELETE CASCADE;


--
-- Name: item_pedido fk_item_pedido_produto; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.item_pedido
    ADD CONSTRAINT fk_item_pedido_produto FOREIGN KEY (id_produto) REFERENCES public.produto(id_produto);


--
-- Name: log_auditoria fk_log_funcionario; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.log_auditoria
    ADD CONSTRAINT fk_log_funcionario FOREIGN KEY (id_funcionario) REFERENCES public.funcionario(id_funcionario);


--
-- Name: movimentacao_estoque fk_mov_fornecedor; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.movimentacao_estoque
    ADD CONSTRAINT fk_mov_fornecedor FOREIGN KEY (id_fornecedor) REFERENCES public.fornecedor(id_fornecedor);


--
-- Name: movimentacao_estoque fk_mov_funcionario; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.movimentacao_estoque
    ADD CONSTRAINT fk_mov_funcionario FOREIGN KEY (id_funcionario) REFERENCES public.funcionario(id_funcionario);


--
-- Name: movimentacao_estoque fk_mov_insumo; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.movimentacao_estoque
    ADD CONSTRAINT fk_mov_insumo FOREIGN KEY (id_insumo) REFERENCES public.insumo(id_insumo);


--
-- Name: movimentacao_estoque fk_mov_pedido; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.movimentacao_estoque
    ADD CONSTRAINT fk_mov_pedido FOREIGN KEY (id_pedido) REFERENCES public.pedido(id_pedido);


--
-- Name: pagamento fk_pagamento_pedido; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.pagamento
    ADD CONSTRAINT fk_pagamento_pedido FOREIGN KEY (id_pedido) REFERENCES public.pedido(id_pedido);


--
-- Name: pedido fk_pedido_cliente; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.pedido
    ADD CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente) REFERENCES public.cliente(id_cliente);


--
-- Name: pedido fk_pedido_endereco; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.pedido
    ADD CONSTRAINT fk_pedido_endereco FOREIGN KEY (id_endereco) REFERENCES public.endereco(id_endereco);


--
-- Name: producao_pedido fk_producao_funcionario; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.producao_pedido
    ADD CONSTRAINT fk_producao_funcionario FOREIGN KEY (id_funcionario) REFERENCES public.funcionario(id_funcionario);


--
-- Name: producao_pedido fk_producao_pedido; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.producao_pedido
    ADD CONSTRAINT fk_producao_pedido FOREIGN KEY (id_pedido) REFERENCES public.pedido(id_pedido) ON DELETE CASCADE;


--
-- Name: receita fk_receita_insumo; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.receita
    ADD CONSTRAINT fk_receita_insumo FOREIGN KEY (id_insumo) REFERENCES public.insumo(id_insumo);


--
-- Name: receita fk_receita_produto; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.receita
    ADD CONSTRAINT fk_receita_produto FOREIGN KEY (id_produto) REFERENCES public.produto(id_produto) ON DELETE CASCADE;


--
-- Name: telefone_cliente fk_telefone_cliente; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_cliente
    ADD CONSTRAINT fk_telefone_cliente FOREIGN KEY (id_cliente) REFERENCES public.cliente(id_cliente) ON DELETE CASCADE;


--
-- Name: telefone_fornecedor fk_telefone_fornecedor; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_fornecedor
    ADD CONSTRAINT fk_telefone_fornecedor FOREIGN KEY (id_fornecedor) REFERENCES public.fornecedor(id_fornecedor) ON DELETE CASCADE;


--
-- Name: telefone_funcionario fk_telefone_funcionario; Type: FK CONSTRAINT; Schema: public; Owner: erpcore_user
--

ALTER TABLE ONLY public.telefone_funcionario
    ADD CONSTRAINT fk_telefone_funcionario FOREIGN KEY (id_funcionario) REFERENCES public.funcionario(id_funcionario) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict sOcTjSu3226fIjz4mHimdtSgLiiFdmegzt6ecOuqTAUV4mY48cbIRbMyFQk9nW3

