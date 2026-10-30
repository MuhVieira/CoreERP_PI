# CoreERP — Visão geral do sistema

Documento de referência do grupo: **como o CoreERP funciona e por quê**. Leia antes da reunião de arquitetura e consulte sempre que bater uma dúvida.

> **Como ler**
> - Nenhum de nós é especialista em Java, então cada termo técnico é explicado. As tecnologias têm uma explicação completa na **seção 9 (Base teórica)**, e os termos menores estão no **Glossário (seção 14)**.
> - _(a definir na reunião)_ marca o que ainda depende do grupo. Esses pontos estão no checklist `docs/reuniao/checklist-arquitetura.md`.
> - **Fontes:**
>   - `docs/guia/PI_3_Sem_2026_2.docx`: orientação do PI
>   - `docs/POO-estruturaSugerida/POO.pdf`: orientação de arquitetura de POO, confirmada com o Prof. Furgeri
>   - Branch `ES2`: escopo vigente e priorização

---

## 1. O que é o CoreERP

**ERP** (_Enterprise Resource Planning_, "planejamento dos recursos da empresa") é um sistema que junta num lugar só as áreas de uma empresa: vendas, estoque, financeiro, pessoal.

O CoreERP é um ERP **desktop** (instalado no computador, não é site) para pequenos comércios de alimentação. O **cliente piloto** é a **Sabor e Magia**, uma confeitaria. Hoje lá:
- os pedidos chegam por WhatsApp e são anotados num caderno;
- o estoque é controlado "de cabeça";
- não se sabe o lucro real de cada pedido.

**Diferenciais do projeto:**

| ID | Diferencial | Em uma frase |
| :--- | :--- | :--- |
| D1 | Compras guiadas | Olha os pedidos futuros e as receitas e avisa o que comprar, e até quando |
| D2 | Motor de regras configurável | A loja muda regras (ex.: % de sinal) sem mexer no código |
| D3 | Margem real por pedido | Lucro de cada pedido descontando insumos, taxas, entrega e imposto |
| D4 | Personalização até a cozinha | "Sem morango" muda o preço, o estoque e a comanda ao mesmo tempo |

**Quem usa:** Lucas (dono, Administrativo), Leonor (atendimento) e José (produção/cozinha).

---

## 2. Como o sistema roda

O sistema roda **só na rede local** da loja (o roteador da própria loja), **sem internet** e **sem hospedagem** externa. Ele é dividido em **3 máquinas**:

```
   MÁQUINA 1: CLIENTE              MÁQUINA 2: HOST                   MÁQUINA 3: BANCO
 (onde o usuário trabalha)      (o "cérebro" do sistema)          (onde os dados ficam)
┌───────────────────────┐      ┌──────────────────────────┐      ┌──────────────────┐
│ Telas Swing (view)    │ rede │ Services (regras)        │ rede │ PostgreSQL       │
│ Controllers           │─────►│ DAOs (acesso a dados)    │─────►│   ou MySQL       │
│                       │◄─────│ Motor de regras (D2)     │◄─────│ (a definir)      │
│                       │ DTOs │ Servidor de comunicação  │ JDBC │                  │
└───────────────────────┘      └──────────────────────────┘      └──────────────────┘
  Pode haver várias             Só existe um. Guarda a            Só o Host acessa
  (balcão, cozinha, gestão)     senha do banco
```

| Máquina | O que roda | Quem acessa |
| :--- | :--- | :--- |
| **Cliente** (estação) | As telas e os controllers. Não tem regra de negócio e não conhece o banco | O usuário da loja |
| **Host** (servidor) | As regras de negócio, o acesso ao banco e o servidor de comunicação | Só as estações, pela rede |
| **Banco** | O banco de dados relacional | Só o Host |

**Por que separar assim:**
- **A senha do banco fica só no Host.** Se ela ficasse em cada estação, qualquer pessoa com acesso a uma estação poderia ler ou apagar o banco inteiro.
- **A regra de negócio roda num lugar só.** Se uma regra mudar, só o Host precisa ser atualizado. Se as regras rodassem nas estações, seria preciso reinstalar todas, e uma estação desatualizada aplicaria a regra antiga.
- **É o argumento técnico do documento de arquitetura de POO.**

> **Na loja de verdade**, o Host e o Banco podem ficar no mesmo computador (o escopo prevê um computador que "atua também como servidor"). **Na apresentação**, usamos 3 máquinas para mostrar a separação.

> **Alternativa descartada:** as estações acessarem o banco direto. É mais simples, mas a senha do banco ficaria em cada estação e as regras rodariam em todas elas.

---

## 3. Camadas e projeto Maven

### 3.1 As camadas

Uma **camada** é um grupo de classes com **uma responsabilidade só**. Uma camada só conversa com a vizinha.

