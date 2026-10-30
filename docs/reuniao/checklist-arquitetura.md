# Reunião de arquitetura — CoreERP (POO)

**Objetivo:** fechar o que falta para as 3 duplas começarem a programar sobre a mesma base: as escolhas de tecnologia que ainda estão abertas, a estrutura do código, a primeira semana, os contratos entre as duplas e a forma de trabalho.

**De:** Lucas (condução) · **Para:** grupo do PI (Dupla 1: Lucas e Murilo · Dupla 2: Jefferson e Gustavo · Dupla 3: Guilherme e Thiago) · **Desempate:** Murilo (responsável de POO)

**Como as respostas serão usadas:** as decisões viram registros em `docs/adr/` e atualizam a `docs/visao-geral-coreerp.md` e o plano de cada dupla. A tabela de **Encaminhamentos**, no final, vira a lista de tarefas com dono e prazo.

> 📖 **Leia antes:** `docs/visao-geral-coreerp.md`. Cada pergunta abaixo indica a seção que explica o assunto ("Base: §...").

---

## Contexto

O projeto escrito final é entregue em **23/11/2026**, e a apresentação (23 a 27/11) precisa mostrar o software rodando nas 3 máquinas. A arquitetura proposta no documento de POO (`docs/POO-estruturaSugerida/POO.pdf`) **já foi confirmada com o Prof. Furgeri** (seção 0). A divisão de módulos entre as duplas também já está aprovada. Esta reunião decide o que ainda está em aberto.

## Como responder

- Uma pessoa compartilha a tela e marca `[x]`. O motivo ou o combinado vai na linha `>`.
- ⭐ indica a recomendação do Lucas. Ela não vem marcada, para o grupo decidir.
- "Não sei" é uma resposta válida: anote quem vai descobrir e até quando, na tabela de **Encaminhamentos**.
- As seções **1 e 2 travam todo mundo**. Se o tempo acabar, garanta pelo menos essas.
- Tempo estimado: 60 a 90 minutos.

---

## 0. Já definido com o professor (só comunicar, não votar)

Apresente cada item em uma frase. A explicação completa está na visão geral.

- [x] **3 máquinas:** Cliente (telas + controllers) → Host (regras + acesso ao banco + servidor) → Banco. A senha do banco e as regras ficam só no Host. _Base: §2_
- [x] **Swing** para as telas: a biblioteca de interface gráfica que já vem no Java. _Base: §9.7_
- [x] **JDBC puro, sem Hibernate:** nós escrevemos o SQL, para mostrar e documentar a camada de dados. _Base: §9.5_
- [x] **MVC + DTO:** tela, controle e dados separados; só "envelopes de dados" (DTOs) atravessam a rede. Regra: **a view não importa DAO**. _Base: §3 e §9.6_
- [x] **Maven multi-módulo `shared` / `server` / `client`:** 3 JARs; o `client` não enxerga o `server`. _Base: §3.2 e §9.3_
- [x] **Motor de regras (D2) no Host:** os parâmetros da loja ficam no banco como dado. _Base: §8_
- [x] **Javadoc desde o início:** comentar enquanto escreve. _Base: §9.9_

---

## 1. Escolhas de tecnologia que ficaram com o grupo

### 1.1 Comunicação entre o Cliente e o Host: RMI ou sockets?

_O que é: é como a estação "conversa" com o Host pela rede. No **RMI**, a estação chama um método do Host como se ele estivesse ali, e o Java cuida do envio. Nos **sockets**, abrimos um canal e criamos o nosso próprio formato de mensagem. O documento manda escolher só uma. Base: §9.8_

- [ ] ⭐ **RMI**: as interfaces do `shared` viram a própria comunicação; menos código; o Host já atende várias estações ao mesmo tempo
- [ ] **Sockets**: mais controle, mas é preciso criar o protocolo de mensagens e as threads do Host

>

### 1.2 Banco: PostgreSQL ou MySQL?

_O que é: os dois são bancos relacionais gratuitos e servem para o projeto. O que importa é usar **o mesmo da matéria de BD**, para reaproveitar o DER, o script das tabelas e os INSERTs. Base: §9.4_

- [ ] PostgreSQL
- [ ] MySQL
- [ ] ⭐ O que a matéria de BD já estiver usando: ______

>

### 1.3 Qual versão do Java em todas as máquinas?

