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

## Para o professor (entrega de POO)

Versão **15.5.0** (01/12/2026). O que está neste repositório:

| O quê | Onde |
| :--- | :--- |
| Código-fonte, em 3 módulos Maven | `shared/`, `server/` e `client/`, com o `pom.xml` pai na raiz |
| Documentação gerada pelo Javadoc | [`javadoc/index.html`](javadoc/index.html): abra no navegador, depois de extrair o .zip |
| Scripts do banco (PostgreSQL) | `server/src/main/resources/banco/`: `00_reset.sql`, `01_schema.sql` (22 tabelas), `02_testes.sql` e `03_dados.sql` |
| Scripts para rodar sem IDE | `distribuicao/`: `rodar-servidor` e `rodar-estacao`, em `.bat` (Windows) e `.sh` (Linux) |
| Histórico das versões (SemVer) | [`CHANGELOG.md`](CHANGELOG.md) e as tags do repositório |

**Arquitetura em camadas:** a estação (`client`, telas Swing) só conhece o contrato do `shared` (interfaces remotas, DTOs e enums) e chama o servidor por RMI. No `server`, cada área tem as camadas `remoto` (implementa o contrato e converte DTO ↔ entidade), `service` (regras de negócio), `dao` (acesso a dados) e `model` (entidades). Só o servidor acessa o PostgreSQL, pelo Hibernate. Quando algo é gravado, o servidor avisa as estações por callback RMI, e a tela aberta se atualiza sozinha. Os detalhes estão na [seção 1](#1-estrutura-do-projeto).

**Para rodar** (Java 25, Maven 3.9 e PostgreSQL na máquina do servidor):

1. Crie o banco `sabor_magia` e o usuário `erpcore_user` e carregue o `01_schema.sql` e o `03_dados.sql` ([Banco de dados](#banco-de-dados-postgresql)).
2. Defina a senha do usuário `lucas`, o Super Admin ([Primeiro Super Admin](#primeiro-super-admin)).
3. Na pasta raiz, `mvn clean package` roda os 712 testes e monta a pasta `target/CoreERP` com os jars ([Rodar sem o IntelliJ](#rodar-sem-o-intellij)).
4. Abra o servidor com o `rodar-servidor` e cada estação com o `rodar-estacao`, informando o IP que o servidor mostra. Numa máquina só, a estação usa `localhost`.

O Javadoc foi gerado a partir do código da versão 15.5.0, com `mvn javadoc:aggregate -Dshow=package`, que inclui também as classes visíveis só dentro do pacote. Para gerar de novo, rode esse comando na raiz: o resultado sai em `target/site/apidocs`.

---

## Sumário

- [Para o professor (entrega de POO)](#para-o-professor-entrega-de-poo)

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
│   ├── src/main/java/coreerp/servidor/AppServidor.java
│   └── src/main/resources/
│       ├── META-INF/persistence.xml
│       └── banco/   scripts do PostgreSQL: 00_reset, 01_schema, 02_testes, 03_dados
├── client/          telas Swing (design system no pacote visual)
│   └── src/main/java/coreerp/principal/AppCliente.java
├── distribuicao/    scripts rodar-servidor/rodar-estacao (.bat e .sh) e LEIA-ME.txt da pasta que vai para a loja
└── CHANGELOG.md
```

Os scripts do banco ficam no módulo `server`, ao lado do `persistence.xml`, porque só o servidor fala com o PostgreSQL. São 4: `00_reset` apaga tudo, `01_schema` cria as tabelas, `02_testes` confere as regras do banco e desfaz tudo no fim, e `03_dados` carrega os dados de teste. O Java não lê esses arquivos: eles servem para preparar o banco ([seção 4](#banco-de-dados-postgresql)). Os modelos conceitual e lógico, as consultas e as entregas de Banco de Dados ficam só na branch `DataBase`. Quem altera os scripts é o Gustavo, na `DataBase`, e o integrador copia para a `main` ([seção 8](#trazer-os-scripts-da-database)).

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
  └ ConexaoHost.usuarios() ──── RMI ────►     └ UsuarioRemotoImpl → UsuarioService → FuncionarioHibernateDAO → PostgreSQL
        .entrar(login, senha)  ◄── UsuarioDTO ou RegraDeNegocioException
```

Onde fica cada peça:

| Peça | Onde | O que faz |
| :--- | :--- | :--- |
| `Rede` | `shared/.../comum/` | Portas (1099 no servidor, 1100 nas estações), nome de cada contrato no registro, IP que a máquina anuncia |
| `XxxRemoto` + `XxxDTO` | `shared/.../<módulo>/` | O contrato: o que a estação pode pedir e o que volta pela rede |
| `AppServidor` | `server/.../servidor/` | Liga o servidor e publica um objeto por contrato (`publicarModulos`) |
| `ServidorRmi` | `server/.../servidor/` | O registro RMI: `publicar(XxxRemoto.class, implementacao)` |
| `ConfiguracaoBanco` | `server/.../servidor/` | Endereço, usuário e senha do PostgreSQL, lidos de fora do código (`-D`, variável de ambiente ou padrão) |
| `Persistencia` | `server/.../servidor/` | Um `EntityManagerFactory` para o servidor inteiro; `consultar` e `executarEmTransacao` abrem um `EntityManager` por chamada |
| `XxxRemotoImpl` | `server/.../<módulo>/remoto/` | Recebe a chamada, converte DTO ↔ entidade e chama o service do módulo |
| `ConexaoHost` | `client/.../principal/` | Um método por módulo: é aqui que as telas pegam os contratos |
| `RemotoSobDemanda` | `client/.../principal/` | Procura o servidor na hora da chamada e reconecta se ele for reiniciado |
| `TipoMudanca`, `OuvinteDeMudancas`, `NotificacaoRemoto` | `shared/.../comum/` | Os avisos de mudança: a área que mudou, o callback que cada estação exporta e a inscrição no servidor |
| `CentralDeNotificacoes` | `server/.../servidor/` | Guarda as estações inscritas e avisa cada uma numa thread separada; a estação que não responde sai da lista |
| `NotificadorDeMudancas` | `server/.../servidor/` | Envolve os contratos publicados e avisa depois de cada gravação que deu certo (`listar*`, `buscar*`, `verificar*` e `conferir*` são leitura e não avisam) |
| `AssinaturaDeMudancas` | `client/.../principal/` | Exporta o callback da estação na porta 1100, se inscreve no servidor e renova a inscrição a cada 30 segundos (volta sozinha se o servidor reiniciar) |

Andamento da base técnica:

| Passo | O que | Situação |
| :--- | :--- | :--- |
| 1 | Login pela rede (ainda sem banco) | ✅ |
| 2 | Banco no servidor: um `EntityManagerFactory` e uma transação por chamada | ✅ |
| 3 | Avisos do servidor para as estações (callback) | ✅ a tela aberta recarrega sozinha quando outra estação grava algo daquela área (`AreaLogada.moduloInteressado`); o Novo pedido não é interrompido, e a Cozinha continua buscando a cada 10 segundos se o aviso não chegar |
| 4 | Contratos dos módulos do MVP | ✅ |
| 5 | `.jar` e scripts para rodar sem o IntelliJ | ✅ ([Rodar sem o IntelliJ](#rodar-sem-o-intellij)) |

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

### Ligar o seu módulo no banco

O banco de referência é o `server/src/main/resources/banco/01_schema.sql`, que vem da branch `DataBase`: **o Java se ajusta às tabelas, nunca o contrário**. O servidor usa `hibernate.hbm2ddl.auto=validate`, então o Hibernate só **confere** as tabelas e não cria nem altera nada.

1. **Mapeie a entidade** com os nomes de tabela e coluna do `01_schema.sql` (por exemplo `@Table(name = "pedido")`, `@Column(name = "id_cliente")`).
2. **Liste a entidade** no `server/src/main/resources/META-INF/persistence.xml`, com uma linha `<class>coreerp.pedido.model.Pedido</class>`. Classe que não está na lista não é usada.
3. **Use a `Persistencia`** no service: `persistencia.executarEmTransacao(em -> ...)` para gravar e `persistencia.consultar(em -> ...)` para ler. Um service que já recebe um `EntityManagerFactory` (como o `EstoqueInsumoServiceImpl`) recebe `persistencia.fabrica()`. Nunca guarde um `EntityManager` num atributo: o RMI atende cada estação numa thread diferente.
4. **Confira contra o banco de verdade**, com o PostgreSQL da [seção 4](#banco-de-dados-postgresql) pronto:
   ```bash
   mvn clean test -Dcoreerp.banco.testar=true
   ```
   O `PersistenciaPostgresTest` falha com `Schema-validation: missing column [...] in table [...]` se o mapeamento não bater com o banco. Sem o `-Dcoreerp.banco.testar=true`, esses testes são pulados (`Skipped`), para quem não tem o PostgreSQL instalado.

Classes no `persistence.xml` hoje: `Insumo`, `MovimentacaoEstoque`, `Produto`, `ItemReceita` (tabela `receita`), `Adicional`, `Fornecedor`, `TelefoneFornecedor`, `Cliente`, `Endereco`, `TelefoneCliente`, `Pedido`, `ItemPedido`, `Personalizacao` (tabela `personalizacao_item`), `Pagamento`, `Setor`, `Cargo`, `Funcionario`, `TelefoneFuncionario`, `LogAuditoria`, `ContaPagar` (tabela `despesa`) e `Entrega`. A `ItemReceita` e a `Personalizacao` não são entidades com identificador próprio: são gravadas junto com o produto e com o item do pedido. A personalização (RN07) guarda o ingrediente acrescentado, com o preço da época já somado no `preco_venda`, ou o tirado da ficha, sem custo; o `adicional` é o cardápio de onde vem a porção e o preço do que é acrescentado.

---

## 2. Pré-requisitos

- Git
- **JDK 25**
- **Maven 3.9** ou mais novo (o IntelliJ já traz um embutido)
- IntelliJ IDEA (ou outra IDE com suporte a Maven)
- PostgreSQL, na máquina que roda o servidor com o banco ([seção 4](#banco-de-dados-postgresql))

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
  Banco:  PostgreSQL 18.6 em jdbc:postgresql://localhost:5432/sabor_magia (usuário erpcore_user, senha do arquivo de senhas)
  Parâmetros: /home/loja/.coreerp/parametros.properties
  Cópias: /home/loja/CoreERP/copias, todo dia às 02:00 (a próxima em 6 h 12 min)
  Módulos: UsuarioRemoto, GestaoDeUsuariosRemoto, PedidoRemoto, PagamentoRemoto, ParametroRemoto, ProdutoRemoto, ClienteRemoto, FinanceiroRemoto, EntregaRemoto, DashboardRemoto, FornecedorRemoto, InsumoRemoto, ComprasRemoto, ImportacaoRemoto, RelatorioRemoto, FiscalRemoto, LgpdRemoto, BackupRemoto, NotificacaoRemoto
Nas estações: -Dcoreerp.servidor=192.168.0.10
```

Sem o PostgreSQL, o servidor abre assim mesmo: aparece um `AVISO:` com o motivo e a linha `Banco:  NÃO conectado`, e só os módulos que não usam o banco ficam disponíveis. Todos os módulos publicados usam o banco: **sem ele, ninguém entra nas estações**.

O login confere os funcionários da tabela `funcionario`. O `03_dados.sql` traz as 3 pessoas da loja (José, Leonor e Lucas). Na primeira vez, defina a senha do Lucas, que é o Super Admin ([Primeiro Super Admin](#primeiro-super-admin)); ele redefine a senha dos outros e cadastra funcionários novos no menu **RH**, que só o Super Admin vê.

**Em máquinas diferentes** (servidor numa, estação em outra, na mesma rede):

1. Na máquina do servidor, libere a porta **1099** (TCP, entrada) no firewall:
   - Windows (PowerShell como administrador): `netsh advfirewall firewall add rule name="CoreERP servidor" dir=in action=allow protocol=TCP localport=1099`
   - Linux com ufw: `sudo ufw allow 1099/tcp`
   - Em cada estação, libere a porta **1100** do mesmo jeito (`localport=1100`, `sudo ufw allow 1100/tcp`): é por ela que o servidor avisa a estação de que algo mudou. Sem ela, a estação funciona, mas só atualiza a tela ao trocar de módulo (a Cozinha, a cada 10 segundos)
2. Rode o `AppServidor` e anote o IP que aparece no console.
3. Na estação, no IntelliJ: **Run > Edit Configurations > AppCliente > Modify options > Add VM options** e coloque `-Dcoreerp.servidor=IP_DO_SERVIDOR`.
4. Rode o `AppCliente` e faça o login.

As opções aceitas:

| Opção | Onde | Para quê |
| :--- | :--- | :--- |
| `-Dcoreerp.servidor=192.168.0.10` | estação | IP do servidor (padrão: `localhost`) |
| `-Dcoreerp.porta=1099` | os dois | Trocar a porta (tem que ser a mesma nos dois lados) |
| `-Dcoreerp.porta.estacao=1100` | estação | Porta em que a estação recebe os avisos do servidor. Com duas estações na mesma máquina, a segunda usa uma porta livre sozinha |
| `-Dcoreerp.zoom=2` | estação | Escala das telas (1 a 4). Sem ela, a estação escolhe sozinha pela resolução: amplia em 2× (ou mais) quando a tela tem pelo menos o dobro de 1440 × 900 e o sistema não amplia (ex.: Linux com tela 4K). `1` desliga |
| `-Djava.rmi.server.hostname=192.168.0.10` | os dois | Forçar o IP anunciado, se o descoberto sozinho estiver errado (na estação, é o IP para onde o servidor manda os avisos) |
| `-Dcoreerp.banco.url=jdbc:postgresql://localhost:5432/sabor_magia` | servidor | Endereço do banco (esse é o padrão) |
| `-Dcoreerp.banco.usuario=erpcore_user` | servidor | Usuário do banco (esse é o padrão) |
| `-Dcoreerp.banco.senha=...` | servidor | Senha do banco. Prefira o arquivo de senhas (abaixo), para a senha não ficar na configuração do IntelliJ |
| `-Dcoreerp.parametros=C:\CoreERP\parametros.properties` | servidor | Arquivo dos parâmetros do M12: o percentual do sinal, o valor da grande encomenda, as taxas de cada forma de pagamento e os dados da loja (chaves `loja.*`: nome, CNPJ, telefone, endereço, regime, imposto estimado, margem mínima e capacidade diária da cozinha) (padrão: `.coreerp/parametros.properties` na pasta do usuário). Só é criado quando o gerente muda um parâmetro ou a aba Loja; sem ele, valem os padrões (sinal de 50% em toda encomenda, as taxas padrão, imposto de 6%, margem mínima de 55% e até 10 encomendas por dia) |
| `-Dcoreerp.copias=D:\CoreERP\copias` | servidor | Pasta das cópias de segurança do banco (padrão: `CoreERP/copias` na pasta do usuário). Ficam as 7 mais recentes ([Cópia de segurança](#cópia-de-segurança)) |
| `-Dcoreerp.copias.hora=23:30` | servidor | Hora da cópia diária automática (padrão: `02:00`). O servidor precisa estar ligado nessa hora |
| `-Dcoreerp.impressora="ELGIN i9"` | estação | Nome da impressora térmica da Cozinha, como o sistema mostra. A comanda vai em ESC/POS e sai sozinha ao iniciar a produção. Sem ela, a comanda é salva em arquivo |
| `-Dcoreerp.comandas=C:\CoreERP\comandas` | estação | Pasta das comandas salvas quando não há impressora (padrão: `CoreERP/comandas` na pasta do usuário): o `.bin` com os bytes ESC/POS e o `.txt` para ler |

Cada opção do banco também pode vir de uma variável de ambiente: `COREERP_BANCO_URL`, `COREERP_BANCO_USUARIO` e `COREERP_BANCO_SENHA`. A opção `-D` vale mais que a variável.

### Rodar sem o IntelliJ

Para a apresentação e para as máquinas da loja, que não têm o IntelliJ nem o Maven, gere a pasta de distribuição (na pasta raiz):

```bash
mvn clean package
```

Precisa terminar em `BUILD SUCCESS` (os testes rodam antes). A pasta pronta fica em `target/CoreERP/`:

```
target/CoreERP/
├── LEIA-ME.txt                       passo a passo para quem vai rodar
├── rodar-servidor.bat / .sh          abre o servidor (pede a senha do banco ou usa o arquivo de senhas)
├── rodar-estacao.bat / .sh           abre uma estação (pede o IP do servidor)
├── servidor/coreerp-servidor.jar     + servidor/lib/ (shared, Hibernate, driver do PostgreSQL...)
├── estacao/coreerp-estacao.jar       + estacao/lib/ (shared e FlatLaf)
└── banco/                            os 4 scripts do PostgreSQL
```

Copie a pasta `CoreERP` inteira para cada computador (pendrive ou rede). Cada um precisa do **Java 25**; o servidor precisa também do PostgreSQL com o banco criado ([Banco de dados](#banco-de-dados-postgresql)). No Windows, é só dar dois cliques no `.bat`; no Linux, `bash rodar-servidor.sh` e `bash rodar-estacao.sh`. A estação aceita o IP direto: `rodar-estacao.bat 192.168.0.10`.

As opções da tabela acima vão na variável `COREERP_OPCOES`, definida antes de abrir o script (ex.: no cmd, `set COREERP_OPCOES=-Dcoreerp.zoom=2`). A senha do banco pode vir de `COREERP_BANCO_SENHA` ou do arquivo de senhas; com ela definida, o script não pergunta. Os jars não guardam a senha.

Os `.jar` podem ser abertos sem os scripts, com `java -jar coreerp-servidor.jar` (dentro de `servidor/`) e `java -Dcoreerp.servidor=IP -jar coreerp-estacao.jar` (dentro de `estacao/`): as bibliotecas de `lib/` estão listadas no manifesto de cada jar, por isso a pasta `lib/` tem que ficar ao lado dele.

### Banco de dados (PostgreSQL)

Só a máquina do **servidor** precisa do PostgreSQL: as estações nunca falam com o banco. Use sempre os mesmos nomes: banco `sabor_magia` e usuário `erpcore_user`.

**Linux (Debian/Ubuntu):**

```bash
sudo apt update && sudo apt install -y postgresql
sudo -u postgres createuser --pwprompt erpcore_user && sudo -u postgres createdb --owner=erpcore_user sabor_magia
```

**Windows:** instale pelo instalador de [postgresql.org/download](https://www.postgresql.org/download/windows/) (ele pede a senha do usuário `postgres`). Depois, no **SQL Shell (psql)** entrando como `postgres`:

```sql
CREATE USER erpcore_user WITH PASSWORD 'escolha-uma-senha';
CREATE DATABASE sabor_magia OWNER erpcore_user;
```

**Arquivo de senhas** (assim a senha não fica no código nem no IntelliJ). Uma linha `localhost:5432:sabor_magia:erpcore_user:SUA_SENHA` no arquivo:

- Linux: `~/.pgpass`, depois `chmod 600 ~/.pgpass`;
- Windows: `%APPDATA%\postgresql\pgpass.conf` (crie a pasta `postgresql` se não existir).

**Tabelas e dados de teste**, com os scripts de `server/src/main/resources/banco/` (na pasta do projeto, com a sua branch atualizada com a `main`):

```bash
psql -h localhost -U erpcore_user -d sabor_magia -v ON_ERROR_STOP=1 -f server/src/main/resources/banco/01_schema.sql && psql -h localhost -U erpcore_user -d sabor_magia -v ON_ERROR_STOP=1 -f server/src/main/resources/banco/03_dados.sql
```

No Windows, o `psql` fica em `C:\Program Files\PostgreSQL\18\bin` (troque o 18 pela sua versão): coloque essa pasta no `PATH` ou rode o comando pelo **Git Bash** com o caminho completo. Para começar do zero, rode antes o `server/src/main/resources/banco/00_reset.sql` do mesmo jeito. Conferir: `psql -h localhost -U erpcore_user -d sabor_magia -c '\dt'` precisa listar 22 tabelas.

### Primeiro Super Admin

O `03_dados.sql` traz as 3 pessoas da loja, como no escopo (seção 1.1 e RN01):

| Login | Quem | Papel |
| :--- | :--- | :--- |
| `jose` | José, produção e estoque | Operacional |
| `leonor` | Leonor, atendimento (auxilia na produção) | Operacional |
| `lucas` | Lucas, administração (acumula Administrativo e Super Admin) | Super Admin |

As senhas de teste do script não são divulgadas, e só o Super Admin redefine senhas (RN01). Por isso a senha do Lucas é definida direto no banco, uma vez só. Troque `escolha-uma-senha` por uma senha de pelo menos 8 caracteres e rode no **terminal** (no Windows, pelo **Git Bash**):

```bash
psql -h localhost -U erpcore_user -d sabor_magia -v ON_ERROR_STOP=1 -v senha='escolha-uma-senha' <<'SQL'
UPDATE funcionario SET senha_hash = encode(sha256(convert_to(:'senha', 'UTF8')), 'hex')
WHERE login = 'lucas' AND papel_acesso = 'SUPER_ADMIN';
SQL
```

O `psql` precisa responder `UPDATE 1`. Depois:

1. Abra o servidor e uma estação e entre com `lucas` e a senha escolhida.
2. Em **Configurações › Usuários e papéis**, clique em **Redefinir senha** na sua linha. A senha passa a ser guardada em PBKDF2, que é mais seguro que o SHA-256 do comando acima.
3. Redefina também a senha do José e a da Leonor.

Funcionários novos entram pelo menu **RH › Cadastrar funcionário** (ou por **Cadastrar usuário**, na aba de usuários, que abre o mesmo formulário). O formulário pede os dados do RF20 (nome, CPF, e-mail, nascimento, admissão, setor, cargo, dependentes e telefones) e o acesso ao sistema: login, papel e senha inicial. Na lista do RH, **Editar** muda os dados pessoais e trabalhistas; o papel e a senha continuam mudando em **Configurações › Usuários e papéis**. O item **RH** só aparece para o Super Admin, e o servidor recusa a lista, o cadastro e a edição de qualquer outro papel (RN01).

Num banco antigo, carregado antes da v13.4.1, os funcionários vêm com papéis antigos (`PRODUCAO`, `GERENTE`...) e aparecem como **Sem papel válido**. Recarregue o banco do zero (`00_reset.sql`, `01_schema.sql` e `03_dados.sql`, como acima) e defina a senha do Lucas de novo.

**Na v15.0.0 o schema mudou** (`pedido.data_hora_entrega` e as colunas novas da `despesa`): um banco carregado antes dela não abre o servidor (`Schema-validation: missing column`). Recarregue do zero, como acima, e defina as senhas de novo.

**Na v15.5.0 entraram as tabelas `adicional` e `personalizacao_item`** (RN07): um banco carregado antes dela não abre o servidor (`Schema-validation: missing table`). Recarregue do zero, como acima, ou, para manter os dados, rode no `psql` só os dois `CREATE TABLE` delas e o índice `idx_personalizacao_insumo`, copiados do `01_schema.sql`, e o `INSERT INTO adicional` do `03_dados.sql`.

### Cópia de segurança

O servidor copia o banco sozinho todo dia às 02:00 (RNF05), com o `pg_dump`, e guarda as 7 cópias mais recentes em `CoreERP/copias`, na pasta do usuário que roda o servidor (as opções `-Dcoreerp.copias` e `-Dcoreerp.copias.hora` trocam a pasta e a hora). O Super Admin vê as cópias e faz uma na hora em **Configurações › Cópia de segurança**; a cópia feita por ali vai para o log de auditoria.

- O `pg_dump` vem com o PostgreSQL. No Windows, coloque `C:\Program Files\PostgreSQL\18\bin` no `PATH` antes de abrir o servidor; sem ele, a cópia falha com "pg_dump não foi encontrado no servidor".
- A senha é a mesma do servidor: a digitada no `rodar-servidor` (vai para o `pg_dump` sem aparecer na linha de comando) ou a do arquivo de senhas.
- **Mídia externa criptografada:** uma vez por dia, copie a cópia mais recente para um pendrive ou HD externo criptografado (BitLocker no Windows, LUKS no Linux). Uma cópia que fica só no servidor se perde junto com ele.
- **Restauração (testar uma vez por mês):** crie um banco vazio e restaure nele a cópia, sem mexer no `sabor_magia`:

```bash
createdb -h localhost -U erpcore_user sabor_magia_teste && pg_restore -h localhost -U erpcore_user -d sabor_magia_teste --no-owner CAMINHO_DA_COPIA.dump
```

Confira com `psql -h localhost -U erpcore_user -d sabor_magia_teste -c 'SELECT count(*) FROM pedido'` e apague depois com `dropdb -h localhost -U erpcore_user sabor_magia_teste`. Para voltar de verdade, restaure do mesmo jeito no `sabor_magia` vazio (depois do `00_reset.sql`).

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
| `DataBase` | Gustavo | Entregas de Banco de Dados (modelos e scripts). Os scripts que rodam o servidor estão na `main`, em `server/src/main/resources/banco/` |

**Regras:**

- Cada um trabalha **só na própria branch**.
- **Ninguém dá push direto na `main`.** Quando a sua parte estiver pronta, avise o integrador ou abra um Pull Request para a `main`.
- **Só o integrador cria tags** de versão.
- `ES2` e `DataBase` não têm o código Java: **ninguém faz merge delas**, nem na `main`, nem na sua branch. Um `git merge origin/DataBase` dá conflito no `README.md` e espalha as entregas de BD na raiz do projeto.
- Os scripts da `DataBase` chegam até você pela `main`, em `server/src/main/resources/banco/`. O integrador copia esses scripts ([seção 8](#trazer-os-scripts-da-database)). O Gustavo continua trabalhando na `DataBase` como sempre e avisa o integrador quando o schema mudar.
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

### Trazer os scripts da `DataBase`

O histórico da `DataBase` entrou na `main` uma vez, na v7.2.0 (merge de subárvore). Daí em diante, a `DataBase` **não é mais mergeada**: o integrador copia só os 4 scripts para `server/src/main/resources/banco/`. Na pasta do projeto, num terminal com Git (no Windows, o Git Bash):

```bash
git switch main && git pull && git fetch origin && D=modelagem/03-fisico && git checkout origin/DataBase -- $D/00_reset.sql $D/01_schema.sql $D/02_testes.sql $D/03_dados.sql && git mv -f $D/*.sql server/src/main/resources/banco/ && rmdir $D modelagem && git status --short
```

O `git status` mostra `M` só nos scripts que o Gustavo mudou. Se não mostrar nada, a `main` já está igual à `DataBase`. Se o Gustavo criar um script novo (por exemplo `05_parametros.sql`), acrescente o caminho dele no `git checkout`. Se um caminho não existir mais na `DataBase`, o `git checkout` para com `pathspec ... did not match` e nada é copiado.

Se o schema mudou, recarregue o banco ([seção 4](#banco-de-dados-postgresql)) e rode `mvn clean test -Dcoreerp.banco.testar=true`: o `PersistenciaPostgresTest` mostra qual entidade deixou de bater com as tabelas. Faça o commit dos scripts (`git commit -m 'feat: ...'`) e decida a versão pelo passo 2 acima: tabela ou coluna nova é `feat`; tabela ou coluna que some ou muda de nome, e quebra o mapeamento de alguém, é `feat!`.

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

**Uma estação não atualiza sozinha quando a outra grava.** Confira se a porta 1100 está liberada no firewall da estação ([seção 4](#4-rodar-o-projeto)). Se a estação tem mais de uma placa de rede (VPN, Docker, VirtualBox), abra-a com `-Djava.rmi.server.hostname=IP_DA_ESTACAO` (nos scripts, em `COREERP_OPCOES`).

**O `AppServidor` não abre: `Port already in use: 1099`.** Já tem um servidor aberto. Pare o anterior no IntelliJ (botão ■ vermelho) e rode de novo.

**O servidor mostra um IP errado** (`127.0.1.1`, ou o IP de Docker, VirtualBox ou VPN). Rode o `AppServidor` com `-Djava.rmi.server.hostname=IP_CERTO` nas VM options, e use esse mesmo IP no `-Dcoreerp.servidor` das estações.

**O login diz "Usuário ou senha inválidos" para todo mundo.** O banco ainda não tem usuário com senha conhecida: defina a senha do Lucas ([Primeiro Super Admin](#primeiro-super-admin)). Se o console do servidor mostra `AVISO: nenhum Super Admin no banco`, o banco foi carregado antes da v13.4.1: recarregue os scripts do zero.

**Erro "O servidor ... não publicou o XxxRemoto".** Falta a linha `servidor.publicar(XxxRemoto.class, ...)` no `AppServidor.publicarModulos` ([Ligar o seu módulo na rede](#ligar-o-seu-módulo-na-rede)).

**O servidor mostra `Banco:  NÃO conectado`.** O `AVISO:` logo acima diz o motivo:

- `Connection refused`: o PostgreSQL não está rodando. Linux: `sudo systemctl start postgresql`; Windows: inicie o serviço `postgresql` em **Serviços**.
- `password authentication failed` ou `no password was provided`: senha errada ou faltando. Confira o arquivo de senhas ([seção 4](#banco-de-dados-postgresql)) ou passe `-Dcoreerp.banco.senha`.
- `database "sabor_magia" does not exist`: crie o banco ([seção 4](#banco-de-dados-postgresql)).
- `Schema-validation: missing column [X] in table [Y]` (ou `missing table`): uma entidade do `persistence.xml` não bate com o banco. Ajuste o mapeamento ao `01_schema.sql` ([Ligar o seu módulo no banco](#ligar-o-seu-módulo-no-banco)).

**Alguém fez `git merge origin/DataBase` e deu conflito no `README.md`, ou apareceram `modelagem/` e `entregas/` na raiz.** A `DataBase` não é mais mergeada. Desfaça com `git merge --abort` (ou `git reset --hard ORIG_HEAD`, se o commit já foi feito e ainda não teve push) e copie os scripts como na [seção 8](#trazer-os-scripts-da-database).

**Perdi minha branch local.** Se ela está no GitHub:

```bash
git fetch origin && git switch develop-SeuNome
```

**Ver todas as branches:** `git branch -a`.