A analogia é a própria confeitaria:

| Camada | Na confeitaria | No sistema | Máquina |
| :--- | :--- | :--- | :--- |
| **View** (tela) | O balcão e o cardápio que o cliente vê | Janelas Swing: mostram dados e recebem cliques | Cliente |
| **Controller** | A atendente: anota o pedido e leva para dentro | Recebe o clique da tela, monta o DTO e chama o service | Cliente |
| **Service** | A chefe de cozinha: decide o que pode e o que não pode | Regras de negócio (ex.: "sem 50% de sinal, não vai para a cozinha") | Host |
| **DAO** | O estoquista: busca e guarda na despensa | Lê e grava no banco com SQL | Host |
| **Banco** | A despensa | Tabelas com os dados | Banco |

**O que viaja entre elas:**
- **DTO** (_Data Transfer Object_, "objeto de transferência de dados"): um "envelope" só com dados, sem regra, que atravessa a rede entre o Cliente e o Host.
- **Entidade:** a classe que representa uma tabela do banco (ex.: `Cliente`). Ela fica no Host.

**Regras de dependência** (quem pode usar quem):
```
view → controller → (rede) → service → dao → banco
```
- ✅ A view usa o controller; o controller usa a interface do service; o service usa o DAO.
- ❌ **A view nunca importa o DAO**, nem uma classe do banco. Isso dá para conferir pelos `import` no topo de cada arquivo.
- ❌ O Cliente nunca abre conexão com o banco.

### 3.2 O projeto Maven em 3 módulos

O **Maven** (seção 9.3) organiza o projeto em **3 módulos**. Cada um vira um **JAR** (um arquivo executável do Java):

```
CoreERP_PI/
├── pom.xml                 ← "pom pai": lista os 3 módulos
├── shared/                 ← usado pelos dois lados
│   └── DTOs, interfaces dos services, exceções
├── server/                 ← roda no Host  (depende do shared)
│   └── implementação dos services, DAOs, ConnectionFactory, motor de regras, servidor
└── client/                 ← roda nas estações  (depende do shared)
    └── telas (view) e controllers
```

O `shared` é o **contrato** entre o Cliente e o Host: os dois lados enxergam as mesmas interfaces e os mesmos DTOs. O `client` **não depende** do `server`, e é o Maven que garante a regra "a view não conhece o DAO". Se alguém tentar importar um DAO numa tela, o código nem compila.

Dentro de cada módulo, os pacotes ficam organizados por funcionalidade _(a definir na reunião)_, por exemplo `org.example.cliente`, `org.example.pedido`.

---

## 4. Uma operação de ponta a ponta: "salvar um cliente"

| # | Máquina | Camada | O que acontece |
| :--- | :--- | :--- | :--- |
| 1 | Cliente | View | Leonor preenche nome e telefone e clica em **Salvar** |
| 2 | Cliente | View | A tela chama o controller dentro de um **`SwingWorker`**, para a tela não congelar enquanto espera a rede (seção 9.7) |
| 3 | Cliente | Controller | Monta um `ClienteDTO` com os dados e chama `clienteService.salvar(dto)` |
| 4 | rede | — | O DTO é **serializado** (vira bytes), viaja até o Host e volta a ser objeto (seção 9.8) |
| 5 | Host | Service | Aplica as regras: telefone preenchido? já existe cliente com esse telefone (RN09)? |
| 6 | Host | DAO | Converte o DTO em entidade `Cliente` e faz o `INSERT` com **`PreparedStatement`** (seção 9.5) |
| 7 | Banco | — | Grava a linha na tabela `cliente` |
| 8 | volta | — | O Host devolve o DTO com o `id` gerado, ou uma **exceção** com a mensagem de erro |
| 9 | Cliente | View | O `SwingWorker` termina: a tela mostra "Cliente salvo" ou a mensagem de erro num `JOptionPane` |

Todos os módulos seguem esse mesmo caminho. O documento de POO chama isso de **fatia vertical**: uma funcionalidade completa, da tela ao banco. A primeira fatia vira o padrão para as outras.

---

## 5. Módulos e duplas

**MVP** (_Minimum Viable Product_, "produto mínimo viável") é a menor versão do sistema que já resolve o problema principal. É o que vai rodar na apresentação. O resto entra no projeto escrito como "Oportunidades de melhoria".

