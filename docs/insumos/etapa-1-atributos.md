# Módulo de Insumos — Etapa 1: Definindo a classe `Insumo`

> **Objetivo desta etapa:** decidir **quais informações** um insumo guarda e **de que tipo** cada uma é, *antes* de escrever qualquer código.
>
> **Como usar:** leia cada seção, marque as caixas `[x]` conforme for decidindo e anote suas respostas nos espaços `✏️`. No final, preencha a tabela-resumo — ela vira o "projeto" da sua classe.

---

## 0. Contexto do negócio

Insumo é tudo o que a empresa **consome para produzir** o que vende. Os atributos certos dependem do tipo de empresa:

| Ramo | Exemplos de insumo |
| :--- | :--- |
| Padaria / restaurante | farinha, ovos, leite, fermento |
| Confecção | tecido, linha, botões, zíper |
| Gráfica | papel, tinta, cola |
| Marcenaria | madeira, parafusos, verniz |

- [ ] Verifiquei no enunciado do PI se o ERP é para um ramo específico
- [ ] Verifiquei se o enunciado lista atributos ou funcionalidades obrigatórias para insumos

✏️ Ramo da empresa: ______________________

✏️ O enunciado exige: ______________________

---

## 1. Identificação — "Como eu encontro este insumo?"

### 1.1 `id`
No `Cliente` existe `idCliente` do tipo `int`. É o identificador **único** usado pelo DAO (`buscarPorId`, `deletar`).

- [ ] Vou ter um `id` do tipo `int`
- [ ] Decidi **quem gera o id**:
  - [ ] Quem cria o objeto passa o id no construtor (como o `Cliente` faz hoje)
  - [ ] O DAO gera automaticamente (ex.: um contador que começa em 1 e soma +1 a cada `salvar`)

> 💡 **Pense:** se quem cria o objeto escolhe o id, o que impede de existirem dois insumos com id `1`?

### 1.2 Código interno (opcional)
Muitas empresas usam um código legível, como `FAR-001` ou um código de barras. É diferente do `id`: o `id` é para o sistema, o código é para as pessoas.

- [ ] Vou ter um código interno (`String`)
- [ ] Não preciso, o `id` basta

### 1.3 Nome e descrição
- [ ] `nome` (`String`) — ex.: "Farinha de trigo tipo 1"
- [ ] `descricao` (`String`) — opcional, detalhes extras

> 💡 **Pense:** o `ClienteDAO` tem `buscarPorDocumento`. Qual seria o equivalente para insumo? Buscar por nome? Por código?

✏️ Atributos de identificação escolhidos: ______________________

---

## 2. Unidade de medida — "Em que eu conto esse insumo?"

Cada insumo é medido de um jeito: farinha em **kg**, leite em **litros**, botões em **unidades**, tecido em **metros**.

### 2.1 Como representar
| Opção | Exemplo | Vantagem | Problema |
| :--- | :--- | :--- | :--- |
| `String` | `"kg"`, `"Kg"`, `"quilo"` | Simples | Qualquer texto é aceito — o sistema não sabe que "kg" e "Kg" são a mesma coisa |
| `enum` | `UnidadeMedida.KG` | Só aceita valores válidos, o compilador te protege | Precisa criar um arquivo a mais |

- [ ] Escolhi `String`
- [ ] Escolhi `enum` (recomendado — é um conceito de POO que vale mostrar no PI)

> 📖 **Pesquise:** "enum em Java". É um tipo com uma lista fechada de valores possíveis.

### 2.2 Quais unidades o sistema aceita
- [ ] Quilograma (KG)
- [ ] Grama (G)
- [ ] Litro (L)
- [ ] Mililitro (ML)
- [ ] Unidade (UN)
- [ ] Metro (M)
- [ ] Caixa / pacote (CX)
- [ ] Outras: ______________________

> ⚠️ **Fora do escopo por enquanto:** converter unidades (ex.: 1000 g = 1 kg). Escolha **uma unidade por insumo** e mantenha simples.

---

## 3. Estoque — "Quanto eu tenho?"

### 3.1 Quantidade em estoque
A unidade de medida decide o tipo:

- 3 botões → número inteiro
- 2,5 kg de farinha → número com casas decimais

- [ ] `int` — só se **todos** os insumos forem contados em unidades inteiras
- [ ] `double` — aceita frações (2,5 kg)
- [ ] `BigDecimal` — aceita frações com precisão exata (ver seção 4)

### 3.2 Estoque mínimo
O valor abaixo do qual o sistema deve **alertar** que é hora de comprar mais.

- [ ] Vou ter `estoqueMinimo` (mesmo tipo da quantidade)
- [ ] Não vou ter

> 💡 **Pense:** com o estoque mínimo, que método útil o DAO poderia ter? (Dica: "listar os que estão acabando".)

