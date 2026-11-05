# Checklist de entrega — PI de Banco de Dados I

Baseado em [`guia/PI_Guia_Completo_Entrega_BD1.docx.pdf`](guia/PI_Guia_Completo_Entrega_BD1.docx.pdf).
Marque `[x]` conforme for concluindo (o GitHub mostra o progresso das caixas).

> **Organização:** o que está em elaboração fica em [`modelagem/`](modelagem/) (`01-conceitual/`, `02-logico/`, `03-fisico/`). O que vai para o professor, com o nome de arquivo pedido pelo guia, fica em [`entregas/E1/`](entregas/E1/) e [`entregas/E2/`](entregas/E2/).

> **SGBD:** o guia cita MySQL, mas o grupo decidiu usar **PostgreSQL** (o mesmo banco `sabor_magia` da aplicação Java). Nos itens abaixo, onde o guia diz MySQL, vale o equivalente no PostgreSQL.

> **Atenção:** o "Diagnóstico" de cada item foi feito a partir do que existe neste repositório em **05/11/2026**. A E1 era para **09/10**; se ela já foi enviada por fora do repositório, coloque os arquivos enviados em `entregas/E1/` e marque os itens.

## Resumo

| # | Item | Entrega | Situação no repositório |
|---|------|---------|-------------------------|
| E1.1 | MER Conceitual | 09/10 | ⚠️ `.brM3` em `modelagem/01-conceitual/`; falta o PDF e conferir entidade fraca |
| E1.2 | Dicionário de dados | 09/10 | ❌ Não está no repositório |
| E1.3 | Modelo Lógico Relacional | 09/10 | ⚠️ `.brM3` e `.png` em `modelagem/02-logico/`; N:N resolvidos, mas há atributos derivados e tipos fora do padrão do guia |
| E1.4 | Normalização documentada | 09/10 | ❌ Não está no repositório |
| E1.5 | Identificação do PI | 09/10 | ❌ Não está no repositório (o conteúdo existe no escopo da branch `ES2`) |
| E2.1 | Documentação completa revisada | 04/12 | ❌ Depende da E1 + DDL |
| E2.2 | Script DML — dados de teste | 04/12 | ❌ Não iniciado |
| E2.3 | Consultas SQL — DQL | 04/12 | ❌ Não iniciado |
| E2.4 | Banco funcionando (PostgreSQL) | 04/12 | ❌ Não iniciado (a aplicação Java já aponta para o banco `sabor_magia`) |
| E2.5 | Normalização documentada | 04/12 | ❌ Revisão da E1.4 |
| E2.6 | Relatório final | 04/12 | ❌ Não iniciado |

**Entrega Final: Semana 18 · 04/12/2026**, enviada no Teams antes da aula.

---

## E1 — Parcial · 09/10

Arquivos a enviar (em `entregas/E1/`):

- [ ] `E1_Grupo02_MER.pdf` — MER exportado do brModelo
- [ ] `E1_Grupo02_Documentacao.pdf` — identificação + dicionário + modelo lógico + normalização
- [ ] `Conceitual_ERPCore.brM3` — arquivo do brModelo

### 1. MER Conceitual

Arquivo: [`modelagem/01-conceitual/Conceitual_ERPCore.brM3`](modelagem/01-conceitual/Conceitual_ERPCore.brM3)

O guia pede: diagrama completo no brModelo 3 com entidades, atributos (todos os tipos), relacionamentos com cardinalidade, **entidade fraca** e **associativa**.

**Diagnóstico:** o MER tem 9 entidades (Cliente, Endereço, Pedido, Produto, Insumo, Funcionário, Cargo, Setor, Despesas), telefone como atributo multivalorado e os relacionamentos N:N Item_Pedido, Receita e Producao_Pedido. Não encontrei entidade fraca no modelo.

- [x] Entidades, atributos e relacionamentos com cardinalidade
- [x] Atributo multivalorado (telefone)
- [x] Relacionamentos N:N (Item_Pedido, Receita, Producao_Pedido)
- [ ] Incluir uma **entidade fraca**. Candidatos: `Item_Pedido` (só existe dentro de um Pedido) ou `Dependente` do funcionário, que também tiraria o `n_dependentes` (ver item 3)
- [ ] Conferir se há uma **entidade associativa** (relacionamento tratado como entidade). `Producao_Pedido` é candidata
- [ ] Conferir se aparecem todos os tipos de atributo (identificador, composto, multivalorado, derivado). `Endereço` pode ser o atributo composto
- [ ] Exportar o PDF (`E1_Grupo02_MER.pdf`)

### 2. Dicionário de dados

Formato do guia: **Entidade | Atributo | Tipo | Descrição**, com justificativa do tipo.