| Módulo | O que faz | Tela | Dupla | Situação |
| :--- | :--- | :---: | :--- | :--- |
| M01 Acesso e papéis | Login e os 3 papéis (Operacional, Administrativo, Super Admin) | 1 | 3 · Guilherme e Thiago | MVP (auditoria fica como melhoria) |
| M02 Dashboard | Faturamento, lucro bruto, gastos e lucro líquido | 2 | 3 · Guilherme e Thiago | MVP (relatórios ficam como melhoria) |
| M03 Estoque e fichas técnicas | Insumos, produtos, receitas e baixa automática do estoque | 3 | 2 · Jefferson e Gustavo | MVP |
| — Fornecedores | Cadastro simples, usado pelo financeiro e pelo D1 | — | 2 · Jefferson e Gustavo | MVP |
| M04 Clientes e CRM | Cadastro e cliente recorrente identificado pelo telefone | 4 | 1 · Lucas e Murilo | MVP |
| M05 Pedidos, agenda e cozinha | Pedido, fluxo de status, agenda e comanda (em tela/PDF) | 5 | 1 · Lucas e Murilo | MVP |
| M06 Pagamentos e taxas | Pagamentos, sinal, saldo devedor e taxa da maquininha | 5 | 1 · Lucas e Murilo | MVP |
| M07 Logística | Entregador e custo de entrega | — | 1 · Lucas e Murilo | Melhoria |
| M08 Financeiro | Contas a pagar e a receber, fluxo de caixa | 8 | 3 · Guilherme e Thiago | MVP |
| M09 Fiscal e contábil | NF-e/NFC-e e estimativa de tributos | 7 | 3 · Guilherme e Thiago | Melhoria |
| M10 RH e DP | Cadastro de colaboradores (sem calcular a folha) | 6 | 3 · Guilherme e Thiago | Melhoria |
| M11 Compras guiadas (D1) | Lista de compras a partir dos pedidos futuros | — | 2 · Jefferson e Gustavo | Se der tempo |
| M12 Motor de regras (D2) | Parâmetros configuráveis | — | 3 · Guilherme e Thiago | MVP (versão mínima) |

A **Dupla 3** também monta a **base técnica**: o `pom.xml` pai, a `ConnectionFactory`, o servidor de comunicação e a janela principal com o menu.

---

## 6. Fluxo do pedido

É o caminho principal do sistema, e passa por quase todos os módulos:

```
 [M04] Cliente  ─►  [M05] Pedido registrado
                        │  status: Aguardando Pagamento/Aprovação
                        │  [M06] registra o sinal ── RN02: grande encomenda exige ≥ 50% (valor vem do M12)
                        ▼
                    Em Produção ── RN03: [M03] baixa o estoque pela ficha técnica
                        │          RN10: falta insumo? alerta e pede confirmação (não bloqueia)
                        │          RF10: comanda para a cozinha (tela/PDF)
                        ▼
                    Pronto ─► Em Rota (retirada no balcão pula esta etapa) ─► Concluído
                                                                    RN04: só com saldo zero,
                                                                    ou com exceção registrada
                                                                    por um Administrativo
 Cancelado: a qualquer momento ── RN08: depois de "Em Produção", exige registrar a perda

 [M06] pagamentos ─► [M08] contas a receber e fluxo de caixa ─► [M02] dashboard
```

| Regra | Onde fica no código |
| :--- | :--- |
| RN02 sinal mínimo | Service de pedido (Host), lendo o parâmetro do M12 |
| RN03 gatilho da baixa | Service de pedido, chamando o service de estoque |
| RN04 saldo devedor | Service de pagamento: saldo = total − pagamentos |
| RN08 cancelamento | Service de pedido |

Todas as regras ficam **no Host**, nunca na tela.

---

## 7. Contratos entre os módulos

Um **contrato** é uma **interface** Java no módulo `shared` (seção 9.2). Ela diz **o que** um módulo oferece, sem dizer **como** faz. Assim uma dupla pode programar usando o módulo da outra antes de ele ficar pronto.

Os nomes abaixo são sugestões _(a definir na reunião)_:

| Contrato (interface no `shared`) | Quem implementa | Quem usa | Para quê |
| :--- | :--- | :--- | :--- |
| `ProdutoService` | Dupla 2 | Dupla 1 | Listar os produtos para montar o pedido |
| `EstoqueService` (baixa por pedido) | Dupla 2 | Dupla 1 | RN03 e RN10, quando o pedido entra em produção |
| `ParametroService` | Dupla 3 | Dupla 1 | % de sinal e critério de grande encomenda (RN02) |
| `UsuarioService` / login | Dupla 3 | Todos | Saber quem está logado e qual é o papel (RN01) |
| `PedidoService`, `PagamentoService` | Dupla 1 | Dupla 3 | Contas a receber e dashboard |
| `FornecedorService` | Dupla 2 | Dupla 3 | Contas a pagar |

---

## 8. Regras configuráveis (D2)

Há dois tipos de regra:

