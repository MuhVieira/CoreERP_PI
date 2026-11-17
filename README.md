# CoreERP — Sabor e Magia

ERP desktop da confeitaria **Sabor e Magia**, feito como Projeto Interdisciplinar (POO, Engenharia de Software 2 e Banco de Dados). Roda só na rede local da loja, sem internet, em **3 máquinas: 1 servidor e 2 estações**:

```
 Estação 1 · balcão e gestão ──┐
   AppCliente (client)         │  pedidos, cadastros ──►   Servidor
                               ├─────────── RMI ────────    AppServidor (server)
 Estação 2 · cozinha ──────────┘  ◄── avisos de mudança      services, regras, DAOs
   AppCliente (client)                                         │ Hibernate (localhost)
                                                               ▼
                                                             PostgreSQL (mesma máquina)
```

- **client** (nas 2 estações): troca as telas e mostra os campos de cada papel, manda ao servidor o que o usuário digitou e recebe do servidor os avisos de mudança. Por exemplo, um pedido aprovado no balcão aparece na tela da cozinha sem ninguém recarregar. Não acessa o banco.
- **server** (no servidor): é o único caminho para os dados. Recebe as chamadas das estações, aplica as regras de negócio, grava no PostgreSQL e avisa as estações interessadas quando algo muda.
- **shared**: o contrato entre os dois, ou seja, o que passa pela rede: interfaces remotas, DTOs, a interface de aviso das estações e a `RegraDeNegocioException`.
- **PostgreSQL**: roda na mesma máquina do servidor, e só o `AppServidor` conecta nele (`localhost:5432`).

