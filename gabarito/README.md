# 🧭 Gabarito — Como criar um módulo do ERP

Este diretório é um **exemplo completo e funcionando** de um módulo do ERP: o cadastro de **Equipamentos** da fábrica (máquinas, com controle de uso e manutenção).

> ⚠️ **Não é o módulo de insumos.** É um módulo *diferente* de propósito: ele mostra todos os padrões que você vai precisar (enum, BigDecimal, encapsulamento, DAO, service, exceções), mas as decisões do seu módulo continuam sendo suas. **Use como referência, não copie e renomeie.**

---

## 📁 Estrutura

```
gabarito/
├── README.md                          ← você está aqui
└── src/org/example/
    ├── Main.java                      ← monta as peças e demonstra o uso
    ├── model/
    │   ├── Equipamento.java           ← a entidade (dados + regras de um objeto)
    │   └── StatusEquipamento.java     ← enum (lista fechada de valores)
    ├── dao/
    │   ├── EquipamentoDAO.java        ← interface (o contrato)
    │   └── EquipamentoEmMemoriaDAO.java ← implementação com ArrayList
    ├── service/
    │   └── EquipamentoService.java    ← validações e regras de negócio
    └── exception/
        └── RegraDeNegocioException.java ← erro de regra de negócio
```

Os pacotes (`org.example.model`, `org.example.dao`…) são os mesmos do projeto real, então a organização é a mesma que você vai usar em `src/main/java/`.

> O projeto do grupo ainda não tem as pastas `service/` e `exception/`. Combine com o grupo antes de criá-las no projeto real — é uma decisão de arquitetura que afeta todos os módulos.

---

## 🏛️ Arquitetura em camadas

```
┌─────────────────────────────────────────────────────────┐
│  Main  (ou, no futuro, as telas do sistema)             │
│  • Monta as peças e mostra resultados                   │
│  • NÃO tem regra de negócio                             │
└───────────────────────────┬─────────────────────────────┘
                            │ chama
                            ▼
┌─────────────────────────────────────────────────────────┐
│  Service                                                │
│  • Porta de entrada do módulo                           │
│  • Valida os dados recebidos                            │
│  • Regras que envolvem VÁRIOS registros (duplicidade)   │
│  • Coordena: busca no DAO → aplica regra → salva        │
└──────────────┬──────────────────────────┬───────────────┘
               │ usa                      │ usa
               ▼                          ▼
┌──────────────────────────┐  ┌───────────────────────────┐
│  Model                   │  │  DAO (interface)          │
│  • Dados do objeto       │  │  • Só guarda e busca      │
│  • Regras de UM objeto   │  │  • Sem regra de negócio   │
│    (encapsulamento)      │  │           ▲               │
└──────────────────────────┘  │           │ implements    │
                              │  DAO em Memória (ArrayList)│
                              └───────────────────────────┘
```

**Regra de ouro das dependências:** cada camada só conhece a de baixo.
- O **Model** não conhece ninguém.
- O **DAO** conhece o Model.
- O **Service** conhece o DAO (pela interface) e o Model.
- O **Main** conhece o Service (e cria o DAO para entregar a ele).

### Onde fica cada regra?

| A regra é sobre… | Fica no… | Exemplo do gabarito |
| :--- | :--- | :--- |
| Um único objeto e seus próprios dados | **Model** | "horas de uso devem ser positivas" — `Equipamento.registrarUso()` |
| Vários objetos ou dados já salvos | **Service** | "não pode repetir patrimônio" — `EquipamentoService.cadastrar()` |
| Formato dos dados de entrada | **Service** | "nome não pode ser vazio" — `EquipamentoService.cadastrar()` |
| Como guardar/encontrar | **DAO** | "achar pelo id" — `EquipamentoEmMemoriaDAO.buscarPorId()` |

---

## 🔄 O caminho de uma chamada

Exemplo: `service.registrarUso(2, 150)` no `Main`.