| Tipo | Exemplo | Onde fica | Para mudar |
| :--- | :--- | :--- | :--- |
| **Regra fixa** | "A baixa de estoque acontece em Em Produção" | No código, no service | Alterar o código e atualizar o Host |
| **Regra configurável** | "Sinal mínimo de 50%" | No banco, como dado (tabela de parâmetros) | Só alterar o dado, numa tela do sistema |

O **motor de regras** é o código que lê esses parâmetros e os aplica. Ele **roda no Host**, para que todas as estações apliquem a mesma regra. No MVP, ele é uma tabela de parâmetros e um `ParametroService`.

---

## 9. Base teórica das tecnologias

Cada tecnologia segue o mesmo roteiro: **o que é → analogia → por que usamos → exemplo → armadilhas**. Os exemplos de código são só para ilustrar, não para copiar.

### 9.1 Java e versões (JDK, LTS)

- **O que é:** Java é a linguagem do projeto. O **JDK** (_Java Development Kit_) é o pacote que compila e roda Java. Sai uma versão nova a cada 6 meses.
- **LTS** (_Long-Term Support_, "suporte de longo prazo"): algumas versões recebem correções por anos. As LTS atuais são a **21** e a **25**. As outras, como a **26** que está hoje no `pom.xml`, deixam de receber correções quando sai a seguinte.
- **Por que importa:** **todas as máquinas precisam da mesma versão.** Se um JAR compilado em Java 26 for rodar numa máquina com Java 25, ele não abre.
- **Decisão:** qual versão usar _(a definir na reunião; a recomendação é a 25, LTS)_.

### 9.2 Conceitos de OO que vamos usar

São a base do relatório "conceitos de OO aplicados" que POO pede.

| Conceito | O que é | Onde aparece no CoreERP |
| :--- | :--- | :--- |
| **Classe / objeto** | A classe é a "forma"; o objeto é o "bolo" feito com ela | `Cliente` é a classe; o cliente "Maria" é um objeto |
| **Encapsulamento** | Atributos `private`; acesso só por métodos que validam | `Pedido` não deixa alterar o status para um valor inválido |
| **Interface** | Um contrato: lista métodos sem implementá-los | `ClienteService` no `shared`, `ClienteDAO` |
| **Polimorfismo** | Usar a interface sem saber qual classe está por trás | O controller usa `ClienteService`, que na verdade é um objeto remoto que está no Host |
| **Herança** | Uma classe "é um tipo de" outra | Exceções próprias que herdam de `Exception` |
| **Exceção** | Um objeto que representa um erro e "sobe" até alguém tratar | `RegraDeNegocioException("Sinal insuficiente")` |
| **`enum`** | Uma lista fechada de valores | `StatusPedido`: AGUARDANDO_PAGAMENTO, EM_PRODUCAO, ... |
| **Coleções** | `List` (lista em ordem), `Map` (chave → valor) | `List<ItemPedido>` dentro do pedido |
| **Generics** | O tipo entre `< >` diz o que a coleção guarda | `List<ClienteDTO>`: só aceita `ClienteDTO` |

### 9.3 Maven (e multi-módulo)

- **O que é:** uma ferramenta que **compila o projeto, baixa as bibliotecas e gera os JARs**. Tudo é configurado no arquivo **`pom.xml`** (_Project Object Model_).
- **Analogia:** a lista de compras e a receita juntas. Você diz "preciso do driver do PostgreSQL, versão X", e o Maven busca o arquivo na internet sozinho.
- **Termos:**
  - **dependência:** uma biblioteca de que o projeto precisa;
  - **`groupId`/`artifactId`/`version`:** o "nome completo" de uma biblioteca;
  - **`mvn package`:** compila e gera o JAR;
  - **JAR:** um arquivo `.jar` com o programa compilado, que roda com `java -jar arquivo.jar`.
- **Multi-módulo:** um `pom.xml` **pai** lista os módulos, e cada módulo tem seu próprio `pom.xml`:
  ```xml
  <!-- pom.xml pai -->
  <packaging>pom</packaging>
  <modules>
      <module>shared</module>
      <module>server</module>
      <module>client</module>
  </modules>
  ```
  O `server` e o `client` declaram uma dependência do `shared`. Um `mvn package` na raiz gera os 3 JARs.
- **Armadilhas:**
  - o JAR do server precisa levar o **driver do banco** dentro dele (plugin `maven-shade-plugin` ou `maven-assembly-plugin`), senão dá erro ao conectar;
  - o JAR do `shared` precisa ser **a mesma versão** no Cliente e no Host.

### 9.4 Banco relacional, SQL, PostgreSQL × MySQL

- **O que é:** um **banco relacional** guarda os dados em **tabelas** (linhas e colunas) ligadas entre si:
  - **chave primária:** o identificador único de cada linha;
  - **chave estrangeira:** uma coluna que aponta para a linha de outra tabela.

  **SQL** é a linguagem para consultar (`SELECT`) e alterar (`INSERT`, `UPDATE`, `DELETE`) os dados.
