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
├── shared/          contratos de rede (XxxRemoto), DTOs, RegraDeNegocioException, Rede
├── server/          entidades, DAOs, services, implementações remotas, persistence.xml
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
coreerp.pedido.remoto    o que a estação chama pela rede (XxxRemotoImpl)
```

Os testes ficam em `server/src/test/java` e `client/src/test/java`, no mesmo pacote da classe testada.

Os três módulos Maven **não** têm os mesmos pacotes. O nome se repete (`coreerp.pedido` pode existir nos três), mas cada um só tem o que faz:

| Módulo | Organizado por | Tem | Nunca tem |
| :--- | :--- | :--- | :--- |
| `server` | módulo do sistema, com as camadas dentro | entidades, DAOs, services, `remoto`, enums internos | telas |
| `shared` | só os módulos que **passam pela rede**, sem subpastas | `XxxDTO`, `XxxRemoto` e os enums que a tela precisa ver (ex.: status do pedido) | entidade, DAO, service, Hibernate |
| `client` | tela ou área do menu | telas, `principal` (janela e conexão) e `visual` (design system) | `model`, `dao`, `service`, banco |

Um pacote só é criado no `shared` junto com o primeiro contrato do módulo. Por exemplo, `producao` não tem pacote no `shared`, porque só o `PedidoService` chama esse código, dentro do servidor. Não crie `module-info.java`: o mesmo pacote em dois módulos Maven só funciona sem ele.

O pacote raiz é `coreerp`. Classe nova vai sempre em `coreerp.<módulo>.<camada>`, nunca direto no `coreerp` nem em `org.example`.

### Como as máquinas conversam (base técnica)

A estação nunca acessa o banco. As telas usam um **contrato** do `shared` (uma interface `XxxRemoto`), e o RMI leva cada chamada até o servidor, que aplica as regras e grava no PostgreSQL. O caminho de uma chamada, com o login como exemplo:

```
Estação                                     Servidor
TelaLogin                                   AppServidor (publica os módulos na porta 1099)
  └ ConexaoHost.usuarios() ──── RMI ────►     └ UsuarioRemotoProvisorio  (depois: UsuarioRemotoImpl → service → DAO → PostgreSQL)
        .entrar(login, senha)  ◄── UsuarioDTO ou RegraDeNegocioException
```

Onde fica cada peça:

| Peça | Onde | O que faz |
| :--- | :--- | :--- |
| `Rede` | `shared/.../comum/` | Portas (1099 no servidor, 1100 nas estações), nome de cada contrato no registro, IP que a máquina anuncia |
| `XxxRemoto` + `XxxDTO` | `shared/.../<módulo>/` | O contrato: o que a estação pode pedir e o que volta pela rede |
| `AppServidor` | `server/.../servidor/` | Liga o servidor e publica um objeto por contrato (`publicarModulos`) |
| `ServidorRmi` | `server/.../servidor/` | O registro RMI: `publicar(XxxRemoto.class, implementacao)` |
| `XxxRemotoImpl` | `server/.../<módulo>/remoto/` | Recebe a chamada, converte DTO ↔ entidade e chama o service do módulo |
| `ConexaoHost` | `client/.../principal/` | Um método por módulo: é aqui que as telas pegam os contratos |
| `RemotoSobDemanda` | `client/.../principal/` | Procura o servidor na hora da chamada e reconecta se ele for reiniciado |

Andamento da base técnica:

| Passo | O que | Situação |
| :--- | :--- | :--- |
| 1 | Login pela rede (ainda sem banco) | ✅ |
| 2 | Banco no servidor: um `EntityManagerFactory` e uma transação por chamada | a fazer |
| 3 | Avisos do servidor para as estações (callback) | a fazer |
| 4 | Contratos dos módulos do MVP | a fazer |
| 5 | `.jar` e scripts para rodar sem o IntelliJ | a fazer |

### Ligar o seu módulo na rede

Exemplo com Pedidos. Troque `Pedido` pelo seu módulo.

1. **DTO no `shared`:** `coreerp.pedido.PedidoDTO`, um `record` que `implements Serializable`, só com tipos simples (`int`, `String`, `BigDecimal`, `LocalDateTime`, enums, outros DTOs). **Nunca** coloque a entidade do Hibernate num DTO.
2. **Contrato no `shared`:** `coreerp.pedido.PedidoRemoto extends Remote`. Todo método declara `throws RemoteException` e recebe e devolve DTOs. Erro de regra é `RegraDeNegocioException`.
3. **Implementação no `server`:** `coreerp.pedido.remoto.PedidoRemotoImpl implements PedidoRemoto`. Ela converte DTO ↔ entidade e chama o `PedidoService`. A regra de negócio continua no service.
4. **Publicar:** uma linha em `AppServidor.publicarModulos`:
   ```java
   servidor.publicar(PedidoRemoto.class, new PedidoRemotoImpl(...));
   ```
5. **Estação:** um método em `ConexaoHost`:
   ```java
   public static PedidoRemoto pedidos() {
       return remoto(PedidoRemoto.class);
   }
   ```
6. **Tela:** chame `ConexaoHost.pedidos()` dentro de um `SwingWorker` (veja a `TelaLogin`). Mostre a mensagem da `RegraDeNegocioException`. Uma `RemoteException` quer dizer que o servidor está fora do ar.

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

**Abra primeiro o `AppServidor`, depois o `AppCliente`.** Numa máquina só, não precisa configurar nada (a estação procura o servidor em `localhost`). O console do servidor mostra:

```
Servidor do CoreERP no ar.
  IP:     192.168.0.10
  Porta:  1099
  Módulos: UsuarioRemoto
