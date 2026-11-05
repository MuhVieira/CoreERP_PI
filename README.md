# CoreERP — PI de Banco de Dados I

Repositório da disciplina de **Banco de Dados I** referente ao **Projeto Interdisciplinar (PI)** do 3º semestre de Análise e Desenvolvimento de Sistemas da **FATEC Indaiatuba "Dr. Archimedes Lammoglia"**.

> Em BD I o PI vai **do MER ao banco físico**, em duas entregas: **E1 · Parcial** (modelagem) e **E2 · Final** (banco funcionando, dados, consultas e relatório). O PI não entra direto na média, mas os erros de modelagem dele aparecem nas provas P1 e P2.
>
> 👉 Para acompanhar o que falta entregar, veja o **[CHECKLIST.md](CHECKLIST.md)**.

---

## Sobre o projeto

O **CoreERP** é uma plataforma de gestão empresarial (ERP desktop de retaguarda) para pequenos comércios do ramo alimentício que vendem ao consumidor final. Roda **localmente**, na rede do próprio comércio, sem hospedagem externa.

**Empresa real (cliente piloto):** Sabor e Magia — confeitaria em que hoje os pedidos chegam por WhatsApp e são anotados em caderno, o estoque é controlado "de cabeça" e o cardápio é distribuído em PDF.

**SGBD:** **PostgreSQL**, banco `sabor_magia`, o mesmo que a aplicação Java já usa (`jdbc:postgresql://localhost:5432/sabor_magia` no `persistence.xml` das branches de código).

> ℹ️ O guia do professor cita MySQL (DDL, dump pelo MySQL Workbench). O grupo decidiu usar **PostgreSQL** para que o banco do PI de BD I seja o mesmo da aplicação. Onde o guia fala em MySQL, este repositório usa o equivalente no PostgreSQL (`psql`, pgAdmin e `pg_dump`).

---

## Equipe

| Integrante |
|------------|
| Lucas Neves Fregnani |
| Gustavo Dias Medeiros |
| Murilo Rezende Vieira |
| Jefferson Melo Lima |
| Guilherme Souza de Carvalho |
| Thiago Vaz Pinto |

- **Professor de BD I:** Prof. Marlon Palata Fanger Rodrigues
- **Orientador do PI:** Prof. Sergio Furgeri

---

## Estrutura do repositório

```
CoreERP_PI/
├── README.md                       ← você está aqui
├── CHECKLIST.md                    ← checklist das entregas E1 e E2
├── guia/
│   └── PI_Guia_Completo_Entrega_BD1.docx.pdf   ← guia oficial do professor
├── modelagem/                      ← arquivos de trabalho, ainda em elaboração
│   ├── 01-conceitual/
│   │   └── Conceitual_ERPCore.brM3     ← MER conceitual (brModelo 3)
│   ├── 02-logico/
│   │   ├── Logico_ERPCore.brM3         ← modelo lógico relacional (brModelo 3)
│   │   └── Logico_ERPCore.png          ← imagem do modelo lógico
│   └── 03-fisico/                  ← scripts SQL do PostgreSQL (DDL, DML e consultas)
└── entregas/                       ← TUDO o que vai para o professor, uma pasta por entrega
    ├── E1/                         ← E1 · Parcial · MER, documentação e .brM3
    └── E2/                         ← E2 · Final · relatório, .sql completo e dump
```

O que ainda está sendo feito fica em `modelagem/`. Quando a versão de uma entrega fica pronta, os arquivos com o nome pedido pelo guia vão para `entregas/E1/` ou `entregas/E2/`, que é a única pasta a enviar no Teams.

### Arquivos pedidos pelo guia

| Entrega | Arquivo | Conteúdo |
|---------|---------|----------|
| E1 | `E1_Grupo02_MER.pdf` | MER exportado do brModelo |
| E1 | `E1_Grupo02_Documentacao.pdf` | Identificação do PI + dicionário de dados + modelo lógico + normalização |
| E1 | `Conceitual_ERPCore.brM3` | Arquivo do brModelo |
| E2 | `E2_Grupo02_Final.pdf` | Relatório final (contexto, decisões de modelagem, dificuldades e soluções) |
| E2 | `E2_Grupo02_BD.sql` | DDL + DML + consultas num único arquivo |
| E2 | `E2_Grupo02_dump.sql` | Banco completo exportado com `pg_dump` (no guia: dump do MySQL Workbench) |