- **De onde vem:** o **DER** (diagrama entidade-relacionamento) e o script das tabelas são da **matéria de BD**. O código de POO precisa bater com eles.
- **PostgreSQL × MySQL:** os dois são gratuitos e servem para o projeto. **O critério é usar o mesmo da matéria de BD** _(a definir na reunião)_.

| | PostgreSQL | MySQL |
| :--- | :--- | :--- |
| Porta padrão | 5432 | 3306 |
| Para aceitar conexões de outra máquina | `listen_addresses` no `postgresql.conf` **e** uma linha no `pg_hba.conf` | `bind-address` no `my.cnf` **e** um usuário criado com o host `'%'` ou o IP do Host |

- **Armadilha:** a configuração de rede é o que mais trava os grupos. O documento de POO pede para **testar a conexão a partir de outro computador já na primeira semana**, liberando a porta no firewall.

### 9.5 JDBC (e por que não Hibernate)

- **O que é:** **JDBC** (_Java Database Connectivity_) é a forma padrão do Java falar com um banco. Você escreve o SQL, e o JDBC o envia e traz o resultado.
- **Peças:**
  - **driver:** a biblioteca específica do banco, que vem pelo Maven;
  - **`Connection`:** a conexão aberta com o banco;
  - **`PreparedStatement`:** um SQL com lacunas `?` preenchidas com segurança;
  - **`ResultSet`:** o resultado de um `SELECT`, lido linha a linha;
  - **`ConnectionFactory`:** a nossa classe que cria as conexões. É o único lugar com o endereço e a senha do banco, e fica no Host.
- **Exemplo (DAO):**
  ```java
  public void salvar(Cliente cliente) throws SQLException {
      String sql = "INSERT INTO cliente (nome, telefone) VALUES (?, ?)";
      try (Connection con = ConnectionFactory.getConnection();
           PreparedStatement ps = con.prepareStatement(sql)) {
          ps.setString(1, cliente.getNome());
          ps.setString(2, cliente.getTelefone());
          ps.executeUpdate();
      } // try-with-resources: fecha ps e con sozinho, mesmo se der erro
  }
  ```
- **Três regras:**
  1. **Nunca concatenar SQL** (`"... WHERE nome = '" + nome + "'"`). Isso abre a porta para **SQL injection**: alguém digita SQL no campo de nome e apaga uma tabela. O `PreparedStatement` impede isso.
  2. **`try-with-resources`** (o `try (...)` acima) fecha a conexão sozinho. Conexão esquecida aberta trava o banco.
  3. **Transação:** quando uma operação mexe em várias tabelas (ex.: pedido + baixa de estoque), ou grava tudo ou nada. Para isso: `con.setAutoCommit(false)`, depois `commit()` se deu certo, ou `rollback()` se deu erro.
- **Por que não Hibernate/JPA:** **Hibernate** é um **ORM** (_Object-Relational Mapping_): ele gera o SQL sozinho a partir de anotações como `@Entity`. Parece mais moderno, mas **esconde a camada de dados que precisamos mostrar e documentar**, e a curva de aprendizado não cabe no prazo. Foi confirmado com o professor. O `Cliente` atual tem anotações do Hibernate e precisa ser migrado para JDBC.

### 9.6 Padrões de projeto: DAO, Service, MVC, DTO

**Padrão de projeto** é uma solução já conhecida para um problema comum. Dar nome a ela ajuda o grupo a se entender.

| Padrão | O que resolve | Como fica no CoreERP |
| :--- | :--- | :--- |
| **DAO** (_Data Access Object_) | Isolar o SQL num lugar só | `ClienteDAO`: `salvar`, `buscarPorId`, `listarTodos`... Só ele conhece SQL |
| **Service** | Concentrar as regras de negócio | `PedidoServiceImpl` valida o sinal e chama a baixa de estoque |
| **MVC** (_Model-View-Controller_) | Separar dados, tela e controle | **Model** = dados (DTO/entidade) · **View** = tela Swing · **Controller** = liga a tela ao service |
| **DTO** | Levar dados pela rede, sem regra | `ClienteDTO`, que precisa ser `Serializable` (seção 9.8) |

- **Entidade × DTO** _(a definir na reunião)_: a entidade representa a tabela e fica no Host; o DTO é a "cópia de viagem" que a tela recebe. Mantê-los separados dá mais trabalho, mas impede que a tela dependa da estrutura do banco.
- **Exemplo de DTO** (um `record` é uma classe curta, só de dados):
  ```java
  public record ClienteDTO(int id, String nome, String telefone) implements Serializable {}
  ```