_O que é: **LTS** é uma versão com suporte de longo prazo (21 e 25). O `pom.xml` está em Java 26, que não é LTS. **Todas as máquinas precisam ter a mesma versão**, senão o JAR não abre. Base: §9.1_

- [ ] ⭐ Java 25 (LTS)
- [ ] Manter o Java 26
- [ ] Outra: ______

> Todos já têm instalado? ______

---

## 2. Estrutura do código

### 2.1 O que fica em cada módulo Maven?

_O que é: o `shared` é o contrato que os dois lados enxergam; o `server` roda no Host; o `client` roda nas estações. Base: §3.2_

- [ ] ⭐ `shared`: DTOs, interfaces dos services, exceções · `server`: implementação dos services, DAOs, `ConnectionFactory`, motor de regras, servidor de comunicação · `client`: telas e controllers
- [ ] Outra divisão: ______

>

### 2.2 Como organizar os pacotes dentro de cada módulo?

_O que é: **pacote** é a "pasta" que agrupa as classes Java. Base: §3.2_

- [ ] ⭐ Por funcionalidade: `org.example.cliente`, `org.example.pedido`... (cada dupla mexe nas suas pastas, o que gera menos conflito no git)
- [ ] Por camada: `org.example.dao`, `org.example.service`... (todas as duplas mexem nas mesmas pastas)

>

### 2.3 Nomes em português ou em inglês?

_Por que importa: o módulo Maven `client` (a estação) e o pacote atual `org.example.client` (o cadastro de clientes da loja) teriam o mesmo nome com significados diferentes. Ver "Cliente ⚠️" no glossário (§14)._

- [ ] ⭐ Português nas classes e pacotes (`cliente`, `pedido`, `pagamento`); `client`/`server`/`shared` só nos módulos Maven
- [ ] Inglês em tudo

>

### 2.4 Entidade e DTO são classes separadas?

_O que é: a **entidade** representa a tabela e fica no Host; o **DTO** é a "cópia de viagem" que vai para a tela. Base: §9.6_

- [ ] ⭐ Sim: a entidade fica no `server` e o DTO no `shared` (um pouco mais de código, mas a tela não depende do banco)
- [ ] Não: uma mesma classe `Serializable` no `shared` faz os dois papéis (menos código, mas mistura as camadas)

>

### 2.5 Quais as regras de exceção (erro)?

_O que é: uma **exceção** é um objeto que representa um erro e "sobe" até alguém tratar. Base: §9.2_

- [ ] ⭐ Uma `RegraDeNegocioException` no `shared`, com uma mensagem que a tela mostra para o usuário num `JOptionPane`
- [ ] Outra: ______

>

---

## 3. Primeira semana

### 3.1 Os modelos estão prontos para começar?

_Por que importa: o enunciado exige que o código siga os modelos, e as entidades e tabelas saem do DER e do diagrama de classes. Base: §13_

- [ ] Casos de uso revisados (ES2, item 3)
- [ ] DER e script SQL prontos (matéria de BD)
- [ ] Diagrama de classes pronto

> Quem revisa: ______ · Até: ______

### 3.2 A Dupla 3 monta a base técnica? Até quando?

_O que é a base técnica: o `pom.xml` pai com os 3 módulos, a `ConnectionFactory` (a única classe com a senha do banco), o servidor de comunicação vazio e a janela principal em Swing com o menu. Base: §3.2 e §9.3_

- [ ] ⭐ Sim, Dupla 3 (Guilherme e Thiago), como já combinado
- [ ] Outro: ______

> Prazo: ______

### 3.3 Qual máquina faz cada papel?

_Por que importa: o documento pede para testar a conexão a partir de outro computador já na primeira semana. Firewall (o "porteiro" que bloqueia portas) e a configuração de rede do banco (`listen_addresses`/`pg_hba.conf` no PostgreSQL, `bind-address` no MySQL) costumam travar quem deixa isso para o fim. Base: §9.4 e §9.8_

| Papel | Máquina (desenvolvimento) | Máquina (apresentação) |
| :--- | :--- | :--- |
| Banco | | |
| Host | | |
| Cliente | | |

> Rede usada nos testes (roteador, hotspot...): ______ · Teste de conexão até: ______

### 3.4 Qual módulo é a primeira fatia vertical?

_O que é: **fatia vertical** é uma funcionalidade completa, da tela ao banco (view → controller → rede → service → DAO → banco). Ela vira o padrão que todas as duplas copiam. Base: §4_