- [ ] Montar a tabela para todas as entidades, já com os tipos corrigidos do item 3 (ex.: `cpf CHAR(11)` — "CPF tem sempre 11 dígitos, sem máscara")

### 3. Modelo Lógico Relacional

Arquivo: [`modelagem/02-logico/Logico_ERPCore.brM3`](modelagem/02-logico/Logico_ERPCore.brM3)
Figura: [`modelagem/02-logico/Logico_ERPCore.png`](modelagem/02-logico/Logico_ERPCore.png)

O guia pede: tabelas com colunas, PKs e FKs derivadas do MER; todos os relacionamentos 1:1, 1:N e N:N; atributos derivados removidos; multivalorados em tabela separada.

**Diagnóstico:** os três N:N viraram tabelas associativas e os telefones estão em tabelas separadas. Faltam os ajustes abaixo, que são exatamente os "erros comuns" da seção 5 do guia.

- [x] N:N em tabela associativa (`Item_Pedido_Contem`, `Receita_Contem`, `Producao_Pedido_Realiza`)
- [x] Multivalorados em tabela separada (`Telefone` e `telefone`)
- [ ] **Remover atributos derivados** (o guia cita `total_pedido` como exemplo do que não fazer):
  - [ ] `Pedido.valor_total` — soma dos itens; calcular na consulta
  - [ ] `Item_Pedido_Contem.subtotal` — `quantidade × preco_venda`
  - [ ] `Receita_Contem.subtotal` — `quantidade_utilizada × custo_unitario`
  - [ ] `Funcionario.n_dependentes` — manter só se não existir tabela de dependentes; se criar `Dependente`, vira contagem
  - `Item_Pedido_Contem.preco_venda` **não** é derivado: guarda o preço do dia da venda. Justificar no dicionário.
- [ ] **Corrigir tipos** (seção 5 do guia: preço = `DECIMAL(10,2)`, CPF = `CHAR(11)`, CEP = `CHAR(8)`, data = `DATE`):
  - [ ] Valores em dinheiro de `FLOAT` para `DECIMAL(10,2)`: `preco_unitario`, `preco_venda`, `custo_unitario`, `salario_base`
  - [ ] `Despesas.valor_despesa` de `INT` para `DECIMAL(10,2)`
  - [ ] `Funcionario.cpf` de `VARCHAR` para `CHAR(11)`
  - [ ] `Cliente.cpf_cnpj`: CPF tem 11 dígitos e CNPJ 14, então separar em dois campos ou usar `VARCHAR(14)` e justificar
  - [ ] `cep` de `INT` para `CHAR(8)` (INT perde o zero à esquerda)
  - [ ] `telefone` de `INT` para `VARCHAR(11)` (um celular com DDD tem 11 dígitos e passa do limite do INT, 2.147.483.647)
  - [ ] Quantidades de insumo (`quantidade_estoque`, `quantidade_utilizada`) como `DECIMAL(10,3)`, já que a unidade pode ser kg ou litro
  - [ ] `VARCHAR` sempre com tamanho (`nome VARCHAR(100)`, `status VARCHAR(30)`…)
- [ ] **Corrigir FKs**:
  - [ ] `Cliente.fk_id_endereco` e `Endereco.fk_id_cliente` apontam um para o outro; um cliente tem vários endereços, então fica só `Endereco.fk_id_cliente`
  - [ ] `Setor.fk_Funcionario_id_funcionario` e `Funcionario.fk_id_setor` também são circulares; fica `Funcionario.fk_id_setor` (se o setor tiver um responsável, renomear para `fk_id_responsavel`)
  - [ ] `Pedido.fk_id_endereço` tem `ç`: renomear para `fk_id_endereco` (sem acento nos nomes do banco)
- [ ] Renomear `Telefone` e `telefone` para `Telefone_Cliente` e `Telefone_Funcionario`: o PostgreSQL converte nomes sem aspas para minúsculas, então as duas viram a mesma tabela `telefone`
- [ ] Exportar de novo a imagem depois dos ajustes

### 4. Normalização documentada

O guia pede: evidência de que o modelo está em **pelo menos 3FN**, indicando a forma normal de **cada tabela** com justificativa.

- [ ] Para cada uma das 14 tabelas: 1FN (atributos atômicos, sem grupos repetidos), 2FN (nas tabelas com PK composta, nada depende só de parte da chave) e 3FN (sem dependência transitiva)
- [ ] Usar como exemplo as correções do item 3: telefone em tabela separada (1FN) e remoção dos subtotais derivados (3FN)

### 5. Identificação do PI

O guia pede: grupo, empresa real, problema identificado e escopo do banco (o que entra e o que não entra).