### 9.7 Swing (interface gráfica)

- **O que é:** a biblioteca de telas que **já vem no Java**, sem precisar instalar nada.
- **Peças principais:**

| Peça | O que é |
| :--- | :--- |
| `JFrame` | Uma janela |
| `JPanel` | Um painel dentro da janela, que agrupa componentes |
| **Layout manager** | Quem decide onde cada componente fica: `BorderLayout` (norte/sul/leste/oeste/centro) e `GridBagLayout` (grade flexível) bastam |
| `JTable` + `TableModel` | A tabela na tela + a classe que fornece os dados para ela (as listagens das Telas 3, 4, 5...) |
| `JButton`, `JTextField`, `JComboBox` | Botão, campo de texto, lista suspensa |
| **Evento / `ActionListener`** | O código que roda quando o usuário clica |
| `JOptionPane` | Caixas prontas de mensagem, confirmação e erro |

- **EDT** (_Event Dispatch Thread_): o Swing desenha a tela e trata os cliques numa **única thread** (seção 9.8). Se essa thread ficar esperando a rede, **a tela congela**.
- **`SwingWorker`:** executa o trabalho demorado em outra thread e volta para a EDT para atualizar a tela:
  ```java
  new SwingWorker<List<ClienteDTO>, Void>() {
      @Override
      protected List<ClienteDTO> doInBackground() throws Exception {
          return controller.listarClientes();          // vai pela rede: roda fora da EDT
      }
      @Override
      protected void done() {                          // de volta na EDT: pode mexer na tela
          try {
              modeloTabela.setClientes(get());
          } catch (Exception e) {
              JOptionPane.showMessageDialog(null, "Erro: " + e.getMessage());
          }
      }
  }.execute();
  ```
- **Regra combinada:** **toda chamada ao Host passa por `SwingWorker`**.

### 9.8 Comunicação em rede: serialização, threads, RMI × sockets

Termos de base:

| Termo | O que é |
| :--- | :--- |
| **IP** | O "endereço" de uma máquina na rede (ex.: `192.168.0.10`) |
| **Porta** | O "número da sala" dentro da máquina, onde um programa atende (ex.: 5432) |
| **Firewall** | O "porteiro" do sistema operacional; bloqueia portas que não foram liberadas |
| **Serialização** | Transformar um objeto em bytes para mandar pela rede, e o caminho de volta. A classe precisa implementar `Serializable` |
| **Thread** | Uma "linha de execução": um programa pode fazer várias coisas ao mesmo tempo, cada uma numa thread |
| **`ExecutorService`** | Um "grupo de threads" reaproveitáveis, que atende várias tarefas sem criar uma thread nova para cada |

O Cliente e o Host conversam por **RMI** ou por **sockets**. O documento manda **escolher uma só** _(a definir na reunião)_.

**RMI** (_Remote Method Invocation_, "chamada de método remoto")
- **Analogia:** um ramal de telefone. A estação "liga" para o Host e chama o método como se o objeto estivesse ali. O RMI cuida de serializar, enviar e devolver.
- **Como fica:**
  ```java
  // shared: o contrato
  public interface ClienteService extends Remote {
      ClienteDTO salvar(ClienteDTO cliente) throws RemoteException;
  }

  // server (Host): publica o serviço
  ClienteService stub = (ClienteService) UnicastRemoteObject.exportObject(new ClienteServiceImpl(), 1100);
  Registry registry = LocateRegistry.createRegistry(1099);
  registry.rebind("ClienteService", stub);

  // client (estação): encontra o serviço e usa como se fosse local
  Registry registry = LocateRegistry.getRegistry("192.168.0.10", 1099);
  ClienteService servico = (ClienteService) registry.lookup("ClienteService");
  servico.salvar(dto);
  ```
  - **Registry:** a "lista telefônica" do RMI (porta 1099), onde o Host publica os serviços pelo nome.
  - **Stub:** o "representante" do objeto remoto que fica na estação.
- **A favor:** as interfaces do `shared` viram o protocolo, sem precisar inventar formato de mensagem. Cada chamada já roda numa thread do Host. É menos código.
- **Armadilhas:**
  - fixar a porta no `exportObject` (o `1100` acima) e liberar 1099 e 1100 no firewall;
  - iniciar o Host com `-Djava.rmi.server.hostname=<IP do Host>`;
  - todo DTO precisa ser `Serializable`.