A versão atual está nas [tags do repositório](https://github.com/MuhVieira/CoreERP_PI/tags), e o que mudou em cada uma está no [`CHANGELOG.md`](CHANGELOG.md).

---

## Sumário

1. [Estrutura do projeto](#1-estrutura-do-projeto)
2. [Pré-requisitos](#2-pré-requisitos)
3. [Primeira vez: clonar e entrar na sua branch](#3-primeira-vez-clonar-e-entrar-na-sua-branch)
4. [Rodar o projeto](#4-rodar-o-projeto)
5. [Branches e regras do grupo](#5-branches-e-regras-do-grupo)
6. [Dia a dia: do código ao commit](#6-dia-a-dia-do-código-ao-commit)
7. [Commits e versões (SemVer)](#7-commits-e-versões-semver)
8. [Lançar uma versão (integrador)](#8-lançar-uma-versão-integrador)
9. [Problemas comuns](#9-problemas-comuns)

---

## 1. Estrutura do projeto

Projeto Maven com 3 módulos. O `pom.xml` da raiz é o pom pai: guarda o Java 25 e as versões das bibliotecas para todos.

```
CoreERP_PI/
├── pom.xml          pom pai (módulos, Java 25, versões)
├── shared/          DTOs, interfaces remotas, RegraDeNegocioException
├── server/          entidades, DAOs, services, testes, persistence.xml
│   └── src/main/java/coreerp/servidor/AppServidor.java
├── client/          telas Swing (design system no pacote visual)
│   └── src/main/java/coreerp/principal/AppCliente.java
└── CHANGELOG.md
```

Os pacotes são organizados **por módulo do sistema**, com as camadas dentro:

```
coreerp.pedido.model     entidades
coreerp.pedido.dao       acesso ao banco
coreerp.pedido.service   regras de negócio
coreerp.pedido.enums     enums do módulo
```

Os testes ficam em `server/src/test/java`, no mesmo pacote da classe testada.

O pacote raiz é `coreerp`. Classe nova vai sempre em `coreerp.<módulo>.<camada>`, nunca direto no `coreerp` nem em `org.example`.

---

## 2. Pré-requisitos

- Git
- **JDK 25**
- **Maven 3.9** ou mais novo (o IntelliJ já traz um embutido)
- IntelliJ IDEA (ou outra IDE com suporte a Maven)
- PostgreSQL, quando for testar com o banco (os scripts estão na branch `DataBase`)

Confira no terminal:

```bash
git --version
java -version
mvn -v
```

O `java -version` e o `mvn -v` precisam mostrar **25**.

---

## 3. Primeira vez: clonar e entrar na sua branch

**1. Configure seu nome e e-mail no Git** (os mesmos da sua conta do GitHub):

```bash
git config --global user.name 'Seu Nome Completo'
git config --global user.email 'seu-email@exemplo.com'
```

**2. Clone o repositório:**

```bash
git clone https://github.com/MuhVieira/CoreERP_PI.git
cd CoreERP_PI
```

**3. Entre na sua branch** (a lista está na [seção 5](#5-branches-e-regras-do-grupo)):

```bash
git switch develop-SeuNome
git status -sb
```

O `git status -sb` deve mostrar `## develop-SeuNome...origin/develop-SeuNome`.

**4. Abra no IntelliJ:**

1. `File > Open` e escolha a pasta `CoreERP_PI` (a que tem o `pom.xml` pai). Abra como projeto **Maven**.
2. `File > Project Structure > Project`: **SDK** = seu JDK 25 e **Language level** = 25.
3. Na aba **Maven** (lateral direita), clique em **Reload All Maven Projects**. Devem aparecer os módulos `shared`, `server` e `client`.

> Se o IntelliJ mostrar "SDK not found", escolha o JDK 25 da sua máquina. Essa troca altera o `.idea/misc.xml`, e **não precisa ser commitada**.

---

## 4. Rodar o projeto

**Compilar e rodar os testes** (na pasta raiz):

```bash
mvn clean test
```

Precisa terminar em `BUILD SUCCESS`. Se aparecer `Tests run: 0`, os testes não rodaram (veja a [seção 9](#9-problemas-comuns)).

**Abrir o sistema** pelo IntelliJ, com o botão ▶ ao lado do método `main`:

| O quê | Classe |
| :--- | :--- |
| Host (server) | `server/.../coreerp/servidor/AppServidor.java` |
| Estação (client) | `client/.../coreerp/principal/AppCliente.java` |

---

## 5. Branches e regras do grupo

| Branch | Quem | Para quê |
| :--- | :--- | :--- |
| `main` | Lucas (integrador) | Código integrado e versionado. É onde ficam as tags. |
| `develop-LucasNeves` | Lucas | M05 Pedidos |
| `develop-MuriloVieira` | Murilo | M04 Clientes, M06 Pagamentos |
| `develop-JeffersonLima` | Jefferson | M03 Produtos e fichas técnicas, produção |
| `develop-GustavoMedeiros` | Gustavo | M03 Estoque de insumos |
| `develop-GuilhermeCarvalho` | Guilherme | Base técnica, telas, M01 Acesso, M12 Parâmetros, M08 Financeiro, M02 Dashboard |
| `develop-ThiagoVaz` | Thiago | Fornecedores |
| `ES2` | — | Entregas de Engenharia de Software 2 |
| `DataBase` | Gustavo | Entregas de Banco de Dados (modelos e scripts) |

**Regras:**

- Cada um trabalha **só na própria branch**.
- **Ninguém dá push direto na `main`.** Quando a sua parte estiver pronta, avise o integrador ou abra um Pull Request para a `main`.
- **Só o integrador cria tags** de versão.
- `ES2` e `DataBase` não têm o código Java: **não faça merge delas** nas branches de código, nem o contrário.
- Antes de começar a trabalhar e depois de cada versão nova, traga a `main` para a sua branch (passo 1 da próxima seção).

---

## 6. Dia a dia: do código ao commit

**1. Atualize sua branch com a `main`:**

```bash
git switch develop-SeuNome && git fetch origin && git merge origin/main
```

Se der conflito, o Git mostra os arquivos. Resolva no IntelliJ, depois rode `git add` nos arquivos resolvidos e `git commit --no-edit`.

**2. Faça uma mudança pequena** (uma coisa por commit).

**3. Rode os testes:**

```bash
mvn clean test
```

Só faça commit com `BUILD SUCCESS`.

**4. Escreva no `CHANGELOG.md`**, no **fim** do arquivo:

```markdown
## 18/11/26: Seu Nome — [Não lançado]

>- feat: cadastro de pagamento com sinal mínimo (RN02)
>- fix: total do pedido arredondado para 2 casas
---
```

O `[Não lançado]` vira o número da versão quando o integrador lançar.

**5. Adicione os arquivos e confira:**

```bash
git add caminho/do/Arquivo.java CHANGELOG.md
git status
```

Não pode entrar nada de `target/` nem de `docs/`.

**6. Faça o commit e envie:**

```bash
git commit -m 'feat: cadastro de pagamento com sinal mínimo' && git push
```

> Use **aspas simples** na mensagem. Com aspas duplas, um `!` (como em `feat!:`) faz o terminal falhar sem avisar direito.

---

## 7. Commits e versões (SemVer)

O projeto segue o [Versionamento Semântico](https://semver.org/lang/pt-BR/): versão `MAJOR.MINOR.PATCH`. O tipo do commit indica qual número sobe:

| Prefixo | Quando usar | Versão |
| :--- | :--- | :--- |
| `feat:` | Funcionalidade nova | MINOR (4.0.0 → 4.1.0) |
| `fix:` | Correção de erro | PATCH (4.1.0 → 4.1.1) |
| `feat!:` ou `fix!:` | Quebra o que já existia: muda pacote, assinatura pública, estrutura do projeto ou do banco | MAJOR (4.1.1 → 5.0.0) |
| `docs:` `test:` `refactor:` `chore:` | Documentação, testes, reorganização sem mudar o comportamento, configuração | Não gera versão sozinho |

Exemplos:

```bash
git commit -m 'feat: Pedido calcula o total a partir dos itens'
git commit -m 'fix: cancelamento bloqueado depois de EM_ROTA'
git commit -m 'feat!: Cliente passa a usar o telefone como identificador'
git commit -m 'docs: atualiza o README'
```

---

## 8. Lançar uma versão (integrador)

Feito só pelo integrador, na `main`.

**1. Traga a branch do colega e teste:**

```bash
git switch main && git pull && git merge --no-edit origin/develop-Fulano && mvn clean test
```

**2. Veja o que entrou desde a última tag e decida o número:**

```bash
git log --oneline $(git describe --tags --abbrev=0)..HEAD
```

Tem `!` → MAJOR. Tem `feat` → MINOR. Só `fix` → PATCH. Só `docs`/`test`/`refactor`/`chore` → sem versão nova (basta o `git push`).

**3. Troque a versão nos 4 poms** (exemplo de 4.0.0 para 4.1.0):

```bash
V_ANT=4.0.0; V_NOVA=4.1.0; sed -i "s#<version>$V_ANT</version>#<version>$V_NOVA</version>#" pom.xml shared/pom.xml server/pom.xml client/pom.xml && git diff --stat
```

No `CHANGELOG.md`, troque os `[Não lançado]` por `v4.1.0`.

**4. Commit, tag anotada e push:**

```bash
mvn clean test && git commit -am 'chore: versão 4.1.0' && git tag -a v4.1.0 -m 'v4.1.0 - resumo do que entrou' && git push origin main v4.1.0
```

**5. Avise o grupo** para rodar o passo 1 da [seção 6](#6-dia-a-dia-do-código-ao-commit).

Tag errada se apaga com `git tag -d vX.Y.Z` e `git push origin --delete vX.Y.Z`.

---

## 9. Problemas comuns

**Minha branch tinha outro nome** (`develop`, `develop_JFML`, `DevelopGDM`, `develop_THP`, `feat/supplier-model-struc`). As branches foram renomeadas no GitHub. Atualize a cópia local trocando `NOME_ANTIGO` e `develop-SeuNome`:

```bash
git fetch origin --prune && git branch -m NOME_ANTIGO develop-SeuNome && git branch -u origin/develop-SeuNome develop-SeuNome && git switch develop-SeuNome && git remote set-head origin -a && git status -sb
```

Se aparecer "not found" no `git branch -m`, rode só `git switch develop-SeuNome`.

**A pasta `src/` da raiz sumiu depois do merge da `main`.** É esperado: desde a v4.0.0 o código fica em `server/src/`, `client/src/` e `shared/src/`. Recarregue o Maven no IntelliJ.

**Depois do merge da `main`, um arquivo meu ficou em `org/example`.** Desde a v5.0.0 o pacote raiz é `coreerp`. O Git move sozinho os arquivos que já existiam na `main`, mas um arquivo que **só você** criou pode ficar na pasta antiga (o Git avisa com `CONFLICT (file location)`). Mova o arquivo para a pasta equivalente em `coreerp/` com `git mv`, troque `org.example` por `coreerp` no `package` e nos `import`, e rode `mvn clean test`.

**O Git diz que uma tag já existe ou aponta para outro commit.**

```bash
git fetch origin --tags --force
```

**`Tests run: 0` no `mvn clean test`.** Confira se você rodou o comando na pasta raiz (a do pom pai) e se os testes estão em `server/src/test/java`, com o nome terminando em `Test`.

**Perdi minha branch local.** Se ela está no GitHub:

```bash
git fetch origin && git switch develop-SeuNome
```

**Ver todas as branches:** `git branch -a`.