- [ ] Grupo 02, Sabor e Magia, problema (pedidos no WhatsApp/caderno, estoque "de cabeça"). O texto pode vir do escopo da branch `ES2` (`docs/escopo/`)
- [ ] Escopo do banco: entra cliente, pedido, produto/insumo/ficha técnica, produção, funcionário, setor/cargo e despesas; deixar claro o que fica de fora (ex.: fiscal/NF-e, pagamentos online, logística de rota)

---

## E2 — Final · 04/12

Arquivos a enviar (em `entregas/E2/`):

- [ ] `E2_Grupo02_Final.pdf` — relatório final
- [ ] `E2_Grupo02_BD.sql` — DDL + DML + consultas num único arquivo
- [ ] `E2_Grupo02_dump.sql` — dump do banco exportado com `pg_dump` (no guia: MySQL Workbench)

### 1. Documentação completa revisada

- [ ] MER, dicionário, modelo lógico e DDL atualizados com o feedback da E1

### Modelo físico (DDL)

Pasta: [`modelagem/03-fisico/`](modelagem/03-fisico/). O guia pede o DDL "entregue e executado" na E2.

- [ ] `CREATE DATABASE sabor_magia` (o mesmo nome do `persistence.xml` da aplicação)
- [ ] `CREATE TABLE` para PostgreSQL a partir do modelo lógico revisado (chaves com `GENERATED ALWAYS AS IDENTITY` ou `SERIAL`, valores em `NUMERIC(10,2)`/`DECIMAL(10,2)`)
- [ ] Nomes de tabelas e colunas em minúsculas e sem acento, para não precisar de aspas no PostgreSQL
- [ ] FKs declaradas com `FOREIGN KEY ... REFERENCES`
- [ ] Rodar o script sem erros no PostgreSQL (`psql -d sabor_magia -f E2_Grupo02_BD.sql`)

### 2. Script DML — dados de teste

- [ ] `INSERT INTO` para **todas** as tabelas, no mínimo **5 registros por tabela principal**
- [ ] Dados realistas da confeitaria (bolos, doces, insumos como farinha e chocolate, preços coerentes), nada de `teste1`, `aaa`, `000`
- [ ] Roda sem erros logo depois do DDL

### 3. Consultas SQL — DQL

No mínimo **5 `SELECT`**, cobrindo:

- [ ] `JOIN` entre tabelas (o guia pede pelo menos um)
- [ ] Filtro com `WHERE`
- [ ] `GROUP BY` / `HAVING`
- [ ] `ORDER BY`
- [ ] Subconsulta ou função de agregação (ex.: valor total do pedido calculado com `SUM`, já que deixa de ser coluna)

### 4. Banco funcionando (PostgreSQL)

No guia: "Banco funcionando no MySQL". Usamos PostgreSQL.

- [ ] Confirmar com o Prof. Marlon que a entrega em PostgreSQL é aceita, já que o guia cita MySQL
- [ ] Export completo com DDL + dados: `pg_dump -U postgres -d sabor_magia -f E2_Grupo02_dump.sql`
- [ ] Evidência das consultas rodando (print do pgAdmin/DBeaver ou resultado exportado)
- [ ] Testar o dump do zero num banco vazio: `createdb sabor_magia_teste` e depois `psql -d sabor_magia_teste -f E2_Grupo02_dump.sql`

### 5. Normalização documentada

- [ ] Revisar a normalização da E1 com o modelo final, indicando a forma normal de cada tabela

### 6. Relatório final

Documento único com:

- [ ] Contexto da empresa
- [ ] Decisões de modelagem, explicadas (não só repetir o diagrama)
- [ ] Dificuldades encontradas e como foram resolvidas (os ajustes do item 3 da E1 servem de exemplo)

---

## Checklist do guia antes de entregar

Onde o guia diz MySQL, vale PostgreSQL.

- [ ] O modelo lógico derivou corretamente todos os relacionamentos N:N em tabela associativa?
- [ ] Todos os atributos derivados foram removidos do modelo lógico?
- [ ] O DDL roda sem erros no PostgreSQL?
- [ ] As FKs estão declaradas com `FOREIGN KEY`?
- [ ] Os tipos de dados são adequados (`DECIMAL` para valores, `DATE` para datas, `CHAR` para CPF)?
- [ ] Os `INSERT INTO` têm dados realistas (não `'teste1'`, `'aaa'`, `'000'`)?
- [ ] As 5 consultas incluem pelo menos um `JOIN`?
- [ ] O dump exportado roda do zero em uma instalação limpa do PostgreSQL?
- [ ] A normalização documenta a forma normal de cada tabela?
- [ ] O relatório explica as decisões de modelagem (não só repete o diagrama)?