**Sockets**
- **Analogia:** um walkie-talkie. Abre-se um canal entre as duas máquinas, e **nós definimos** o que cada mensagem significa.
- **Como fica:** o Host abre um `ServerSocket` numa porta e espera; a estação conecta com `new Socket(ip, porta)`. Os dois trocam objetos com `ObjectOutputStream`/`ObjectInputStream`.
- **Precisamos criar:** um **protocolo**, ou seja, um formato de mensagem com o comando e os dados (ex.: `"SALVAR_CLIENTE"` + `ClienteDTO`), e um "despachante" no Host que olha o comando e chama o service certo. Também precisamos atender cada estação numa thread (`ExecutorService`).
- **A favor:** mostra a comunicação "por baixo", e dá controle total.
- **Contra:** muito mais código para o mesmo resultado.

| | RMI | Sockets |
| :--- | :--- | :--- |
| Quantidade de código | Menor | Maior (protocolo + despachante) |
| Threads no Host | Automáticas | Precisamos criar |
| Usa as interfaces do `shared` direto | Sim | Não (passa por mensagens) |
| Mais difícil de configurar | Portas e `hostname` | O protocolo |

### 9.9 Javadoc

- **O que é:** comentários especiais `/** ... */` em cima das classes e dos métodos. O comando `mvn javadoc:javadoc` transforma esses comentários num **site HTML de documentação**, que é **entregável de POO**.
- **Tags:** `@param` (descreve um parâmetro), `@return` (o que o método devolve), `@throws` (que erro pode lançar e quando).
  ```java
  /**
   * Registra um pagamento no pedido e recalcula o saldo devedor (RN04).
   *
   * @param idPedido identificador do pedido
   * @param pagamento forma, valor e data do pagamento
   * @return o saldo devedor depois do pagamento
   * @throws RegraDeNegocioException se o valor for zero ou negativo
   */
  ```
- **Regra combinada:** comentar **enquanto escreve**, desde o primeiro commit. Deixar para o final gera retrabalho e avisos de tags quebradas.

### 9.10 Git em grupo

| Termo | O que é |
| :--- | :--- |
| **Branch** | Uma "cópia paralela" do projeto onde se trabalha sem atrapalhar os outros |
| **Commit** | Um "ponto salvo", com uma mensagem dizendo o que mudou |
| **Push / pull** | Enviar commits para o GitHub / trazer de lá |
| **Merge** | Juntar o trabalho de uma branch em outra |
| **PR** (_Pull Request_) | Um pedido, no GitHub, para juntar uma branch na `develop`. Alguém revisa antes de aceitar |
| **Conflito** | Duas pessoas mudaram a mesma linha. O git não sabe qual vale, e alguém escolhe à mão |

**Branches do projeto:**
- **`main`:** só a versão final;
- **`develop`:** a integração das 3 duplas;
- **branch de cada dupla** (ex.: `develop_LNF`, da Dupla 1);
- **`ES2`:** documentação de Engenharia de Software.

Com 6 pessoas, **conflito vai acontecer**. Integrar pouco e com frequência reduz o tamanho deles.

---

## 10. Padrões de código combinados

| Regra | Por quê |
| :--- | :--- |
| A view não importa DAO, nem `java.sql` | Separação de camadas (seção 3) |
| SQL só com `PreparedStatement` e `try-with-resources` | Segurança e conexões fechadas (seção 9.5) |
| Toda chamada ao Host passa por `SwingWorker` | A tela não congela (seção 9.7) |
| Classes e métodos públicos com Javadoc | Entregável de POO (seção 9.9) |
| Regra de negócio só no service (Host) | Um lugar só para mudar (seção 2) |
| Erros de regra como exceção própria, com mensagem para o usuário | A tela mostra a mensagem num `JOptionPane` |
| Pacotes por funcionalidade, nomes em português | _(a definir na reunião)_ |

---

## 11. Organização do trabalho e cronograma

| Período | Meta |
| :--- | :--- |
| **até 04/11** (semana 0) | Reunião de arquitetura. Banco no ar. Base técnica (Dupla 3). **Conexão testada a partir de outra máquina.** Contratos do `shared` combinados |
| **05/11 a 11/11** (semana 1) | Primeira fatia vertical completa (o padrão). Cadastros: clientes, insumos, produtos e ficha técnica. Login |
| **12/11 a 17/11** (semana 2) | Pedido com status, pagamentos e sinal, baixa de estoque, financeiro, dashboard. **Integração das 3 duplas na `develop`** |
| **18/11 a 23/11** (semana 3) | Só correções. Javadoc gerado. Documento de arquitetura (diagrama de camadas + diagrama de implantação). Manual do usuário com prints. Relatório de OO e MVP |
| **23/11** | Entrega do projeto escrito |
| **23 a 27/11** | Apresentação com o software rodando nas 3 máquinas |

**Entregáveis de POO:**
- protótipo da interface (já existe no escopo, Telas 1 a 8);
- arquitetura + Javadoc;
- relatório dos conceitos de OO aplicados + MVP.

---

## 12. Fora desta versão