- [ ] ⭐ Cadastro de clientes (Dupla 1), porque o `Cliente` já existe (precisa sair do Hibernate e ir para JDBC)
- [ ] Cadastro de produtos (Dupla 2), que é o exemplo do documento
- [ ] Outro: ______

> Prazo: ______ · Pronto quando: duas máquinas enxergam o mesmo dado

---

## 4. Módulos e contratos entre as duplas

### 4.1 A divisão de módulos continua a mesma?

_Base: §5_

- [ ] ⭐ Sim (Dupla 1: M04, M05, M06 · Dupla 2: M03 + fornecedores · Dupla 3: base, M01, M12, M08, M02)
- [ ] Ajustar: ______

>

### 4.2 Contratos entre as duplas

_O que é: um **contrato** é uma **interface** no `shared` que diz **o que** um módulo oferece, sem dizer **como**. Com ela, uma dupla pode programar usando o módulo da outra antes de ele ficar pronto. Base: §7_

Para cada linha, combinem o nome da interface e os métodos principais. Marque quando estiver combinado.

- [ ] `ProdutoService`: produtos para montar o pedido (Dupla 2 → Dupla 1)
- [ ] `EstoqueService`: baixa de estoque por pedido, com aviso de estoque insuficiente (Dupla 2 → Dupla 1), RN03 e RN10
- [ ] `ParametroService`: % de sinal e critério de grande encomenda (Dupla 3 → Dupla 1), RN02
- [ ] Login: usuário logado e o papel dele (Dupla 3 → todos), RN01
- [ ] `PedidoService` / `PagamentoService`: pedidos e pagamentos do período (Dupla 1 → Dupla 3), contas a receber e dashboard
- [ ] `FornecedorService`: fornecedores (Dupla 2 → Dupla 3), contas a pagar

>

---

## 5. Forma de trabalho

### 5.1 Como organizamos as branches?

_O que é: **branch** é uma cópia paralela do projeto; **PR** (pull request) é o pedido, no GitHub, para juntar uma branch na outra, com revisão. Base: §9.10_

- [ ] ⭐ Uma branch por dupla (como já está: `develop_LNF` = Dupla 1), com PR para a `develop`
- [ ] Uma branch por funcionalidade, saindo da `develop` (sugestão do documento)

>

### 5.2 Quem aprova os PRs para a `develop`?

- [ ] ⭐ Murilo (responsável de POO) + 1 pessoa de outra dupla
- [ ] Outro: ______

>

### 5.3 Com que frequência integramos na `develop`?

_Por que importa: integrar pouco e com frequência deixa os conflitos pequenos. Base: §9.10_

- [ ] ⭐ Toda semana, com o sistema rodando nas 3 máquinas
- [ ] Ao fim de cada módulo

>

### 5.4 Quais regras um PR precisa cumprir para ser aceito?

_Base: §10_

- [ ] Javadoc nas classes e métodos públicos
- [ ] Nenhuma view importando DAO ou `java.sql`
- [ ] SQL só com `PreparedStatement`
- [ ] Chamadas ao Host dentro de `SwingWorker`
- [ ] `mvn package` rodando sem erro

>

---

## 6. Datas e entregas

### 6.1 Quando são as parciais de POO?

_O cronograma do documento do PI lista março/abril/maio, o que parece ser do semestre anterior._

> Protótipo de interface: ______ · Arquitetura + Javadoc: ______ · Relatório de OO + MVP: ______
> Quem confirma com o professor: ______

### 6.2 Quem faz o documento de arquitetura?

_O que entra: o diagrama de camadas, o **diagrama de implantação** (quais programas rodam em quais máquinas) e o Javadoc gerado. A visão geral (§2 e §3) já serve de rascunho._

> Responsável: ______ · Prazo: ______

### 6.3 Quem atualiza a ES2 com as mudanças de arquitetura?

_A premissa 1.4 do escopo fala em "API REST"; agora é RMI ou sockets. Isso precisa entrar no item 7 da ES2 (gerenciamento de requisitos). Base: §13_

> Responsável: ______ · Prazo: ______

---

## Encaminhamentos

| O quê | Quem | Até quando |
| :--- | :--- | :--- |
| Migrar o `Cliente` do Hibernate para JDBC e tirar o Hibernate do `pom.xml` | Murilo | |
| | | |
| | | |
| | | |

## Mais alguma coisa?

Algo que não foi perguntado e que o grupo precisa saber: dificuldades com algum assunto da visão geral (§9), restrições de horário, dúvidas sobre a rede...

>