Nas estações: -Dcoreerp.servidor=192.168.0.10
```

Enquanto o login de verdade (M01) não fica pronto, o servidor aceita os usuários de teste `lucas`/`1234`, `leonor`/`1234`, `jose`/`1234` e `admin`/`admin`.

**Em máquinas diferentes** (servidor numa, estação em outra, na mesma rede):

1. Na máquina do servidor, libere a porta **1099** (TCP, entrada) no firewall:
   - Windows (PowerShell como administrador): `netsh advfirewall firewall add rule name="CoreERP servidor" dir=in action=allow protocol=TCP localport=1099`
   - Linux com ufw: `sudo ufw allow 1099/tcp`
2. Rode o `AppServidor` e anote o IP que aparece no console.
3. Na estação, no IntelliJ: **Run > Edit Configurations > AppCliente > Modify options > Add VM options** e coloque `-Dcoreerp.servidor=IP_DO_SERVIDOR`.
4. Rode o `AppCliente` e faça o login.

As opções aceitas:

| Opção | Onde | Para quê |
| :--- | :--- | :--- |
| `-Dcoreerp.servidor=192.168.0.10` | estação | IP do servidor (padrão: `localhost`) |
| `-Dcoreerp.porta=1099` | os dois | Trocar a porta (tem que ser a mesma nos dois lados) |
| `-Djava.rmi.server.hostname=192.168.0.10` | servidor | Forçar o IP anunciado, se o descoberto sozinho estiver errado |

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

**`Tests run: 0` no `mvn clean test`.** Confira se você rodou o comando na pasta raiz (a do pom pai) e se os testes estão em `server/src/test/java` ou `client/src/test/java`, com o nome terminando em `Test`.

**A tela de login diz "Não foi possível falar com o servidor".** Confira, nesta ordem: o `AppServidor` está rodando? O `-Dcoreerp.servidor` da estação tem o IP que o servidor mostrou no console? As duas máquinas estão na mesma rede (`ping IP_DO_SERVIDOR`)? A porta 1099 está liberada no firewall do servidor ([seção 4](#4-rodar-o-projeto))?

**O `AppServidor` não abre: `Port already in use: 1099`.** Já tem um servidor aberto. Pare o anterior no IntelliJ (botão ■ vermelho) e rode de novo.

**O servidor mostra um IP errado** (`127.0.1.1`, ou o IP de Docker, VirtualBox ou VPN). Rode o `AppServidor` com `-Djava.rmi.server.hostname=IP_CERTO` nas VM options, e use esse mesmo IP no `-Dcoreerp.servidor` das estações.

**Erro "O servidor ... não publicou o XxxRemoto".** Falta a linha `servidor.publicar(XxxRemoto.class, ...)` no `AppServidor.publicarModulos` ([Ligar o seu módulo na rede](#ligar-o-seu-módulo-na-rede)).

**Perdi minha branch local.** Se ela está no GitHub:

```bash
git fetch origin && git switch develop-SeuNome
```

**Ver todas as branches:** `git branch -a`.