```
Main
 └─► EquipamentoService.registrarUso(2, 150)
       ├─► buscarPorId(2)
       │     └─► dao.buscarPorId(2) ──► devolve o Equipamento (ou exceção se não existir)
       ├─► equipamento.registrarUso(150)
       │     └─► Model verifica: 150 > 0? status permite? ──► soma as horas
       └─► dao.atualizar(equipamento) ──► grava a mudança
```

Se qualquer etapa falhar, uma `RegraDeNegocioException` "sobe" até o `Main`, que a captura no `try/catch` e mostra a mensagem.

---

## ▶️ Como rodar

O gabarito está **fora** do `src/main/java` de propósito: assim ele não interfere no build do grupo (e não é afetado pelo `ClienteEmMemoriaDAO`, que ainda não compila).

Pelo terminal, a partir da pasta `gabarito/`:

```bash
javac -encoding UTF-8 -d out $(find src -name '*.java')
java -cp out org.example.Main
```

> A pasta `out/` gerada pode ser apagada depois. **Não** marque `gabarito/src` como *Sources Root* no IntelliJ: ele seria compilado junto com o projeto do grupo.

---

## 🛠️ Ordem para criar um módulo

Siga esta ordem no seu módulo — cada passo depende só dos anteriores:

1. **Planeje os atributos** → `docs/insumos/etapa-1-atributos.md`
2. **Enum(s)**, se houver → `model/StatusEquipamento.java` como referência
3. **Model** → `model/Equipamento.java`
4. **Exceção** → `exception/RegraDeNegocioException.java` (pode ser compartilhada pelo grupo todo)
5. **Interface DAO** → `dao/EquipamentoDAO.java`
6. **DAO em memória** → `dao/EquipamentoEmMemoriaDAO.java`
7. **Service** → `service/EquipamentoService.java`
8. **Teste no Main** → `Main.java`: primeiro os casos que funcionam, depois os que devem dar erro

A cada passo, **compile**. Erro pequeno corrigido na hora é muito mais fácil que vinte erros no final.

---

## 🔁 Do gabarito para o seu módulo

Use esta tabela para **pensar** no equivalente de cada peça. As respostas são suas.

| No gabarito (Equipamento) | Pergunta para o seu módulo (Insumo) |
| :--- | :--- |
| `StatusEquipamento` (enum) | Que informação do insumo tem uma lista fechada de valores? |
| `patrimonio` (final, sem setter) | Qual atributo identifica o insumo e nunca deveria mudar? |
| `valorAquisicao` (BigDecimal) | Qual atributo do insumo é dinheiro? |
| `horasDeUso` (sem setter) | Qual atributo só deveria mudar por meio de regras? |
| `registrarUso()` | Que ações acontecem com o insumo no dia a dia? O que pode dar errado em cada uma? |
| `precisaDeManutencao()` (calculado) | Que pergunta sobre o insumo dá para calcular a partir dos atributos? |
| `buscarPorPatrimonio()` | Por quais campos alguém do estoque vai procurar um insumo? |
| `listarQuePrecisamDeManutencao()` | Que relatório seria útil para quem cuida do estoque? |
| `desativar()` × `excluir()` | Apagar um insumo de vez faz sentido? E se ele já foi usado em produções? |

---

## 📌 Conceitos de POO presentes no gabarito

| Conceito | Onde ver |
| :--- | :--- |
| **Encapsulamento** | Atributos `private`; `horasDeUso` e `status` sem setter em `Equipamento` |
| **Interface** | `EquipamentoDAO` |
| **Polimorfismo** | `EquipamentoDAO dao = new EquipamentoEmMemoriaDAO();` no `Main` |
| **Herança** | `RegraDeNegocioException extends RuntimeException` |
| **Enum** | `StatusEquipamento` |
| **Injeção de dependência** | Construtor de `EquipamentoService` recebe o DAO |
| **Tratamento de exceções** | `throw` no model/service, `try/catch` no `Main` |
| **Sobrescrita (`@Override`)** | `toString()` em `Equipamento`; métodos do DAO em memória |
