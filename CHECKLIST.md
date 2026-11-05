# Checklist — Banco de Dados do CoreERP

Marque `[x]` conforme for concluindo (o GitHub mostra o progresso das caixas).

> **Organização:** cada etapa da modelagem tem sua pasta em [`modelagem/`](modelagem/) (`01-conceitual/`, `02-logico/`, `03-fisico/`). Cada modelo fica com o arquivo-fonte `.brM3` e a imagem `.png` exportada na mesma pasta.

> O diagnóstico abaixo foi feito a partir do que existe neste repositório em **05/11/2026**.

## Resumo

| # | Etapa | Situação no repositório |
|---|-------|-------------------------|
| 1 | Modelo conceitual (MER) | ⚠️ `.brM3` em `modelagem/01-conceitual/`; falta exportar a imagem |
| 2 | Modelo lógico | ✅ `.brM3` e `.png` em `modelagem/02-logico/` (14 tabelas) |
| 3 | Modelo físico (DDL) | ❌ Não iniciado |
| 4 | Carga de dados (DML) | ❌ Não iniciado |
| 5 | Consultas | ❌ Não iniciado |

---

### 1. Modelo conceitual

Entrega: [`modelagem/01-conceitual/Conceitual_ERPCore.brM3`](modelagem/01-conceitual/Conceitual_ERPCore.brM3)

- [x] Modelar entidades e relacionamentos no brModelo
- [ ] Exportar a imagem (`Conceitual_ERPCore.png`) para a mesma pasta

### 2. Modelo lógico

Entrega: [`modelagem/02-logico/Logico_ERPCore.brM3`](modelagem/02-logico/Logico_ERPCore.brM3)
Figura: [`modelagem/02-logico/Logico_ERPCore.png`](modelagem/02-logico/Logico_ERPCore.png)

- [x] Converter o conceitual em tabelas, com chaves primárias e estrangeiras
- [x] Exportar a imagem do modelo
- [ ] Revisar os tipos antes do físico: valores em dinheiro como `NUMERIC(10,2)` em vez de `FLOAT`, e `cep`/`telefone` como `VARCHAR` em vez de `INT` (zeros à esquerda se perdem)
- [ ] Padronizar os nomes das tabelas de telefone (`Telefone` do cliente e `telefone` do funcionário)

### 3. Modelo físico (DDL)

Pasta: [`modelagem/03-fisico/`](modelagem/03-fisico/)

- [ ] Gerar o script `CREATE TABLE` para PostgreSQL a partir do modelo lógico
- [ ] Criar o banco `sabor_magia` (o mesmo nome usado no `persistence.xml` da aplicação)
- [ ] Testar o script num banco vazio

### 4. Carga de dados (DML)

- [ ] Script com `INSERT`s de dados de teste da Sabor e Magia

### 5. Consultas

- [ ] Consultas pedidas pela disciplina