---

## Modelo lógico (versão atual)

![Modelo lógico do CoreERP](modelagem/02-logico/Logico_ERPCore.png)

| Tabela | Chave primária | Chaves estrangeiras | Descrição |
|--------|----------------|---------------------|-----------|
| `Cliente` | `id_cliente` | `fk_id_endereco` | Nome, CPF/CNPJ e data de nascimento. |
| `Telefone` | `telefone_PK` | `fk_id_cliente` | Telefones do cliente (atributo multivalorado). |
| `Endereco` | `id_endereco` | `fk_id_cliente` | CEP, bairro, rua, número e complemento. |
| `Pedido` | `id_pedido` | `fk_id_cliente`, `fk_id_endereço` | Data/hora, valor total, status e forma de pagamento. |
| `Item_Pedido_Contem` | `fk_Pedido_id_pedido` + `fk_Produto_id_produto` | Pedido, Produto | Itens do pedido (N:N): quantidade, preço de venda e subtotal. |
| `Produto` | `id_produto` | — | Nome, preço unitário, quantidade e validade. |
| `Receita_Contem` | `fk_Insumo_id_insumo` + `fk_Produto_id_produto` | Insumo, Produto | Ficha técnica (N:N): quanto de cada insumo vai em cada produto. |
| `Insumo` | `id_insumo` | — | Unidade de medida, estoque, custo unitário e validade. |
| `Producao_Pedido_Realiza` | `fk_Pedido_id_pedido` + `fk_Funcionario_id_funcionario` | Pedido, Funcionario | Quem produziu o pedido (N:N), em qual função e quando. |
| `Funcionario` | `id_funcionario` | `fk_id_setor`, `fk_id_cargo` | Dados pessoais, admissão e número de dependentes. |
| `telefone` | `telefone_PK` | `fk_id_funcionario` | Telefones do funcionário (atributo multivalorado). |
| `Cargo` | `id_cargo` | — | Nome do cargo e salário base. |
| `Setor` | `id_setor` | `fk_Funcionario_id_funcionario` | Setores da empresa. |
| `Despesas` | `id_despesa` | `fk_id_setor`, `fk_id_funcionario` | Valor, tipo, status, vencimento e pagamento. |

Os ajustes que o modelo ainda precisa para atender ao guia (tipos, atributos derivados, FKs) estão no [CHECKLIST.md](CHECKLIST.md#3-modelo-lógico-relacional).

---

## Como abrir os arquivos

| Extensão | Ferramenta |
|----------|------------|
| `.brM3` | [brModelo 3](https://github.com/chcandido/brModelo) (requer Java) |
| `.sql` | [PostgreSQL](https://www.postgresql.org/download/) (`psql`) + [pgAdmin](https://www.pgadmin.org) ou [DBeaver](https://dbeaver.io) |
| `.pdf` / `.png` | Qualquer leitor de PDF / visualizador de imagens |

---

## Prazos

| Marco | Quando | Conteúdo |
|-------|--------|----------|
| E1 · Parcial | Semana 10 · 09/10 | MER conceitual + dicionário de dados + modelo lógico relacional + normalização + identificação do PI. |
| E2 · Final | **Semana 18 · 04/12** | Documentação revisada + banco físico no PostgreSQL + dados de teste + consultas SQL + relatório final. |

Envio pelo **Teams, antes da aula**.

---

## Fluxo de trabalho (Git)

- `main` — apenas a versão final aprovada pelo grupo.
- `develop` — integração do código.
- `ES2` — material da disciplina de Engenharia de Software II.
- `DataBase` — material da disciplina de Banco de Dados I (esta branch).

Ao alterar um modelo, salve o `.brM3`, exporte de novo a imagem para a mesma pasta e marque o progresso no [CHECKLIST.md](CHECKLIST.md) no mesmo commit.