### 3.3 Regras
- [ ] O estoque **pode** ficar negativo? (Resposta normal: **não**. Onde o sistema impede isso?)
- [ ] A quantidade deve mudar com um `setQuantidade(...)` qualquer, ou com métodos que representem o que acontece de verdade (chegou mercadoria / consumiu na produção)?

> 🔁 Essas duas perguntas voltam na **Etapa 5**. Por agora, só anote o que acha.

✏️ Minhas respostas: ______________________

---

## 4. Custo — "Quanto custa?"

### 4.1 Custo unitário
O preço de **uma unidade** do insumo (1 kg, 1 litro, 1 botão…).

- [ ] Vou ter `custoUnitario`

### 4.2 O tipo do dinheiro
Faça este teste rápido num `main` qualquer (ou no JShell):

```java
System.out.println(0.1 + 0.2);
```

- [ ] Rodei o teste e vi o resultado
- [ ] Entendi por que `double` é perigoso para dinheiro
- [ ] Pesquisei `BigDecimal` em Java
- [ ] Decidi o tipo:
  - [ ] `double` (mais simples, aceito o risco de arredondamento)
  - [ ] `BigDecimal` (correto para valores monetários)

> 💡 **Pense:** com `quantidade` e `custoUnitario`, dá para calcular o **valor total em estoque** daquele insumo. Isso é um atributo guardado ou um **método** que calcula na hora? Qual a vantagem de calcular?

---

## 5. Validade — "Isso estraga?"

- [ ] Meus insumos vencem (alimentos, tintas, químicos…)
- [ ] Meus insumos não vencem (parafusos, tecido…)

Se vencem:
- [ ] Vou usar `LocalDate` (igual à `dataNascimento` do `Cliente`)
- [ ] Decidi o que fazer com insumo que **não** vence: deixar `null`? Ter um `boolean perecivel`?

> ⚠️ **Armadilha:** na vida real, a farinha que chegou em março vence antes da que chegou em maio — cada **lote** tem uma validade. Controlar lotes exige outra classe e complica bastante. Para o PI, **uma validade por insumo** costuma bastar. Confirme com o enunciado.

---

## 6. Fornecedor — "De quem eu compro?"

Três jeitos, do mais simples ao mais "orientado a objetos":

| Opção | Exemplo | Quando faz sentido |
| :--- | :--- | :--- |
| `String fornecedor` | `"Moinho São Jorge"` | Ainda não existe a classe `Fornecedor` no projeto |
| `int idFornecedor` | `7` | Existe um cadastro de fornecedores separado (como um banco de dados faria) |
| `Fornecedor fornecedor` | um objeto | Existe a classe `Fornecedor` — é **associação** entre classes, conceito de POO |

- [ ] Perguntei ao grupo se alguém vai fazer o módulo de Fornecedores
- [ ] Escolhi a opção: ______________________
- [ ] Decidi se o fornecedor é obrigatório ou não

> 💡 **Pense:** um insumo pode ser comprado de **mais de um** fornecedor? Se sim, como o `Cliente` guarda vários telefones? (Dica: `List<...>`.)

---

## 7. Extras opcionais

Marque só o que fizer sentido para o seu PI:

- [ ] `categoria` — ex.: "Laticínios", "Embalagens" (`String` ou `enum`?)
- [ ] `ativo` (`boolean`) — em vez de apagar um insumo, marcar como inativo. Assim o histórico não se perde.
- [ ] `dataCadastro` (`LocalDate`) — quando o insumo foi registrado no sistema
- [ ] `localizacao` — onde fica no estoque físico (prateleira, depósito)

---

## 8. Tabela-resumo — o projeto da sua classe

Preencha com tudo o que você decidiu acima. Esta tabela é o que você vai me mostrar.

| Atributo | Tipo | Obrigatório? | Vai no construtor? | Tem setter? | Por quê? |
| :--- | :--- | :---: | :---: | :---: | :--- |
| | | | | | |
| | | | | | |
| | | | | | |
| | | | | | |
| | | | | | |
| | | | | | |
| | | | | | |
| | | | | | |

> 💡 **Sobre a coluna "Tem setter?":** um setter permite que **qualquer** parte do sistema altere aquele valor a qualquer momento. Para cada atributo, pergunte: *"faz sentido isso mudar depois que o insumo foi criado? E mudar sem nenhuma regra?"* — Se a resposta for não, talvez ele não deva ter setter. Isso é **encapsulamento**.

---

## ✅ Checklist final da Etapa 1

- [ ] Li o enunciado do PI sobre insumos
- [ ] Respondi as seções 0 a 7
- [ ] Preenchi a tabela-resumo
- [ ] Justifiquei cada setter que decidi ter (ou não ter)
- [ ] Levei a tabela para revisão

**Próximo passo:** com a tabela revisada, você escreve o `model/Insumo.java` (e o `enum`, se escolheu usar).
