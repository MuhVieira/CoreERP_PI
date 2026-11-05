# CoreERP — PI de Banco de Dados

Repositório da parte de **Banco de Dados** do **Projeto Interdisciplinar (PI)** do 3º semestre de Análise e Desenvolvimento de Sistemas da **FATEC Indaiatuba "Dr. Archimedes Lammoglia"**.

> Aqui fica a modelagem do banco do CoreERP: modelo conceitual, modelo lógico e, mais adiante, os scripts do modelo físico.
>
> 👉 Para acompanhar o que falta fazer, veja o **[CHECKLIST.md](CHECKLIST.md)**.

---

## Sobre o projeto

O **CoreERP** é uma plataforma de gestão empresarial (ERP desktop de retaguarda) para pequenos comércios do ramo alimentício que vendem ao consumidor final. Roda **localmente**, na rede do próprio comércio, sem hospedagem externa.

**Cliente piloto:** Sabor e Magia — confeitaria em que hoje os pedidos chegam por WhatsApp e são anotados em caderno, o estoque é controlado "de cabeça" e o cardápio é distribuído em PDF.

**SGBD:** PostgreSQL. A aplicação Java (Hibernate/JPA) se conecta ao banco `sabor_magia` em `localhost:5432` (ver `persistence.xml` nas branches de código).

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

- **Orientador do PI:** Prof. Sergio Furgeri

---

## Estrutura do repositório

```
CoreERP_PI/
├── README.md                       ← você está aqui
├── CHECKLIST.md                    ← checklist da modelagem do banco
└── modelagem/
    ├── 01-conceitual/
    │   └── Conceitual_ERPCore.brM3     ← modelo entidade-relacionamento (brModelo)
    ├── 02-logico/
    │   ├── Logico_ERPCore.brM3         ← modelo lógico (brModelo)
    │   └── Logico_ERPCore.png          ← imagem do modelo lógico
    └── 03-fisico/                  ← scripts SQL (DDL/DML) do PostgreSQL, ainda não iniciado
```

O prefixo numérico das pastas segue a ordem da modelagem: conceitual → lógico → físico. Cada modelo fica em sua própria pasta, com o arquivo-fonte (`.brM3`) e a imagem exportada (`.png`) lado a lado.

---

## Modelo lógico

![Modelo lógico do CoreERP](modelagem/02-logico/Logico_ERPCore.png)

| Tabela | Chave primária | Chaves estrangeiras | Descrição |
|--------|----------------|---------------------|-----------|
| `Cliente` | `id_cliente` | `fk_id_endereco` | Nome, CPF/CNPJ e data de nascimento. |
| `Telefone` | `telefone_PK` | `fk_id_cliente` | Telefones do cliente (um cliente pode ter vários). |
| `Endereco` | `id_endereco` | `fk_id_cliente` | CEP, bairro, rua, número e complemento. |
| `Pedido` | `id_pedido` | `fk_id_cliente`, `fk_id_endereco` | Data/hora, valor total, status e forma de pagamento. |
| `Item_Pedido_Contem` | `fk_Pedido_id_pedido` + `fk_Produto_id_produto` | Pedido, Produto | Itens do pedido: quantidade, preço de venda e subtotal. |
| `Produto` | `id_produto` | — | Nome, preço unitário, quantidade e validade. |
| `Receita_Contem` | `fk_Insumo_id_insumo` + `fk_Produto_id_produto` | Insumo, Produto | Ficha técnica: quanto de cada insumo vai em cada produto. |
| `Insumo` | `id_insumo` | — | Unidade de medida, estoque, custo unitário e validade. |
| `Producao_Pedido_Realiza` | `fk_Pedido_id_pedido` + `fk_Funcionario_id_funcionario` | Pedido, Funcionario | Quem produziu o pedido, em qual função e quando. |
| `Funcionario` | `id_funcionario` | `fk_id_setor`, `fk_id_cargo` | Dados pessoais, admissão e número de dependentes. |
| `telefone` | `telefone_PK` | `fk_id_funcionario` | Telefones do funcionário. |
| `Cargo` | `id_cargo` | — | Nome do cargo e salário base. |
| `Setor` | `id_setor` | `fk_Funcionario_id_funcionario` | Setores da empresa. |
| `Despesas` | `id_despesa` | `fk_id_setor`, `fk_id_funcionario` | Valor, tipo, status, vencimento e pagamento. |

---

## Como abrir os arquivos

| Extensão | Ferramenta |
|----------|------------|
| `.brM3` | [brModelo 3](https://github.com/chcandido/brModelo) (requer Java) |
| `.png` | Qualquer visualizador de imagens |
| `.sql` | PostgreSQL (`psql`), pgAdmin ou DBeaver |

---

## Fluxo de trabalho (Git)

- `main` — apenas a versão final aprovada pelo grupo.
- `develop` — integração do código.
- `ES2` — material da disciplina de Engenharia de Software II.
- `DataBase` — modelagem do banco de dados (esta branch).

Ao alterar um modelo, salve o `.brM3`, exporte de novo a imagem `.png` para a mesma pasta e marque o progresso no [CHECKLIST.md](CHECKLIST.md) no mesmo commit.