Vai para a seção "Oportunidades de melhoria" do projeto escrito:
- M07 Logística;
- M09 Fiscal (NF-e/NFC-e) e contábil;
- M10 RH/DP;
- impressão térmica real (ESC/POS; no MVP a comanda sai em tela ou PDF);
- relatórios gerenciais;
- auditoria;
- importação por CSV;
- M11 Compras guiadas, se não der tempo.

Também ficam de fora, como já previa o escopo: catálogo web, pagamento online, nuvem e aplicativo de celular.

---

## 13. Diferenças em relação ao escopo da ES2

O enunciado exige que o código **siga os modelos**. Estes pontos mudaram e precisam ser registrados no **item 7 da ES2** (gerenciamento de requisitos):

| Escopo da ES2 | Agora | Onde atualizar |
| :--- | :--- | :--- |
| Premissa 1.4: o servidor executa "o banco de dados e a API REST" | Servidor de comunicação **RMI ou sockets** no Host; Banco em máquina própria | Escopo 1.4, restrição de Tecnologia (5.1), Tela 1 ("autentica pela API local") |
| Implementação dos 21 RF | MVP + oportunidades de melhoria | Histórico de mudanças (item 7) |
| — | Diagramas de sequência (item 8) com lifelines: tela → controller → service → DAO | Já seguindo as camadas da seção 3 |

---

## 14. Glossário rápido

| Termo | Significado |
| :--- | :--- |
| **API** | Conjunto de operações que um programa oferece para outro usar |
| **API REST** | API acessada pela web (HTTP). Era a ideia do escopo; foi trocada por RMI ou sockets |
| **Banco de dados relacional** | Dados em tabelas ligadas por chaves (seção 9.4) |
| **Camada** | Grupo de classes com uma responsabilidade (seção 3) |
| **Cliente** ⚠️ | **Três sentidos diferentes:** (1) a **estação** (máquina 1); (2) o **cliente da Sabor e Magia**, quem compra o bolo (módulo M04); (3) a **loja que compra o ERP**. Diga sempre qual deles |
| **CRUD** | _Create, Read, Update, Delete_: as 4 operações básicas de um cadastro |
| **DAO** | Classe que concentra o SQL de uma tabela (seção 9.6) |
| **DER** | Diagrama entidade-relacionamento, o desenho das tabelas (matéria de BD) |
| **Diagrama de implantação** | Desenho de quais programas rodam em quais máquinas (a seção 2 é um esboço) |
| **Driver JDBC** | Biblioteca que ensina o Java a falar com um banco específico |
| **DTO** | Objeto só com dados, que viaja pela rede (seção 9.6) |
| **EDT** | A thread única que desenha a tela do Swing (seção 9.7) |
| **Entidade** | Classe que representa uma tabela (ex.: `Cliente`) |
| **Fatia vertical** | Uma funcionalidade completa, da tela ao banco (seção 4) |
| **Host** | A máquina 2, que roda as regras e acessa o banco |
| **Interface** | Contrato com métodos sem implementação (seção 9.2) |
| **JAR** | Arquivo com o programa Java compilado |
| **JDBC** | Forma padrão de o Java acessar um banco (seção 9.5) |
| **JDK** | Kit para compilar e rodar Java |
| **LTS** | Versão do Java com suporte longo (seção 9.1) |
| **Maven** | Ferramenta que compila, baixa bibliotecas e gera os JARs (seção 9.3) |
| **Motor de regras** | Código que lê os parâmetros do banco e os aplica (seção 8) |
| **MVC** | Model-View-Controller (seção 9.6) |
| **MVP** | Menor versão útil do sistema (seção 5) |
| **ORM** | Ferramenta que gera SQL a partir das classes (ex.: Hibernate); não vamos usar |
| **`pom.xml`** | Arquivo de configuração do Maven |
| **`PreparedStatement`** | SQL com lacunas `?`, seguro contra SQL injection |
| **Protocolo** | O "idioma" combinado entre duas máquinas que trocam mensagens |
| **RMI** | Chamada de método entre máquinas Java (seção 9.8) |
| **`Serializable`** | Marca que permite a um objeto viajar pela rede |
| **Service** | Classe com as regras de negócio (seção 9.6) |
| **Socket** | Canal de comunicação direto entre duas máquinas (seção 9.8) |
| **SQL injection** | Ataque em que alguém digita SQL num campo de texto (seção 9.5) |
| **Stub** | Representante local de um objeto remoto (RMI) |
| **`SwingWorker`** | Roda tarefas demoradas fora da EDT (seção 9.7) |
| **Thread** | Linha de execução; permite fazer várias coisas ao mesmo tempo |
| **Transação** | Grupo de operações no banco: ou todas acontecem, ou nenhuma |
