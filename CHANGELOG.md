# CHANGELOG — CoreERP

Um bloco por integrante, por dia e por versão, do mais antigo para o mais novo. Como escrever: README, seção 6.

- Cabeçalho: `## dd/mm/aa: Nome Sobrenome — vX.Y.Z`, ou `— [Não lançado]` até o integrador lançar a versão.
- Cada item: `>- tipo: o que mudou.`, com `feat`, `fix`, `refactor`, `test`, `docs` ou `chore` (e `!` quando quebra algo).
- Os blocos de 27/10 a 16/11 são de antes do SemVer: a versão indicada é a primeira tag que os contém.

---

## 27/10/26: Murilo Vieira — v2.0.0

>- docs: criação do CHANGELOG, para registrar as alterações do software.
>- refactor: `Cliente` passa a usar o Hibernate, que facilita a conexão com o banco de dados.
---

## 30/10/26: Murilo Vieira — v2.0.0

>- feat: criação do `persistence.xml`, com as configurações para conectar com o banco de dados.
>- refactor: `ClienteEmMemoriaDAO` excluído. Ele fazia os métodos do `ClienteDAO` na memória, pela falta de um banco de dados, e com o banco em criação não é mais necessário.
>- chore: `pom.xml` com as dependências para conectar com o PostgreSQL.
>- feat: criação do `ClienteHibernateDAO`, com os métodos do `ClienteDAO` (salvar, atualizar, deletar etc.).
---

## 02/11/26: Lucas Neves — v2.0.1

>- docs: CHANGELOG formatado em Markdown.
>- chore: `pom.xml` com o JDK 25, o JUnit para os testes e as dependências do Maven e do PostgreSQL.
>- chore: configuração para a documentação ser gerada pelo Javadoc.
>- fix: `ClienteHibernateDAO` completado provisoriamente (`deletar`, `buscarPorId`, `buscarPorDocumento` e `listarTodos`). A classe implementa o `ClienteDAO` e precisa ter todos os métodos do contrato: faltavam três e o `deletar` estava vazio, então o projeto não compilava e nenhum teste rodava. O `salvar` e o `atualizar` não mudaram, e a transação continuou no DAO, no padrão do Murilo. Marcado no código com "[SIMULAÇÃO - Lucas, 02/11/2026]"; no merge, vale a versão do Murilo.
---

## 02/11/26: Lucas Neves — v2.1.0

>- feat: enums de pedidos.
>- feat: tipagem da classe `Pedido` (em desenvolvimento), com getters e setters, construtor vazio para o JPA instanciar os objetos, lista de itens e anotações do Hibernate/JPA. O `ItemPedido` é uma lista dependente de produtos, e o `Produto` fica em `produtos.model`, com a Dupla 2.
>- feat: `PedidoDAO` seguindo a mesma estrutura do `ClienteDAO` do Murilo.
---

## 03/11/26: Lucas Neves — v2.1.0

>- chore: arquivos temporários do draw.io (`.$pedidos-m05.drawio.bkp` e `.dtmp`) removidos do git e adicionados ao `.gitignore`.
>- feat: novo enum `FormaEntrega` (RETIRADA, ENTREGA) e `TipoPedido` corrigido para BALCAO e ENCOMENDA, conforme o diagrama de classes: o tipo diz se o pedido é feito na hora ou agendado, e a forma diz como ele sai da loja.
>- feat: no `Pedido`, o status passa a ser privado, sem setter, e todo pedido novo começa em AGUARDANDO_PAGAMENTO. O status só muda pelos métodos `avancarPara()` e `cancelar()`.
>- refactor: no `Pedido`, `endereco` e `observacoes` podem ser nulos (pedido de retirada não tem endereço), a coluna `forma_entrega` foi adicionada e o `idCliente` é provisório até o `Cliente` do Murilo ficar pronto.
>- refactor: no `Pedido`, a lista de itens, `addItem`/`removeItem` e `getItems`/`setItems` ficam comentados até o `ItemPedido` estar pronto.
>- refactor: `ItemPedido` movido de `produtos.model` para `pedido.model`, porque o item faz parte do pedido (composição). Da Dupla 2 fica só o `Produto`.
>- test: testes de DAO vazios (`PedidoTestDAO` e `PedidoHibernateTestDAO`) removidos. O teste do DAO fica para quando o banco estiver configurado.
>- feat: `StatusPedido.podeIrPara(destino)` diz se a transição de status é permitida, seguindo o fluxo do item 5.5 (AGUARDANDO_PAGAMENTO → EM_PRODUCAO → PRONTO → EM_ROTA/CONCLUIDO, com cancelamento até EM_ROTA).
>- feat: `StatusPedido.isFinal()`: CONCLUIDO e CANCELADO são estados finais.
>- test: `StatusPedidoTest` com 8 testes, um para cada linha do fluxo de status e para os estados finais. `mvn test` passando.
---

## 03/11/26: Murilo Vieira — v2.1.0

>- refactor: reorganização dos pacotes do projeto.
>- feat: métodos do `ClienteHibernateDAO` finalizados.
>- feat: criação do `Endereco` no pacote `model`.
>- feat: mapeamento do `Cliente` com a coluna de endereço.
>- feat: criação do `ClienteService`, que centraliza as regras de negócio do módulo de clientes.
---

## 06/11/26: Lucas Neves — v4.0.0

>- chore: projeto no Java 25: no `pom.xml`, `maven.compiler.source`/`target` 26 trocados por `maven.compiler.release` 25, e no IntelliJ (`.idea/misc.xml`) SDK ms-25 com nível de linguagem JDK_25.
>- docs: README com os pré-requisitos (JDK 25 e Maven) e o tutorial de como clonar o repositório e entrar na branch `develop_THP`.
>- docs: criação do `CHECKLIST.md` com o plano da Dupla 3 (Guilherme e Thiago): os módulos (base técnica, M01, M12, M08 e M02) e a comunicação com as outras duplas, o checklist por fase, o que é esperado e um anexo sobre o JUnit 6.1.3 e o Surefire 3.6.1.
---

## 08/11/26: Jefferson Lima — v3.2.0

>- feat: pacote `provisorio` com a classe `Insumo`, versão provisória só com os campos usados por produtos e fichas técnicas (id, nome, unidade de medida, quantidade em estoque e custo unitário), seguindo a tabela `Insumo` do modelo lógico. Quantidade e custo em `BigDecimal`, para evitar os erros de arredondamento do `double`. A versão provisória permite desenvolver produtos, ficha técnica e cálculo de custo sem esperar a versão final; quando o definitivo chegar, o pacote `provisorio` é apagado e os imports são trocados.
---

## 09/11/26: Jefferson Lima — v3.2.0

>- feat: pacote `produto.model` com a classe `Produto` (id, nome e preço unitário de venda), seguindo a tabela `Produto` do modelo lógico. As anotações do Hibernate ficam para a etapa de mapeamento com o banco. Os campos `quantidade` e `data_validade` da tabela não foram incluídos: como os produtos são feitos sob encomenda, estoque e validade pertencem ao insumo (a confirmar).
>- feat: classe `ItemReceita` (ficha técnica), seguindo a tabela `Receita_Contem` do modelo lógico: o insumo e a quantidade usada em uma unidade do produto, na unidade de medida do insumo.
>- feat: `Produto` com a lista de itens da ficha técnica: `adicionarItemReceita`, `removerItemReceita` e `getItensReceita` (somente leitura, para que a ficha técnica só mude pelos métodos do produto).
>- feat: cálculo do custo (UC16): `ItemReceita.calcularCusto()` (quantidade × custo unitário do insumo) e `Produto.calcularCusto()` (soma dos itens). O `subtotal` da tabela `Receita_Contem` é calculado, e não guardado, por ser um atributo derivado.
>- test: `ProdutoTest` com 5 testes: produto sem ficha técnica, custo de um item, soma dos itens, remoção de item e lista somente leitura. `mvn test` passando.
---

## 10/11/26: Jefferson Lima — v3.2.0

>- feat: interface `ProdutoDAO` em `produto.dao`, seguindo o padrão do `ClienteDAO` (salvar, atualizar, deletar, buscar por id, buscar por nome e listar).
>- feat: `ProdutoEmMemoriaDAO`, que guarda os produtos na memória com id gerado em sequência, como no banco. Permite desenvolver e testar as regras de produto sem depender do banco; a implementação com Hibernate entra quando o banco estiver configurado.
>- test: `ProdutoEmMemoriaDAOTest` com 6 testes (geração de id, buscas, atualização, atualização de produto inexistente e exclusão). `mvn test` passando.
>- feat: `ProdutoService` em `produto.service`, com as regras do cadastro de produtos e fichas técnicas (UC15, UC16 e UC17): nome obrigatório e sem repetir, preço maior que zero, e itens da ficha técnica com insumo informado, quantidade maior que zero e sem insumo repetido. O produto pode ser cadastrado sem ficha técnica, porque o cadastro do produto e do preço é do Administrativo (UC17) e a ficha técnica é do Operacional (UC15), em momentos diferentes.
>- feat: erros do `ProdutoService` no padrão do `ClienteService`: `IllegalArgumentException` para dado inválido e `IllegalStateException` para conflito (nome repetido), com mensagens para o usuário. `calcularCusto(idProduto)` para outros módulos consultarem o custo pelo id (ex.: lucro do pedido, RN05).
>- test: `ProdutoServiceTest` com 10 testes, um para cada regra. `mvn test` passando.
>- feat: contrato provisório `EstoqueInsumoService` no pacote `provisorio`, com o que a baixa de estoque precisa da parte de insumos: buscar o insumo, registrar uma saída de estoque e listar as saídas de um pedido. O contrato permite estoque negativo: pela RN10, a falta de insumo gera alerta e pede confirmação, mas não bloqueia a produção.
>- feat: implementação provisória `EstoqueInsumoEmMemoria`, o `record` `MovimentacaoEstoque` (insumo, quantidade, motivo, pedido e data/hora) e o enum `MotivoMovimentacao` (`PRODUCAO` e `PERDA`).
>- test: `EstoqueInsumoEmMemoriaTest` com 7 testes, que também servem de referência para o comportamento esperado da versão definitiva. `mvn test` passando.
---

## 11/11/26: Jefferson Lima — v3.2.0

>- feat: pacote `producao` com o `BaixaEstoqueService`: consumo de insumos de um pedido pela ficha técnica (quantidade da ficha × quantidade do produto, somando insumos repetidos), alerta de estoque insuficiente (UC19, RN10), baixa do estoque ao entrar em produção (UC18, RN03) e registro de perda no cancelamento depois da produção (RN08).
>- feat: a baixa não bloqueia por falta de estoque: a tela chama `verificarFaltas`, mostra o alerta e só depois da confirmação chama `baixarEstoque`. A baixa confere todos os insumos antes de descontar qualquer um e recusa um pedido que já teve baixa.
>- feat: no cancelamento, o estoque não volta: as saídas do pedido passam de `PRODUCAO` para `PERDA` (nova operação `reclassificarComoPerda` no contrato provisório) e o método devolve o valor perdido.
>- feat: entrada no formato `ItemProducao` (produto + quantidade), para não depender da classe `Pedido`: a parte de pedidos converte os itens dela nesse formato. Fica pendente a personalização dos itens (RN07, remover ou adicionar ingrediente), que depende de como a parte de pedidos vai guardar as personalizações.
>- test: `BaixaEstoqueServiceTest` com 10 testes e mais 1 teste no `EstoqueInsumoEmMemoriaTest`. `mvn test` passando (47 testes).
---

## 11/11/26: Guilherme Carvalho — v4.0.0

>- feat!: projeto Maven dividido em 3 módulos (fase 1 do CHECKLIST da Dupla 3). O `pom.xml` da raiz virou o "pom pai": lista os módulos `shared`, `server` e `client` e guarda num lugar só o Java 25 e as versões das bibliotecas (Hibernate 6.6.40, PostgreSQL, H2, JUnit 5, Mockito). O Hibernate e o driver do PostgreSQL ficam só no `server`; o `client` depende só do `shared`.
>- feat: `shared` com a `RegraDeNegocioException` e o contrato do login: enum `Papel` (Operacional, Administrativo, Super Admin), `UsuarioDTO` sem a senha e a interface remota `UsuarioService`.
>- feat: `server` com o `AppServidor`, ponto de entrada do Host (RMI e Hibernate entram na próxima etapa).
>- feat: design system do protótipo traduzido para Java no `client` (pacote `visual`): `Tema` com cores, fontes Geist, espaçamentos e raios; ícones Lucide; componentes como botão, card, selo de status, tabela, alertas e filtros. FlatLaf 3.6 como tema do Swing.
>- feat: janela principal com menu lateral filtrado pelo papel do usuário (RN01), cabeçalho de página e tela "em construção" para os módulos ainda sem tela. Cada tela nova é registrada em `RegistroDeTelas`.
>- feat: tela de login chamando o `UsuarioService` dentro de `SwingWorker`. Por enquanto usa o `UsuarioServiceProvisorio` (usuários de teste no código), que sai quando o login de verdade estiver no Host.
---

## 12/11/26: Guilherme Carvalho — v4.0.0

>- feat: tela do Dashboard (M02, RF16): faturamento, lucro bruto, gastos gerais e lucro líquido do período escolhido (hoje, esta semana ou este mês), com a fórmula do RN05 proposta no CHECKLIST (lucro bruto = faturamento − insumos; lucro líquido = lucro bruto − taxas − gastos gerais). Tem também os cards do início do dia: pedidos por status com o alerta de pedido bloqueado, o que entra no caixa hoje, o lucro bruto dia a dia do mês e as contas a pagar da semana. Usa dados de exemplo até o `DashboardService` existir no Host.
---

## 16/11/26: Guilherme Carvalho — v4.0.0

>- feat: tela do Financeiro (M08, RF03, RF04, RF05), com três abas. Contas a pagar e a receber: alerta de lançamentos sem categoria e sem comprovante, indicadores (a pagar, a receber, atrasados e pago no mês, calculados a partir da própria lista), filtros por tipo, situação e categoria, e o botão "Marcar pago" / "Marcar recebido" que atualiza os números na hora. Fluxo de caixa: entradas e saídas por semana, realizado e previsto, com o menor saldo previsto e a reserva mínima. Lucro por pedido: receita menos taxa da forma de pagamento, insumos pela ficha, entrega e imposto estimado. Usa dados de exemplo até os services de contas a pagar e a receber existirem no Host.
>- feat: tela de Pedidos (front da Dupla 1, com dados de exemplo): lista com busca e filtro por status, alerta de pedidos sem sinal, detalhe do pedido (andamento, itens com adicional e restrição alimentar, pagamentos, saldo e lucro do pedido; aprovar, avançar status, registrar pagamento e cancelar com motivo) e novo pedido em 3 passos (cliente, itens, entrega e pagamento) com resumo e sinal mínimo (RN02). No passo do cliente, o cadastro de cliente novo fica destacado, com nome e telefone obrigatórios. Os status seguem os nomes do `StatusPedido`.
>- feat: o cabeçalho da página acompanha as partes internas de uma tela (ex.: Operação › Pedidos › Novo pedido), mostra os passos do novo pedido no lugar do botão de ação e esconde o botão "Novo pedido" quando ele já está aberto. Com isso, o novo pedido não tem mais uma segunda barra de título dentro da tela.
>- feat: tela de Configurações (M12 e M01, RF14, RF17), com quatro abas. Regras de negócio: sinal mínimo da grande encomenda (RN02), o que conta como grande encomenda (valor, quantidade de unidades e tipo do pedido, com "qualquer critério" ou "todos") e quando o estoque é baixado (RN03); cada regra mostra um exemplo do efeito que muda na hora, e só Administrativo e Super Admin podem salvar (RN01). Usuários e papéis: lista de usuários e o que cada papel pode fazer. Pagamentos e taxas: a taxa de cada forma de pagamento, usada no lucro real do pedido. Loja: dados da empresa. Usa valores de exemplo até o `ParametroService` existir no Host.
>- feat: tela da Cozinha (front da Dupla 1, com dados de exemplo): quadro com as colunas A produzir, Em produção e Pronto, ordenado pela hora de entrega, com as comandas atrasadas em vermelho no topo. Restrição alimentar aparece em faixa forte na comanda (RN07). Os botões movem a comanda entre as colunas e permitem voltar uma etapa; a impressão da comanda fica em tela/PDF no MVP.
>- feat: tela de Clientes (front da Dupla 1, com dados de exemplo): lista com busca por nome ou telefone, filtros de recorrentes e de restrição alimentar, ordenação por último pedido, nome ou total gasto, e selos de Recorrente (3 ou mais pedidos em 12 meses, RN09) e da restrição de cada cliente.
>- feat: tela de Produtos e Fichas (front da Dupla 2, com dados de exemplo): catálogo com preço, custo pela ficha técnica e margem, filtro por categoria e alerta dos produtos com margem abaixo do mínimo (55%).
>- feat: tela de Estoque (front da Dupla 2, com dados de exemplo): saldos de insumos e embalagens com consumo previsto pelos pedidos dos próximos 7 dias, situação (ruptura prevista, acabando ou ok) e alerta de ruptura; aba de movimentações com entradas, saídas pela ficha (RN03), perdas e ajustes.
>- feat: tela de Fornecedores (front da Dupla 2, com dados de exemplo): cadastro com contato, prazo de reposição, o que cada um fornece, compras no mês e situação (ativo ou inativo).
---

## 17/11/26: Lucas Neves — v5.0.0

>- refactor!: pacote raiz `org.example` trocado por `coreerp` em `shared`, `server` e `client` (pastas movidas com `git mv`, `package`/`import`, `groupId` dos 4 poms e `persistence.xml`). Todo `import org.example...` passa a ser `import coreerp...`. 74 testes passando.
>- docs: README reescrito para a estrutura multi-módulo (branches por integrante, tutorial de commit, SemVer e lançamento de versão, problemas comuns).
>- docs: `CHECKLIST.md` da Dupla 3 removido da `main` (continua no histórico: `git show v4.0.0:CHECKLIST.md`).
---

## 17/11/26: Lucas Neves — v6.0.0

>- feat!: `UsuarioService` (shared) renomeado para `UsuarioRemoto`. Os contratos de rede passam a seguir o padrão `XxxRemoto` no `shared` + `XxxRemotoImpl` no `server`, no pacote `remoto` do módulo.
>- feat: base técnica, passo 1 (login pela rede): o `AppServidor` cria o registro RMI na porta 1099 e publica os módulos pelo `ServidorRmi`. A classe `Rede` (shared) guarda as portas e os nomes no registro e descobre o IP da rede local.
>- feat: a estação busca o login no servidor pelo RMI (`ConexaoHost` + `RemotoSobDemanda`), com o IP em `-Dcoreerp.servidor`. Ela abre mesmo com o servidor desligado e volta a funcionar sozinha quando ele reinicia.
>- refactor: `UsuarioServiceProvisorio` saiu do client e virou `UsuarioRemotoProvisorio` no server (mesmos usuários de teste).
>- test: 14 testes novos, com RMI de verdade em porta livre (88 no total).
>- chore: removidos os 9 pacotes vazios do `shared` (só com `.gitkeep`). O pacote de cada módulo é criado junto com o primeiro contrato dele. Os pacotes vazios do `server` continuam marcando o lugar de cada módulo.
>- docs: README com o que vai em cada módulo Maven, "Como as máquinas conversam", "Ligar o seu módulo na rede", rodar em mais de uma máquina e problemas de rede.
---

## 17/11/26: Murilo Vieira — v6.0.0

>- feat: `Endereco` com `uf` e `cidade`, tabela `endereco` em minúsculas e `numero` sem `unique`. O construtor completo passa a receber `uf` e `cidade`.
---

## 17/11/26: Gustavo Medeiros — v6.0.0

>- test: 21 testes do `EstoqueInsumoService` com H2 em memória (109 no total).
---

## 18/11/26: Guilherme Carvalho — v7.0.0

>- feat: logo do CoreERP no menu e no login (imagem em `client/src/main/resources/imagens`), login no layout do design do grupo (frase "Tudo no controle.", formulário em cartão, "Primeiro acesso?", servidor da loja e versão do sistema) e ícone no botão Sair. A versão vem do `pom.xml` pelo `versao.properties` (filtering no pom do client).
>- feat: Estoque mostra a validade de cada insumo (âmbar quando vence em até 7 dias, vermelho se já venceu) e filtra o que vence em até 7 dias. Clientes mostra pessoa física ou empresa com CPF/CNPJ, filtra as empresas e busca por CNPJ.
>- feat: Financeiro (M08) no servidor: contas a pagar (lançar, pagar e cancelar com motivo), contas a receber (geradas pelo pedido, recebidas em partes, saldo = total − recebido, RN04) e fluxo de caixa por semana, realizado e previsto (RF03, RF04, RF05). As contas ficam na memória do servidor até o banco ser ligado.
>- docs: para a Dupla 1: quando o pedido for aprovado, o `PedidoService` chama `ContaReceberService.gerarParaPedido`; a cada pagamento, o `PagamentoService` chama `registrarRecebimentoDoPedido`.
>- test: 37 testes do Financeiro (contas, services e fluxo de caixa).
>- feat: Financeiro pela rede: contrato `FinanceiroRemoto` no `shared`, `FinanceiroRemotoImpl` publicado no `AppServidor` e `ConexaoHost.financeiro()` na estação. O servidor começa com contas de exemplo (`provisorio.FinanceiroDeExemplo`).
>- test: 4 testes do Financeiro com RMI de verdade. O `ServidorRmiTest` passa a esperar os 2 módulos publicados (`UsuarioRemoto` e `FinanceiroRemoto`).
>- feat: tela do Financeiro busca as contas e o fluxo de caixa no servidor: lançar despesa, marcar pago, marcar recebido (inteiro ou em parte) e cancelar com motivo. A aba "Lucro por pedido" continua com dados de exemplo até os Pedidos estarem no servidor.
---

## 19/11/26: Murilo Vieira — v7.0.0

>- feat: `TelefoneCliente` (tabela `telefone_cliente`) no lugar da lista de `String` no `Cliente`. O construtor completo do `Cliente` passa a receber `List<TelefoneCliente>`.
>- feat: `ClienteService` valida cliente nulo e nome também na atualização, e vincula cada telefone ao cliente antes de salvar.
---

## 20/11/26: Jefferson Lima — v7.0.0

>- feat!: a ficha técnica (`ItemReceita`) e a baixa de estoque (`BaixaEstoqueService`) passam a usar o `Insumo`, a `MovimentacaoEstoque`, o `MotivoMovimentacao` e o `EstoqueInsumoService` do módulo `insumo`. O pacote `provisorio` foi removido, junto com o `EstoqueInsumoEmMemoriaTest` (o mesmo contrato já é testado no `EstoqueInsumoServiceTest`).
>- test: `BaixaEstoqueServiceTest` passa a usar o `EstoqueInsumoServiceImpl` com H2 em memória; `ProdutoTest` e `ProdutoServiceTest` montam o `Insumo` pelo construtor do módulo `insumo`.
>- docs: remove um `</li>` solto no Javadoc do `BaixaEstoqueService`, que fazia o `mvn javadoc:javadoc` falhar.
---

## 21/11/26: Jefferson Lima — v7.0.0

>- feat: `Produto` e `ItemReceita` mapeados no Hibernate: o produto na tabela `produto` e a ficha técnica na tabela `receita` (`@ElementCollection` com `ItemReceita` como `@Embeddable`, já que o item só existe dentro do produto). As colunas `quantidade` e `data_validade` da tabela `produto` não são mapeadas.
>- feat: `ProdutoHibernateDAO`, implementação do `ProdutoDAO` no banco, com um `EntityManager` por operação e transação nas gravações (mesmo padrão do `EstoqueInsumoServiceImpl`). O `ProdutoService` não muda.
>- test: `ProdutoHibernateDAOTest` com 8 testes em H2 (gravar e reler com a ficha técnica, buscas, atualização, exclusão com a ficha, ordem da listagem e o `ProdutoService` usando o banco).
---

## 23/11/26: Lucas Neves — v7.1.0

>- docs: Javadoc em todo o módulo `pedido` (`Pedido`, `ItemPedido`, `Personalizacao`, `StatusPedido` com as transições permitidas, `TipoPedido`, `FormaEntrega`, `TipoPersonalizacao`, `PedidoDAO` e `PedidoHibernateDAO`). O `PedidoHibernateDAO` ganhou o construtor vazio explícito só para ter Javadoc. Nenhuma lógica mudou.
>- chore: `.idea/dataSources.xml` (conexão de banco do IntelliJ) tirado do repositório e adicionado ao `.gitignore`, junto com o `dataSources.local.xml` e a pasta `dataSources/`.
>- docs: CHANGELOG padronizado: todos os blocos com `## dd/mm/aa: Nome Sobrenome — versão`, itens `>- tipo: texto.`, em ordem de data e com a versão de cada bloco antigo. O texto duplicado do `ClienteHibernateDAO` no meio do arquivo foi removido.
>- feat: base técnica, passo 2 (banco no servidor): `Persistencia` com um `EntityManagerFactory` para o servidor inteiro e um `EntityManager` por chamada (`consultar` e `executarEmTransacao`, no padrão do `EstoqueInsumoServiceImpl`). O `AppServidor` conecta ao banco ao iniciar e mostra a versão do PostgreSQL no console; sem banco, abre assim mesmo e avisa o motivo.
>- feat: `ConfiguracaoBanco`: URL, usuário e senha saíram do `persistence.xml` e são lidos de `-Dcoreerp.banco.url/usuario/senha`, das variáveis `COREERP_BANCO_*` ou do padrão (`localhost:5432/sabor_magia`, usuário `erpcore_user`). Sem senha configurada, o driver usa o arquivo de senhas do PostgreSQL (`~/.pgpass`). A senha nunca aparece no console.
>- feat: `persistence.xml` com `hbm2ddl=validate` no lugar de `update` (o Hibernate confere as tabelas da `DataBase` e não altera nada), só com as entidades que batem com o `01_schema.sql` (`Insumo`, `MovimentacaoEstoque`, `Produto`, `ItemReceita`) e `exclude-unlisted-classes`. O `Cliente` e o `Pedido` saem da lista até o mapeamento deles bater com o banco (hoje faltam as colunas `fk_endereço_id_endereço` e `id_item_pedido`). Sem `show_sql` e com o log do Hibernate só em avisos e erros.
>- test: `ConfiguracaoBancoTest` (5), `PersistenciaTest` com H2 (5) e `PersistenciaPostgresTest` (2, só com `-Dcoreerp.banco.testar=true`, contra o PostgreSQL 18 de verdade). 160 testes rodando e 2 pulados sem o banco.
>- docs: README com `ConfiguracaoBanco` e `Persistencia` nas peças da base técnica, passo 2 marcado como feito, "Ligar o seu módulo no banco", instalação do PostgreSQL no Linux e no Windows (banco, usuário, arquivo de senhas e scripts da `DataBase`), as opções `-Dcoreerp.banco.*` e os problemas comuns do banco.
---

## 23/11/26: Lucas Neves — v7.2.0

>- feat: a branch `DataBase` do Gustavo (modelos conceitual e lógico, scripts do PostgreSQL `00_reset` a `04_consultas` e as entregas E1 e E2 de Banco de Dados) entra na `main` pela pasta `banco/`, com um merge de subárvore: o histórico da `DataBase` fica na `main`, e nada fora de `banco/` muda. A branch `DataBase` continua como está.
>- docs: README com a pasta `banco/` na estrutura, os comandos do schema com `psql -f banco/...`, a regra da `DataBase` na seção 5, como trazer as atualizações dela com `-Xsubtree=banco` (seção 8) e o que fazer se o merge for feito sem a subárvore (seção 9).
---

## 23/11/26: Lucas Neves — v7.3.0

>- chore: a pasta `banco/` fica só com os scripts que preparam o PostgreSQL do servidor (`00_reset`, `01_schema`, `02_testes` e `03_dados`). Saíram as entregas E1 e E2, o guia de BD, os modelos conceitual e lógico, o `04_consultas.sql`, o `banco_erpcore_schema.txt` (cópia do `01_schema.sql`) e o README, o CHECKLIST e o `.gitignore` da `DataBase`. Tudo isso continua na branch `DataBase` e na tag `v7.2.0`.
>- docs: README com a pasta `banco/` enxuta (seção 1) e como resolver o conflito quando o Gustavo alterar um arquivo que não está na `main` (seção 8).
>- feat: `Pedido` com itens: `adicionarItem`/`removerItem` (ligam e desligam o item do pedido), `getItens()` sem alteração por fora e `calcularTotal()` (soma dos subtotais com as personalizações, 2 casas). Os itens só mudam em `AGUARDANDO_PAGAMENTO`: depois da baixa de estoque (RN03), o caminho é cancelar com perda (RN08) e registrar outro pedido.
>- test: 9 testes novos no `PedidoTest` (lista vazia e total `0.00`, total com personalização, item nulo, remover item, item de outro pedido, lista sem alteração e os itens travados em `EM_PRODUCAO`).
>- refactor: os 4 scripts do banco (`00_reset`, `01_schema`, `02_testes`, `03_dados`) saem de `banco/modelagem/03-fisico/` e vão para `server/src/main/resources/banco/`, ao lado do `persistence.xml`, porque só o servidor usa o banco. A pasta `banco/` da raiz deixa de existir.
>- docs: README com o caminho novo dos scripts (seções 1, 4 e 5). A `DataBase` não é mais mergeada: o integrador copia os 4 scripts com `git checkout origin/DataBase -- ...` + `git mv` (seção 8, "Trazer os scripts da DataBase"), e a seção 9 explica como desfazer um merge da `DataBase` feito por engano.
---

## 23/11/26: Thiago Vaz — v7.4.0

>- feat: módulo de fornecedores no servidor: `Fornecedor` e `TelefoneFornecedor` (entidades JPA), `FornecedorDAO`, `FornecedorService` (fornecedor obrigatório e CPF/CNPJ sem repetir) e o `FornecedorDTO` no `shared`.
---

## 23/11/26: Lucas Neves — v7.4.0

>- fix: `TelefoneFornecedor` mapeado igual ao `01_schema.sql`: colunas `id_telefone`, `telefone` e `id_fornecedor` (eram `telefone_fornecedor_pk`, `telefone_fornecedor` e `fk_id_fornecedor_id_fornecedor`). O telefone passa de `Integer` para `String` (`VARCHAR(11)` no banco), porque um celular com DDD não cabe num `Integer`. Saíram o `serialVersionUID` sem `Serializable` e o import do `Cliente`, que não era usado.
>- fix: `Fornecedor` com o tamanho das colunas do banco (nome 120, CPF/CNPJ 14, e-mail 150), lista de telefones já criada e carregada junto, `adicionarTelefone`/`removerTelefone` (ligam o telefone ao fornecedor) e `getTelefones()` sem alteração por fora. O construtor não recebe mais o id, que é gerado pelo banco; o `setIdFornecedor` fica para o DAO em memória, como no `Produto`.
>- feat: `Fornecedor` e `TelefoneFornecedor` no `persistence.xml`, conferidos pelo `validate` contra o PostgreSQL.
>- feat: `FornecedorHibernateDAO` (um `EntityManager` por operação e transação nas gravações, no padrão do `ProdutoHibernateDAO`) e `FornecedorEmMemoriaDAO` para os testes.
>- fix: `FornecedorService` lança `RegraDeNegocioException` (a mensagem chega à tela pela rede) e confere: nome obrigatório até 120 caracteres, CPF (11) ou CNPJ (14) guardado só com os dígitos, e-mail opcional e válido, telefones com DDD (10 ou 11 dígitos) e sem repetir, documento sem repetir também no `atualizar`, e fornecedor existente no `atualizar` e no `deletar`. A mensagem "Já existe um cliente" virou "Já existe um fornecedor". `buscarTodos` virou `listarTodos`, como nos outros services.
>- fix: `FornecedorDTO` com `nome` (era `name`), o id e os telefones; saiu o import do `CategoriaDespesa`, que não era usado.
>- chore: `.idea/misc.xml` volta para o JDK 25 do projeto (a branch tinha trocado para o openjdk-26).
>- docs: Javadoc em todo o pacote `fornecedor`.
>- test: `FornecedorServiceTest` (12) e `FornecedorHibernateDAOTest` com H2 (6). 189 testes passando, incluindo os 2 do PostgreSQL.
---

## 23/11/26: Murilo Vieira — v8.0.0

>- refactor: `ClienteHibernateDAO` com `@Override`, `LEFT JOIN FETCH` do endereço nas buscas e só o `NoResultException` tratado como "não encontrado"; `@JoinColumn` do endereço sem acento (`fk_endereco_id_endereco`) e `toString` do `Cliente` sem os telefones.
---

## 24/11/26: Lucas Neves — v8.0.0

>- fix!: `Cliente` mapeado igual ao `01_schema.sql`: tabela `cliente` (era `Cliente`), nome 120 e CPF/CNPJ 14 obrigatórios. O endereço deixa de ser uma coluna do cliente (`fk_endereco_id_endereco` não existe no banco): o cliente tem uma **lista** de endereços, porque no banco é o `endereco` que aponta para o cliente (`id_cliente`) e um cliente pode ter vários (o pedido de entrega escolhe um). `getEndereco`/`setEndereco` viraram `getEnderecos`, `adicionarEndereco` e `removerEndereco`; `setTelefones` virou `adicionarTelefone`/`removerTelefone`; as listas não mudam por fora e são carregadas junto com o cliente. O construtor não recebe mais o id, gerado pelo banco.
>- fix!: `Endereco` com `id_cliente`, CEP e número como `String` (`CHAR(8)` e `VARCHAR(10)`: o `int` perdia o zero do CEP e não aceitava "S/N") e o tamanho das colunas do banco; o CEP e a UF marcados como `CHAR` para o `validate`.
>- fix: `TelefoneCliente` com as colunas `id_telefone` e `id_cliente` (eram `telefone_cliente_pk` e `fk_cliente_id_cliente`) e o telefone como `String` (`VARCHAR(11)`), porque um celular com DDD não cabe num `Integer`. Saiu o `Serializable`: entidade não vai pela rede (quem vai é o DTO).
>- fix!: `ClienteHibernateDAO` recebe o `EntityManagerFactory` e abre um `EntityManager` por operação (o compartilhado não aguenta várias estações ao mesmo tempo), no padrão do `FornecedorHibernateDAO`. Excluir um cliente com pedidos, ou remover um endereço já usado num pedido, gera `RegraDeNegocioException` com a mensagem para a tela, no lugar do erro do banco.
>- feat: `ClienteEmMemoriaDAO` de volta, para testar as regras e rodar o servidor sem banco.
>- fix: `ClienteService` lança `RegraDeNegocioException` (era `IllegalArgumentException`/`IllegalStateException`) e confere: nome obrigatório até 120 caracteres; CPF (11) ou CNPJ (14) guardado só com os dígitos; nascimento opcional e não no futuro; endereço com CEP de 8 dígitos, rua, número, bairro e cidade obrigatórios, complemento opcional e UF com 2 letras (maiúsculas); telefones com DDD (10 ou 11 dígitos) e sem repetir; documento sem repetir também no `atualizar`; e cliente existente no `atualizar` e no `deletar`.
>- feat: `Cliente`, `Endereco` e `TelefoneCliente` no `persistence.xml`, conferidos pelo `validate` contra o PostgreSQL.
>- docs: Javadoc em todo o pacote `cliente`; README com a lista atual de entidades do `persistence.xml`.
>- test: `ClienteServiceTest` com o DAO em memória (17, no lugar dos 2 com Mockito), `ClienteHibernateDAOTest` com H2 (6) e `ClienteHibernateDAOPostgresTest` (2, só com `-Dcoreerp.banco.testar=true`: lê a Ana com 2 endereços e 2 telefones e não deixa excluí-la, porque ela tem pedidos). 212 testes passando, incluindo os 4 do PostgreSQL.
---

## 25/11/26: Lucas Neves — v8.1.0

>- feat: `PedidoService` com o ciclo de vida do pedido: `registrar` (data e hora do relógio; exige cliente, tipo, forma de entrega, itens e endereço na entrega), `liberarParaProducao` (sinal mínimo da grande encomenda, RN02; baixa do estoque, RN03; alerta de estoque insuficiente que só libera com a confirmação do operador, RN10), `marcarComoPronto`, `sairParaEntrega` (só pedido de entrega), `concluir` (só com saldo zero, RN04; a retirada conclui em PRONTO e a entrega em EM_ROTA), `concluirComExcecao` (Administrativo ou Super Admin, com justificativa) e `cancelar` (perda dos insumos depois da produção, RN08). Também `calcularSinalMinimo`, `calcularSaldoDevedor`, `verificarFaltas` e `listarPorStatus`. Se uma regra impede a operação, nada é gravado.
>- feat: interfaces `PagamentosDoPedido` (`totalPago`, para o M06 implementar) e `ProducaoDoPedido` (faltas, baixa e perda, para ligar ao `BaixaEstoqueService`), para o service não depender dos outros módulos; `ParametrosDoPedido` (percentual do sinal e valor mínimo da grande encomenda; padrão 50% a partir de R$ 500,00 até o M12 existir) e `ExcecaoDeSaldo` (registro da exceção autorizada).
>- refactor: `PedidoDAO.buscarPorTipo(String)`, que devolvia um pedido só e não era usado, virou `listarPorStatus(StatusPedido)`; novo `PedidoEmMemoriaDAO`.
>- test: `PedidoServiceTest` (31) com o DAO em memória e pagamentos e produção falsos, cobrindo os cenários CT06 a CT08, CT10, CT11, CT13 a CT17 e CT21 do escopo. 243 testes passando (4 do PostgreSQL pulados sem o banco).
---

## 26/11/26: Jefferson Lima — v9.0.0

>- feat!: `ProdutoService` e `BaixaEstoqueService` passam a lançar `RegraDeNegocioException` (do `shared`) em vez de `IllegalArgumentException` e `IllegalStateException`, como o README pede para erros de regra: é a exceção que chega à tela pela rede com a mensagem para o usuário. Os DAOs continuam com `IllegalArgumentException`, porque o service confere antes de chamá-los.
---

## 26/11/26: Lucas Neves — v10.0.0

>- fix: `Sessao.temPapel` deixa o Super Admin passar em toda checagem de papel, mesmo quando a tela não o cita (decisão do grupo: ele acessa todas as áreas; RN01, "acesso total").
>- feat: M01 mapeado igual ao banco: `Setor`, `Cargo`, `Funcionario` (sem `n_dependentes` e telefones, que o login não usa) e `LogAuditoria`, no `persistence.xml` e conferidos pelo `validate`. O `PapelDoBanco` lê como "sem papel" os valores antigos do `03_dados.sql` (`PRODUCAO`, `GERENTE`...), para o servidor não quebrar e o Super Admin corrigir pela tela.
>- feat: `FuncionarioDAO` com `FuncionarioHibernateDAO` (um `EntityManager` por operação; o funcionário e a linha do log de auditoria gravados na mesma transação) e `FuncionarioEmMemoriaDAO` para os testes.
>- feat: `UsuarioService` (UC01, UC03, UC04, UC05): `autenticar` (mesma mensagem para login inexistente e senha errada; sem papel válido não entra), `cadastrar` (nome, CPF com 11 dígitos, e-mail, datas, login em minúsculas sem espaço, papel, setor, cargo e senha de pelo menos 8 caracteres; login, CPF e e-mail sem repetir), `atribuirPapel` (não deixa o sistema ficar sem Super Admin) e `redefinirSenha`. Só o Super Admin gerencia usuários, conferido no servidor pelo papel gravado no banco, e toda mudança vai para o `log_auditoria`.
>- feat: `HashDeSenha` com PBKDF2-SHA256 (600.000 repetições e sal aleatório), guardado como `pbkdf2_sha256$repetições$sal$hash` (RNF09). Também confere o SHA-256 em hexadecimal que o `03_dados.sql` usa.
>- feat: contrato `GestaoDeUsuariosRemoto` no `shared`, com `NovoUsuarioDTO`, `UsuarioCadastradoDTO` e `OpcaoDTO` (setor e cargo do formulário). O `UsuarioRemoto` continua só com o `entrar`.
>- feat!: `UsuarioRemotoImpl` e `GestaoDeUsuariosRemotoImpl` no lugar do `UsuarioRemotoProvisorio` (excluído): os usuários de teste `lucas`/`1234` e outros não existem mais. O `AppServidor.publicarModulos` recebe a persistência e só publica o login com o banco conectado; sem Super Admin no banco, avisa no console.
>- feat: aba "Usuários e papéis" (`AbaUsuarios`, só para o Super Admin) com a lista do banco, "Cadastrar usuário" (o formulário volta com o que foi digitado se o servidor recusar), "Trocar papel" e "Redefinir senha"; a matriz da RN01 continua. Sai a tabela fixa de quatro usuários e o texto "Usuário que sai é inativado", porque a tabela `funcionario` não tem uma coluna para isso. `ConexaoHost.gestaoDeUsuarios()`. Alterado na `TelaConfiguracoes` do Guilherme, a pedido.
>- docs: README com o caminho do login, a lista de entidades, os módulos publicados, como criar o primeiro Super Admin e o problema "Usuário ou senha inválidos".
>- test: `PapelDoBancoTest` (3), `FuncionarioHibernateDAOTest` com H2 (8), `HashDeSenhaTest` (8), `UsuarioServiceTest` (25), `UsuarioRemotoImplTest` (2), `GestaoDeUsuariosRemotoImplTest` (6), `SessaoTest` (4), `AbaUsuariosTest` (2), `ServidorRmiTest` com o login real e `PersistenciaPostgresTest` lendo os funcionários do banco. 300 testes (289 no servidor e 11 na estação), com 5 do PostgreSQL pulados sem o banco.
---

## 26/11/26: Lucas Neves — v11.0.0

>- feat: `ProducaoPelaFichaTecnica`, a implementação de verdade do `ProducaoDoPedido`: cada item do pedido vira um `ItemProducao` com o produto do `ProdutoDAO`, e o `BaixaEstoqueService` (M03) confere as faltas (RN10), baixa o estoque (RN03) e registra a perda no cancelamento (RN08). Produto que não está cadastrado gera `RegraDeNegocioException`, sem mexer no estoque. As personalizações (RN07) ainda não mudam o consumo.
>- test: `ProducaoPelaFichaTecnicaTest` (6) com o estoque de insumos em H2, inclusive o `PedidoService` liberando e cancelando um pedido com o estoque de verdade. 306 testes passando (5 do PostgreSQL pulados sem o banco).
>- feat!: `Pedido` mapeado igual ao `01_schema.sql` (tabela `pedido`) e no `persistence.xml`: `@ManyToOne` com o `Cliente` (`id_cliente`) e o `Endereco` (`id_endereco`, vazio na retirada) do M04, no lugar do `int idCliente` e do endereço em texto; `observacoes` em `descricao_pedido`; os itens vêm junto quando o pedido é lido. O `TipoPedidoNoBanco` grava o `BALCAO` como `PRONTA_ENTREGA`, como nos dados do banco.
>- feat!: `ItemPedido` com a chave `(id_pedido, id_produto)` (`ItemPedidoId`), por isso o mesmo produto não entra duas vezes no pedido, e `anotar` para as restrições do cliente (RF10, `observacao_restricao`). A `Personalizacao` deixou de ser entidade, porque o banco não tem tabela para ela, e ganhou o nome do insumo: ao entrar no item, soma o adicional ao `preco_venda` e escreve "com Granulado" / "sem Cebola" na observação. Lido do banco, o item volta com o preço e o texto, sem a lista.
>- feat: `PedidoHibernateDAO` com um `EntityManager` por operação, como o `ClienteHibernateDAO`: cliente, endereço ou produto que não está no banco vira `RegraDeNegocioException`, e cliente com pedido não pode ser excluído.
>- feat: `PedidoService.registrar` exige o cliente e, na entrega, um endereço do próprio cliente.
>- test: `PedidoHibernateDAOTest` com H2 (11), `TipoPedidoNoBancoTest` (5), testes novos no `ItemPedidoTest`, `PersonalizacaoTest`, `PedidoTest` e `PedidoServiceTest`, e o `PersistenciaPostgresTest` lendo os pedidos do `03_dados.sql`. 335 testes, todos verdes também com o PostgreSQL 18 (`validate` e dados de exemplo).
---

## 27/11/26: Lucas Neves — v12.0.0

>- feat: M06 Pagamentos no servidor (assumido pela Dupla 1). `Pagamento` mapeado igual à tabela `pagamento` e no `persistence.xml`: ao ser criado, calcula a taxa da forma de pagamento (2 casas, arredondando a partir da metade, como no `03_dados.sql`) e o valor líquido, e depois não muda. `FormaPagamento` (igual ao CHECK do banco) e `TipoPagamento` (sinal, integral, quitação) no `shared`, porque a tela vai usar.
>- feat: `TaxasDePagamento` com o percentual de cada forma; até o M12 existir, o padrão é o dos dados do banco (dinheiro e Pix 0%, crédito 3,5%, débito 1,5%, boleto 1%).
>- feat: `PagamentoDAO` com `PagamentoHibernateDAO` (um `EntityManager` por operação; pedido que não existe vira `RegraDeNegocioException`) e `PagamentoEmMemoriaDAO`.
>- feat: `PagamentoService`, a implementação de verdade do `PagamentosDoPedido`: `registrar` (RF06, RN11; data e hora atuais ou informadas, nunca futuras; recusa pedido inexistente, cancelado, concluído ou já quitado, e valor acima do saldo; o tipo precisa combinar com o valor: integral é o total de uma vez, quitação zera o saldo depois de um pagamento, sinal deixa saldo), `totalPago` (soma o valor pago, sem descontar as taxas, RN04) e `listarDoPedido`. Ainda não está ligado no `AppServidor`.
>- test: `PagamentoTest` (11), `TaxasDePagamentoTest` (4), `PagamentoServiceTest` (16, com o `PedidoService` de verdade: CT09 com débito a 2%, sinal da grande encomenda liberando a produção) e `PagamentoHibernateDAOTest` com H2 (3); o `PersistenciaPostgresTest` lê os pagamentos do pedido 3 do `03_dados.sql`. 370 testes, todos verdes também com o PostgreSQL 18 (`validate`, leitura e gravação).
>- fix: RN02 — o padrão do `ParametrosDoPedido` passa a cobrar 50% de sinal de toda encomenda, de qualquer valor, como nos pagamentos do `03_dados.sql` (antes só a partir de R$ 500,00, valor provisório). Pedido de balcão continua sem sinal.
>- feat: RF14 — começo do M12 Parâmetros (do Guilherme; assumido pela Dupla 1 em 27/11). `ParametroService` deixa o gerente (Administrativo) ou o Super Admin mudar o percentual do sinal, de 0 a 100 com até 2 casas; o papel é lido do banco. O valor fica num arquivo `.properties` na máquina do servidor (`ParametrosEmArquivoDAO`), porque o `01_schema.sql` ainda não tem tabela de parâmetros; sem o arquivo, vale o padrão de 50%. O `PedidoService` ganhou um construtor que consulta os parâmetros a cada regra, então o percentual novo vale sem reiniciar o servidor. Ainda não está ligado no `AppServidor`.
>- fix!: RN04 — o `concluirComExcecao` recebe o id do funcionário logado e lê o papel dele no banco, como o M01, em vez de confiar no login e no papel mandados pela estação. **Quebra:** a assinatura passa a ser `concluirComExcecao(idPedido, idQuemAutoriza, justificativa)`, e os construtores do `PedidoService` recebem o `FuncionarioDAO`.
>- fix: CT10 — a exceção de saldo é gravada no `log_auditoria` (usuário, data e hora, pedido, saldo e justificativa, até 200 caracteres) na mesma transação que conclui o pedido: novo `PedidoDAO.atualizar(pedido, registro)`. Se o log não puder ser gravado, o pedido também não é concluído.
>- test: `ParametroServiceTest` (6), `ParametrosEmArquivoDAOTest` (4), `PedidoServiceTest` (+5: sinal padrão, Super Admin, papel vindo do banco, log e justificativa longa) e `PedidoHibernateDAOTest` (+2: pedido e log juntos, e nada gravado quando o usuário não existe). 387 testes, todos verdes também com o PostgreSQL 18; o CT10 completo (sinal de 40% configurado, liberação, exceção pela Patrícia e linha no `log_auditoria`) foi conferido num banco temporário.
---

## 27/11/26: Lucas Neves — v13.0.0

>- refactor!: `StatusPedido`, `TipoPedido` e `FormaEntrega` vão para o `shared`, no pacote `coreerp.pedido`, porque as telas de pedidos e a Cozinha precisam ver esses valores (README, seção 1). **Quebra:** quem importava `coreerp.pedido.enums.StatusPedido` (e os outros dois) passa a importar `coreerp.pedido.StatusPedido`. O `TipoPersonalizacao` continua no servidor, em `coreerp.pedido.enums`.
>- feat: passo 4 da base técnica, começando pelos pedidos (M05). Contrato `PedidoRemoto` no `shared` (listar todos, listar por status, buscar, registrar, verificar faltas, liberar para a cozinha, pronto, saiu para entrega, concluir, concluir com exceção de saldo e cancelar), com `PedidoDTO`, `ItemPedidoDTO`, `NovoPedidoDTO`, `NovoItemDTO` e `FaltaInsumoDTO`. O `PedidoRemotoImpl` monta o pedido com o cliente do M04 e o **preço do produto cadastrado** (a estação não manda preço) e devolve o pedido com o nome dos produtos, o total pago (M06), o saldo e o sinal mínimo atual. O `PedidoService` ganhou `listarTodos` e `calcularSaldoDevedor(Pedido)`.
>- feat: o `AppServidor` publica o `PedidoRemoto` quando o banco está conectado, com o `PedidoHibernateDAO`, o `PagamentoService` (M06), o `ParametroService` (M12), a `ProducaoPelaFichaTecnica` (M03) e o `ClienteHibernateDAO` (M04). O arquivo de parâmetros vem de `-Dcoreerp.parametros` (padrão: `.coreerp/parametros.properties` na pasta do usuário) e aparece no console. `ConexaoHost.pedidos()` na estação.
>- docs: README com a opção `-Dcoreerp.parametros`, os módulos publicados e o andamento do passo 4.
>- test: `PedidoPelaRedeTest` (15, com RMI de verdade), `AppServidorTest` (2) e `ServidorRmiTest` com o `PedidoRemoto` publicado. 404 testes, todos verdes também com o PostgreSQL 18; o servidor foi conferido de ponta a ponta num banco temporário com o `03_dados.sql` (os 9 pedidos listados pela rede, um pedido novo registrado com o preço do cadastro, o sinal cobrado ao liberar e o cancelamento).
>- feat: contrato `PagamentoRemoto` no `shared` (registrar e listar os pagamentos do pedido; pagamento gravado não muda nem é apagado, RN04 e RN11), com `PagamentoDTO` e `NovoPagamentoDTO`, e o `PagamentoRemotoImpl` sobre o `PagamentoService`. A estação não manda a taxa nem o valor líquido: o servidor calcula pela forma de pagamento. Sem data e hora, vale a do servidor, porque o relógio da estação pode estar adiantado e o servidor recusa data futura.
>- feat: o `AppServidor` publica o `PagamentoRemoto` junto com o `PedidoRemoto`, os dois com o mesmo `PagamentoService` (`criarPagamentos`) e o `ParametroService` montado à parte (`criarParametros`). `ConexaoHost.pagamentos()` na estação.
>- docs: README com o `PagamentoRemoto` nos módulos publicados e no andamento do passo 4.
>- test: `PagamentoPelaRedeTest` (6, com RMI de verdade) e `ServidorRmiTest` com o `PagamentoRemoto` publicado. 410 testes, todos verdes também com o PostgreSQL 18; conferido de ponta a ponta num banco temporário com o `03_dados.sql` (histórico do pedido 3, sinal do pedido 9 no crédito com a taxa de 3,5%, o pedido liberado para a produção com a baixa do estoque, e os pagamentos recusados).
---

## 28/11/26: Lucas Neves — v13.1.0

>- feat: contrato `ParametroRemoto` no `shared` (M12, RF14), com o `ParametrosDoPedidoDTO`: buscar os parâmetros dos pedidos que valem agora (percentual do sinal e valor a partir do qual a encomenda pede sinal) e mudar o percentual do sinal. O `ParametroRemotoImpl` passa a chamada para o `ParametroService`, que lê no banco o papel de quem pede (Administrativo ou Super Admin) e confere o percentual (0 a 100, até 2 casas).
>- feat: o `AppServidor` publica o `ParametroRemoto` junto com os pedidos e os pagamentos, com o **mesmo** `ParametroService` que o `PedidoService` consulta: o percentual que o gerente muda vale no próximo pedido liberado, sem reiniciar o servidor. `ConexaoHost.parametros()` na estação.
>- docs: README com o `ParametroRemoto` nos módulos publicados e no andamento do passo 4.
>- test: `ParametroPelaRedeTest` (6, com RMI de verdade) e `ServidorRmiTest` com o `ParametroRemoto` publicado. 416 testes, todos verdes.
---

## 28/11/26: Lucas Neves — v13.1.1

>- fix: RN04 e RN08 — pedido cancelado não tem mais saldo devedor nem sinal mínimo. Antes, o `PedidoService` calculava os dois sem olhar o status, e o `PedidoDTO` de um pedido cancelado chegava na estação com o total menos o pago para cobrar (e, na encomenda, com o sinal), embora o pedido cancelado não receba mais pagamento nem vá para a cozinha. Agora `calcularSaldoDevedor` e `calcularSinalMinimo` devolvem `0,00` no cancelado; o `totalPago` continua mostrando o que foi pago, porque a devolução do sinal fica fora do sistema.
>- test: `PedidoServiceTest` (+1) e `PedidoPelaRedeTest` (+1) com o pedido cancelado. 418 testes, todos verdes.
---

## 28/11/26: Lucas Neves — v13.2.0

>- feat: a aba "Regras de negócio" da `TelaConfiguracoes` (desenho do Guilherme, M12) fala com o servidor pelo `ParametroRemoto`. Ao abrir a tela, o sinal mínimo e o valor da grande encomenda vêm do servidor; "Salvar regras" grava o percentual novo, e quem confere o papel (Administrativo ou Super Admin) e o valor (0 a 100, até 2 casas) é o `ParametroService`. O percentual aceita casas (ex.: 40,5%), e o atalho marcado acompanha o valor. Sem servidor, aparece um alerta e o botão fica desativado. O critério de grande encomenda e o momento da baixa de estoque continuam fixos no servidor: os controles ficam desativados, mostrando o que vale (encomenda a partir do valor mínimo, com `>=`; baixa ao entrar em produção), e os outros critérios ficam como melhoria. Saiu a frase "a mudança foi registrada na auditoria", que não era verdade: a mudança de parâmetro não vai para o log.
>- test: `TelaConfiguracoesTest` (4: texto do percentual, atalho, limites dos botões e valor). 422 testes, todos verdes; a aba foi conferida desenhada com um servidor RMI de verdade (40,5% e 50% carregados) e sem servidor.
>- feat: as telas de Pedidos (M05) e do detalhe do pedido falam com o servidor pelo `PedidoRemoto` e pelo `PagamentoRemoto`, e os dados de exemplo saíram. A lista busca os pedidos ao abrir e ao voltar do detalhe, do mais novo para o mais antigo, com total, saldo e status vindos do `PedidoDTO`; o alerta conta as grandes encomendas sem o sinal mínimo (RN02). No detalhe, o pedido e o histórico de pagamentos vêm do servidor, e os botões chamam o servidor: enviar para produção (antes, o alerta de falta de estoque, RN10), marcar como pronto, saiu para entrega, concluir (retirada ou entrega), concluir com exceção (só Administrativo, com justificativa, RN04), registrar pagamento (valor e forma; o tipo Sinal, Integral ou Quitação sai do valor, como o servidor confere) e cancelar (mostra a perda dos insumos, RN08). Com isso somem o `LIMITE_GRANDE_ENCOMENDA = 500` e os 50% fixos do detalhe (o sinal mínimo vem pronto do servidor, com `>=` e o percentual do M12), e o pedido cancelado não mostra mais saldo devedor nem sinal. O cartão "Lucro do pedido", com taxa do Pix, insumos e imposto inventados, virou "O que a loja recebe", com as taxas reais dos pagamentos (RN05). O cancelamento não pede mais motivo, porque o contrato e o banco não guardam motivo.
>- test: `TelaPedidosTest` (7: bloqueio sem sinal, resumo dos itens, entrega, telefone, mensagem de falha e selo de cada status) e `TelaDetalhePedidoTest` (4: botão de avançar, tipo do pagamento, leitura e escrita do valor). 433 testes, todos verdes; a lista e o detalhe foram conferidos com um servidor RMI de verdade (pedido bloqueado, em produção, em rota e cancelado) e sem servidor.
---

## 28/11/26: Lucas Neves — v13.3.0

>- feat: a estação ajusta a escala das telas à resolução (`EscalaDaTela`). Numa tela de alta resolução sem a escala do sistema (no Linux, o Java não lê a escala do Wayland e tudo ficava pequeno demais), o `AppCliente` mede a tela onde está o mouse, escolhe o maior inteiro em que ainda cabem as 1440 × 900 do design (ex.: 2 numa tela 3840 × 2400) e abre de novo com `-Dsun.java2d.uiScale`, que amplia letras, espaços e desenhos por igual. A estação reaberta recebe as mesmas opções (`-Dcoreerp.servidor`...). A escala precisa ser inteira, porque o Java no Linux ignora valores como 1,5. Não reabre quando o sistema já amplia (Windows e macOS), sem tela ou com o depurador ligado. `-Dcoreerp.zoom=N` (1 a 4) escolhe a escala na mão. A `JanelaPrincipal` abre centralizada na tela do usuário, dentro da área livre (sem a barra de tarefas), e maximizada se a tela for menor que o design.
>- docs: README com a opção `-Dcoreerp.zoom`.
>- test: `EscalaDaTelaTest` (7: escala por resolução, tela comum, escala do sistema, zoom digitado, tamanho da janela, comando reaberto e depurador). 440 testes, todos verdes; a reabertura foi conferida nesta máquina (Wayland, telas 2720 × 1536 e 3840 × 2400) com o zoom automático, `1` e `3`.
---

## 29/11/26: Lucas Neves — v13.4.0

>- refactor: o texto do alerta de falta de estoque (RN10) virou `TelaPedidos.alertaDeFaltas`, usado pelo detalhe do pedido e pela Cozinha; `faltaSinal` e `mensagemDeFalha` ficaram públicos para a Cozinha usar.
>- feat: a tela da Cozinha mostra as comandas do servidor pelo `PedidoRemoto`, e os dados de exemplo saíram. "A produzir" tem os pedidos aguardando pagamento que já podem ir para a cozinha (sem grande encomenda esperando o sinal mínimo, RN02), "Em produção" e "Pronto", os pedidos nesses status. A comanda mostra os itens, a observação de cada item em faixa vermelha e a observação do pedido (RF10). O quadro busca os pedidos ao abrir e de novo a cada 10 segundos enquanto está na tela, para a cozinha ver o que o balcão registrou em outra máquina; o topo mostra a hora da última busca e, sem servidor, um alerta. O banco não guarda a hora de entrega, então as comandas seguem a ordem do registro (a mais antiga primeiro), o cabeçalho mostra a hora do pedido e há quanto tempo ele foi feito, e o "atrasado" do design saiu.
>- feat: os botões da Cozinha mudam o status pelo servidor: "Iniciar produção" confere o estoque e, se faltar insumo, pede a confirmação antes de liberar (RN10), o que baixa o estoque (RN03); "Marcar pronto"; e "Saiu para entrega" no pedido de entrega pronto. O pedido de retirada pronto mostra "Aguardando no balcão", porque é concluído na tela de Pedidos. Saíram os botões de voltar uma etapa, porque o fluxo de status não volta (5.5).
>- docs: README com a busca a cada 10 segundos no andamento do passo 3.
>- test: `TelaCozinhaTest` (7: coluna de cada status, encomenda sem sinal fora do quadro, status fora da cozinha, ordem do quadro, tempo desde o registro, linha do item e resumo do topo) e `TelaPedidosTest` (+1, texto do alerta de falta). 448 testes, todos verdes; o quadro foi conferido desenhado com um servidor RMI de exemplo.
---

## 29/11/26: Lucas Neves — v13.4.0

>- feat: o `mvn clean package` monta a pasta de distribuição `target/CoreERP/` (passo 5 da base técnica), para rodar o sistema sem o IntelliJ nem o Maven. O servidor vira `servidor/coreerp-servidor.jar` e a estação `estacao/coreerp-estacao.jar`, cada um com a classe principal e as bibliotecas de `lib/` no manifesto (basta `java -jar`); as bibliotecas de teste ficam de fora. Os 4 scripts do PostgreSQL vão para `banco/`. Sem plugin novo: só o `maven-jar-plugin`, o `maven-dependency-plugin` e o `maven-resources-plugin`, que já estavam na máquina.
>- feat: scripts `rodar-servidor` e `rodar-estacao` em `distribuicao/`, para Windows (`.bat`, dois cliques) e Linux (`.sh`), copiados para a pasta de distribuição com um `LEIA-ME.txt`. Os scripts conferem se o Java está instalado; o do servidor pede a senha do banco (ou usa o arquivo de senhas do PostgreSQL, ou a `COREERP_BANCO_SENHA`) e o da estação pede o IP do servidor (ou recebe como argumento). Outras opções vão na `COREERP_OPCOES`. O `.gitattributes` mantém o `.bat` com fim de linha do Windows e o `.sh` com o do Linux.
>- docs: README com "Rodar sem o IntelliJ", a pasta `distribuicao/` na estrutura e o passo 5 concluído.
>- test: a pasta foi gerada e conferida nesta máquina: o `rodar-servidor.sh` subiu o servidor pelo jar, ligado ao PostgreSQL 18.6, com os 6 módulos; o `rodar-estacao.sh` abriu a estação ligada a ele; com `-Dcoreerp.zoom=2`, a estação reaberta pelo jar continuou achando as bibliotecas. Os `.bat` não foram testados no Windows. 448 testes, todos verdes.
---

## 29/11/26: Lucas Neves — v13.4.0

>- feat: contrato `ProdutoRemoto` (só leitura) no `shared`, com o `ProdutoDTO` (id, nome, preço, custo pela ficha técnica com 2 casas e quantos insumos a ficha tem). O `ProdutoRemotoImpl` lê pelo `ProdutoService` do M03 e devolve o catálogo em ordem alfabética (sem diferenciar acento e maiúscula). O servidor publica com o banco conectado e a estação acessa por `ConexaoHost.produtos()`.
>- feat: a TelaNovoPedido busca no servidor o catálogo (`ProdutoRemoto`) e a regra do sinal (`ParametroRemoto`) cada vez que abre. Saem os dados de exemplo e os valores fixos (`LIMITE_GRANDE_ENCOMENDA = 500`, `PERCENTUAL_SINAL = 50` e a taxa de entrega de R$ 12, que o servidor não cobra). O tipo do pedido vira Balcão/Encomenda, como no `TipoPedido`, e o sinal mínimo segue a regra do servidor: encomenda com total a partir do valor mínimo exige o percentual do gerente (RN02). As formas de pagamento vêm do `FormaPagamento`. Saem os campos de data e hora de entrega, que o banco não guarda (só `data_hora_pedido`; divergência do RF12), e a linha de capacidade do dia, que era de exemplo. Sem rede, a tela mostra o motivo e "Tentar de novo". O passo do cliente continua com dados de exemplo e "Registrar pedido" ainda não grava: o pedido precisa de um cliente cadastrado, e a busca de clientes pela rede (M04) ainda não existe.
>- docs: README com o `ProdutoRemoto` nos módulos do servidor e no andamento do passo 4.
>- test: `ProdutoPelaRedeTest` (3, com RMI de verdade: catálogo vazio, ordem alfabética com preço e custo da ficha, ordem sem acento e maiúscula), `ServidorRmiTest` com o `ProdutoRemoto` publicado e `TelaNovoPedidoTest` (7: total sem taxa, toda encomenda com valor mínimo zero, balcão sem sinal, valor mínimo inclusive, frase da regra, sem regra não inventa sinal, catálogo recarregado). Conferido com o PostgreSQL: o servidor pelo jar devolveu os 7 produtos do `03_dados` com o custo das fichas e a regra de 50%. 458 testes, todos verdes.
---

## 29/11/26: Lucas Neves — v13.4.1

>- fix: o `03_dados.sql` passa a ter as 3 pessoas da loja do escopo (seção 1.1, stakeholders 1 a 3 e RN01) no lugar dos 6 funcionários com papéis antigos: José (`jose`, produção e estoque, Operacional), Leonor (`leonor`, atendimento, Operacional) e Lucas (`lucas`, Administrativo e Super Admin, papel `SUPER_ADMIN`). As produções, despesas, auditorias e movimentações de estoque dos antigos passaram para quem faz aquela tarefa na loja (produção e estoque → José; auxiliar de produção e atendimento → Leonor; gerência e entregas → Lucas, porque os motoboys são terceiros). O cargo "Confeiteira Chefe" virou "Confeiteiro Chefe". Os setores e cargos continuam os 5 de antes, com os mesmos ids. Com isso, o login entra com os 3 sem precisar trocar papel, e o servidor deixa de avisar que não há Super Admin.
>- docs: README com a tabela dos 3 usuários, o primeiro acesso com um `UPDATE` da senha do Lucas (no lugar do `INSERT`) e o aviso para recarregar o banco carregado antes da v13.4.1.
>- test: `PersistenciaPostgresTest.leOsTresFuncionariosDaLojaComOsPapeisDoEscopo` (login, papel, setor e cargo dos 3, na ordem dos ids) no lugar do teste dos papéis antigos.
---

## 29/11/26: Lucas Neves — v14.0.0

>- feat: cadastro de funcionário com os dados do RF20. O `Funcionario` passa a ter o número de dependentes (`n_dependentes`) e os telefones (`TelefoneFuncionario`, tabela `telefone_funcionario`), gravados e apagados junto com ele. O `UsuarioService.cadastrar` confere os dependentes (vazio ou de 0 a 99) e os telefones (só os dígitos, com DDD: 10 ou 11, sem repetir). O novo `UsuarioService.atualizarDados` edita os dados pessoais e trabalhistas (nome, CPF, e-mail, datas, setor, cargo, dependentes e telefones), só pelo Super Admin; o CPF e o e-mail só são conferidos contra os outros funcionários quando mudam, o login, o papel e a senha não mudam por ali, e a edição vai para o `log_auditoria`.
>- feat!: o contrato `GestaoDeUsuariosRemoto` troca o `cadastrarUsuario(NovoUsuarioDTO)` pelo `cadastrarFuncionario(NovoFuncionarioDTO)` e ganha o `listarFuncionarios` e o `atualizarFuncionario`. O `NovoUsuarioDTO` sai; entram o `DadosDoFuncionarioDTO` (dados do RF20), o `NovoFuncionarioDTO` (dados + login, senha e papel) e o `FuncionarioDTO` (o que volta pela rede). Quebra quem chamava o `cadastrarUsuario`. Na estação, o formulário que ficava dentro da `AbaUsuarios` virou o `FormularioDeFuncionario` (cadastro com login, papel e senha; edição sem eles) e o `CadastroDeFuncionario` (as janelas e a chamada ao servidor, reabrindo o formulário com o que foi digitado quando o servidor recusa). O botão "Cadastrar usuário" da aba abre esse formulário.
>- feat: o módulo RH do menu foi ligado com a `TelaFuncionarios`, só para o Super Admin (`Modulo.Acesso.SUPER_ADMIN`): a lista dos funcionários (nome, cargo e setor, e-mail e telefones, admissão, dependentes, papel e login) com "Editar" em cada linha e o botão "Cadastrar funcionário" no cabeçalho. Os outros papéis nem veem o item no menu, e o servidor recusa a lista, o cadastro e a edição deles. A matriz de permissões da aba de usuários mostra o RH junto com "Usuários e papéis".
>- docs: README com o menu RH no primeiro acesso e no andamento do passo 4.
>- test: `UsuarioServiceTest` (+6: dependentes e telefones só com os dígitos; os dois opcionais; telefone sem DDD e dependentes fora da faixa; edição com log; CPF ou e-mail de outro funcionário; funcionário inexistente, dados vazios ou setor errado. O `atualizarDados` entra na conferência do papel), `FuncionarioHibernateDAOTest` (+1: grava os telefones e troca na edição sem deixar linha sobrando), `GestaoDeUsuariosRemotoImplTest` reescrito para o contrato novo (6 → 8), `FormularioDeFuncionarioTest` (7, com o teste da data que saiu do `AbaUsuariosTest`), `TelaFuncionariosTest` (1) e `ModuloTest` (2: só o Super Admin vê o RH). Conferido com o PostgreSQL 18: os 476 testes passam com o `validate` do Hibernate no schema real, e pelo jar da distribuição o Lucas cadastrou um funcionário (que entrou com a senha inicial), editou os dependentes e os telefones da Leonor, o CPF repetido foi recusado e um Operacional foi barrado na lista. 476 testes, todos verdes.
---

## 29/11/26: Lucas Neves — v14.1.0

>- feat: campos limitados na digitação (`Digitacao`, em `visual`). O campo recusa na hora o que passa do tamanho ou do formato, em vez de só avisar ao concluir: CPF com máscara `000.000.000-00` e no máximo 11 dígitos, CNPJ, data `dd/mm/aaaa`, telefone `(dd) dddd-dddd`/`(dd) ddddd-dddd`, vários telefones separados por vírgula (cada um até 11 dígitos), valor em reais (uma vírgula, 2 casas, até 10 dígitos antes da vírgula, como o `NUMERIC(12,2)`), login (minúsculas, sem espaço nem acento), e-mail sem espaço, números e tamanho máximo nos textos livres. Ligado no login, no formulário de funcionário, na redefinição de senha, nas regras e nos dados da loja, no Novo pedido (endereço, observação, sinal, telefone e nome do cliente), no detalhe do pedido (valor e justificativa), no Financeiro (despesa, recebimento e motivo do cancelamento) e nas buscas (80 caracteres).
>- feat: o `FormularioDeFuncionario` confere os campos obrigatórios na ordem da tela antes de enviar: nome, CPF com 11 dígitos, e-mail com @, telefones com DDD (10 ou 11 dígitos), datas, setor, cargo, login e senha com pelo menos 8 caracteres igual à confirmação. O campo com problema fica com a borda vermelha. O CPF vai ao servidor só com os dígitos. A redefinição de senha da `AbaUsuarios` também recusa senha curta.
>- feat: aviso azul "Dados de exemplo: esta tela ainda não usa o servidor" (`Alerta.dadosDeExemplo`) no Dashboard, em Produtos (Jefferson), Estoque (Gustavo), Clientes (Murilo), Fornecedores (Thiago) e nas abas Pagamentos e Loja das Configurações (Guilherme), para ninguém confundir os números fixos com os da loja. O "Salvar dados da loja" deixa de dizer que salvou.
>- feat: "Tentar de novo" nos erros de conexão de Pedidos, detalhe do pedido, Financeiro (Murilo), Cozinha ("Tentar agora"), usuários, funcionários e regras (Guilherme), no lugar de "volta quando a tela for aberta de novo".
>- feat: o alerta do pedido bloqueado sem sinal ganha "Registrar pagamento". Os botões mortos dos alertas passam a filtrar a lista: "Ver produtos" escolhe "Margem abaixo do mínimo" e "Ver itens em ruptura" (antes "Ver lista de compras") escolhe "Ruptura prevista".
>- fix: o status que aparecia com 4 nomes passa a ser "Aguardando pagamento" na lista, nos filtros, na linha do tempo do detalhe e no Dashboard.
>- fix: na janela mínima (1100×680) nada some nem é cortado: os filtros quebram de linha (`LinhaQueQuebra`) em vez de esconder os últimos; as tabelas têm largura mínima nas colunas de valor e de status, com reticências e dica (tooltip) no texto que não cabe; o Financeiro e o Estoque rolam a página quando a tabela não cabe (antes ficava sem nenhuma linha); o valor dos cartões de indicador diminui a fonte para caber; no Novo pedido a coluna do resumo fica mais estreita, os produtos ficam em uma coluna e o "Continuar" fica sempre à vista.
>- fix: o ✓ dos passos concluídos do Novo pedido vira ícone (a fonte Geist não tem o caractere e aparecia um quadrado).
>- test: `DigitacaoTest` (10: máscaras de CPF e data, apagar o separador, telefone fixo e celular, valor, limite, login, número e vários telefones) e o `FormularioDeFuncionarioTest` com o nome como primeiro obrigatório. Todas as telas conferidas em 1440×900 e 1100×680, com o servidor e sem ele. 486 testes, todos verdes.
---

## 29/11/26: Lucas Neves — v14.1.1

>- fix: CPF conferido pelos dígitos verificadores, e não só pelo tamanho (no T11 dos testes nas 3 máquinas, o cadastro aceitou `123.456.789-10`). A regra fica no `shared` (`Documentos.cpfValido`: 11 dígitos, não todos iguais, os 2 verificadores certos) e vale nos dois lados: o `FormularioDeFuncionario` recusa antes de enviar, com a borda vermelha no CPF, e o `UsuarioService` recusa no cadastro e na edição ("O CPF 123.456.789-10 não é válido: confira os dígitos."). Na edição, o CPF que já está gravado não é conferido de novo, para um CPF antigo não travar a edição do resto. O campo continua recebendo no máximo 11 dígitos, digitados ou colados.
>- fix: telefone conferido pelo DDD e pelo tipo, com o máximo bloqueado na digitação e o mínimo conferido ao salvar (`Documentos.comecoDeTelefone` e `problemaNoTelefone`). DDD de 2 dígitos sem zero; depois dele, o celular começa com 9 e tem 11 dígitos com o DDD, e o fixo começa com 2, 3, 4 ou 5 e tem 10. Enquanto a pessoa digita, o campo recusa o zero no DDD, o número que não começa com 9 nem com 2 a 5, o 12º dígito do celular e o 11º do fixo (antes, um fixo aceitava 11). Apagar nunca é bloqueado. O formulário de funcionário, o cadastro de cliente do Novo pedido e o `UsuarioService` dizem o que falta: "O celular … precisa ter 11 dígitos com o DDD", "O telefone fixo … precisa ter 10", "está sem o DDD", "tem o DDD errado" ou "não existe".
>- test: `DocumentosTest` (4: CPF pelos verificadores, tamanho do celular e do fixo, começo de telefone e as mensagens), `UsuarioServiceTest` (+3: CPF com verificador errado, telefones fora da regra e edição que mantém um CPF antigo), `FormularioDeFuncionarioTest` (+2) e `DigitacaoTest` (+4: CPF colado com mais de 11 dígitos, celular e fixo parando no máximo, DDD com zero e número que não existe, apagar no telefone). O `CenarioDeUsuarios` passa a gerar CPFs válidos. 499 testes, todos verdes.
---

## 30/11/26: Murilo Vieira — v14.2.0

>- refactor: pacote `cliente` do servidor refeito conforme a revisão do M04. `Cliente`, `ClienteDAO` e `ClienteHibernateDAO` com o Javadoc reescrito: o que cada método grava e devolve, o que lança (`@throws`), o CPF/CNPJ só com os dígitos, a ordem da lista e os endereços e telefones gravados, apagados e carregados junto com o cliente. As mensagens de recusa do banco viram constantes no `ClienteHibernateDAO`, e o `toString` do cliente passa a mostrar quantos endereços e telefones ele tem. O mapeamento, as regras e as consultas continuam iguais aos da main, então nenhum comportamento muda. `Endereco`, `TelefoneCliente`, `ClienteService` e `ClienteEmMemoriaDAO` voltaram sem mudança.
---

## 30/11/26: Lucas Neves — v14.2.0

>- chore: o merge da `develop-MuriloVieira` traz também o commit de 29/11 que esvaziou o pacote `cliente` para o M04 ser refeito. Como o pacote voltou a ter código, saem os `.gitkeep` que seguravam as pastas vazias.
>- docs: bloco do Murilo de 30/11 escrito pelo integrador. Conferido no merge: 499 testes verdes, também contra o PostgreSQL 18 com o `01_schema` e o `03_dados` (`-Dcoreerp.banco.testar=true`).
>- fix: CPF e CNPJ do cliente conferidos pelos dígitos verificadores, e não só pelo tamanho, como o CPF do funcionário desde a v14.1.1. A regra fica no `shared` (`Documentos.cnpjValido` e `Documentos.problemaNoCpfOuCnpj`) e o `ClienteService` recusa no cadastro e na edição ("O CPF 321.654.987-90 não é válido: confira os dígitos."). Os CPFs e o CNPJ do `03_dados` passam na regra.
>- fix: telefone do cliente pela regra do DDD e do tipo (`Documentos.problemaNoTelefone`: DDD sem zero, celular com 11 dígitos começando com 9, fixo com 10 começando com 2 a 5), no lugar de só 10 ou 11 dígitos. O cliente novo, ou a edição de um cliente, com um telefone que já é de outro cliente é recusado ("O telefone (19) 99123-4567 já é do cliente Ana Paula Ribeiro."), porque o telefone identifica o cliente recorrente (RN09, CT01). `Documentos.telefoneFormatado` mostra o telefone com o DDD e o traço.
>- feat: `ClienteRemoto` (M04) com o `ClienteDTO` (telefones, endereços e o resumo dos pedidos: quantos, quantos nos últimos 12 meses, o último e o total gasto, sem os cancelados; `recorrente()` com 3 ou mais nos últimos 12 meses e `empresa()` pelo CNPJ), o `EnderecoDTO`, o `NovoClienteDTO` e o `NovoEnderecoDTO`. O `ClienteRemotoImpl` usa o `ClienteService` do Murilo e os pedidos gravados: `listarClientes` em ordem alfabética, `cadastrar` (nome, CPF ou CNPJ e telefone, todos obrigatórios) e `adicionarEndereco` (devolve o endereço com o identificador; o endereço recusado não fica no cliente). O servidor publica o `ClienteRemoto` com o banco, e a estação pega por `ConexaoHost.clientes()`.
>- feat: o novo pedido grava pelo servidor. O passo do cliente busca os clientes cadastrados pelo telefone (qualquer um dos telefones do cliente, RN09), mostra os de pedido mais recente quando a busca está vazia, e o "Cadastrar cliente novo" grava na hora com nome, CPF ou CNPJ (campo `Digitacao.cpfOuCnpj`, que troca de máscara no 12º dígito) e telefone. O CPF ou CNPJ é obrigatório porque o banco exige (`cpf_cnpj NOT NULL`), diferente da RN09/RNF03, que pedem só nome e telefone: mudar isso depende de mudar o schema na DataBase antes. Na entrega, o endereço é escolhido entre os do cliente ou adicionado (CEP, rua, número, complemento, bairro, cidade e UF, com `Digitacao.cep` e `Digitacao.uf`). "Registrar pedido" grava o pedido pelo `PedidoRemoto` e, se houve sinal, o pagamento pelo `PagamentoRemoto` (integral se cobre o total, sinal se não), com a forma escolhida; se o pagamento falhar, o aviso diz para registrar pelo detalhe do pedido. O sinal maior que o total é barrado no resumo.
>- feat: a tela de clientes (Murilo) busca a lista no servidor ao abrir, com "Tentar de novo" sem conexão. Sai o aviso de dados de exemplo; os pedidos, o último pedido ("há N dias") e o total gasto são os do banco, o CPF aparece mascarado e o CNPJ inteiro, e a busca também acha pelo CPF. O filtro "Com restrição alimentar" saiu, porque o banco não guarda restrição do cliente (ela fica na observação de cada pedido). A ficha mostra os telefones e os endereços; o "Cadastrar cliente" do cabeçalho explica que o cadastro rápido fica no novo pedido.
>- docs: README com os clientes no andamento do passo 4 e o `ClienteRemoto` na lista de módulos do servidor.
>- test: `DocumentosTest` (+3: CNPJ pelos verificadores, documento do cliente e telefone formatado), `ClienteServiceTest` (+3: verificadores do CPF e do CNPJ, regra do telefone e telefone de outro cliente), `ClientePelaRedeTest` (6, pela rede: lista com o resumo, recorrente, cadastro rápido, recusas, endereço novo), `ClienteRemotoComBancoTest` (2, com o Hibernate: endereços gravados pelo `merge` e endereço recusado que não fica), `ServidorRmiTest` com o `ClienteRemoto`, `TelaNovoPedidoTest` (+5: busca pelo telefone, os 5 mais recentes, linha do cliente, tipo do pagamento, endereço novo na lista), `DigitacaoTest` (+2: CPF ou CNPJ, CEP e UF) e `TelaClientesTest` (3). Conferido com o PostgreSQL 18 (`01_schema` + `03_dados`) pelo jar da distribuição: lista com o resumo dos 9 pedidos, as recusas de telefone de outro cliente, CPF inválido e CPF repetido, cliente novo com endereço, endereço novo na Ana sem mexer nos endereços dos pedidos dela, pedido de entrega e sinal pelo Pix. 523 testes, todos verdes.
---

## 30/11/26: Lucas Neves — v15.0.0

>- feat!: data e hora combinadas da entrega ou da retirada no pedido (RF01). Coluna nova `pedido.data_hora_entrega TIMESTAMP` no `01_schema` e os 9 pedidos do `03_dados` com a data combinada (**o banco precisa ser recarregado**; a `DataBase` do Gustavo ainda não tem a coluna). A encomenda exige a data ("Informe a data e a hora da entrega."), que não pode ter passado; o balcão usa a hora do registro. O `NovoPedidoDTO` e o `PedidoDTO` ganham `dataHoraEntrega`. No Novo pedido, a encomenda pede o dia e a hora (`Digitacao.hora`, `##:##`) e o resumo mostra a data; a lista de Pedidos mostra "Entrega · dd/MM HH:mm"; a Cozinha ordena as comandas pela hora combinada e mostra "Entrega dd/MM" ou "Retirada dd/MM" no cartão.
>- feat!: despesas no banco e contas a receber pelos pedidos e pagamentos (RF03, RF04, RF05). O Financeiro (M08) passa a usar o banco e sai o `provisorio/FinanceiroDeExemplo`. A `ContaPagar` vira entidade da tabela `despesa`, que ganha as colunas `categoria`, `favorecido`, `forma_pagamento`, `comprovante` e `motivo_cancelamento` (todas opcionais; `03_dados` com elas preenchidas). O setor da despesa vem da categoria (entregas → Entrega, insumos e embalagens → Estoque, gás → Produção, o resto → Administrativo), e o funcionário é quem lançou. Cada lançamento, pagamento e cancelamento vai para o `log_auditoria` na mesma transação (RF18). As contas a receber não têm tabela: cada pedido é uma conta (`ContaReceberPelosPedidosDAO`), com o total dos itens, os pagamentos gravados, o vencimento na data combinada e a situação cancelada quando o pedido é cancelado. O "Marcar recebido" do Financeiro grava um pagamento do pedido pelo M06 (sinal, integral ou quitação, com a taxa da forma), e por isso só aceita as formas dos pedidos. O fluxo de caixa usa as duas listas, a partir do saldo inicial de R$ 8.000,00 (`AppServidor.SALDO_INICIAL_DO_CAIXA`). O contrato `FinanceiroRemoto` muda: `lancarDespesa`, `pagarConta` e `cancelarConta` recebem o usuário logado. O Financeiro é do Guilherme e foi assumido pelo integrador (autorizado em 27/11).
>- feat!: mudanças de status e cancelamento do pedido no log de auditoria (RF18). Liberar para produção (com a falta de estoque confirmada, quando houver), marcar pronto, sair para entrega, concluir e cancelar (com o status anterior e a perda de insumos) gravam no `log_auditoria` quem fez, na mesma transação do pedido. O `PedidoRemoto` muda: esses métodos recebem o usuário logado, e o usuário que não existe é recusado sem mexer no pedido. As telas mandam `Sessao.idDoUsuario()`, que fica no `Sessao` para todas usarem. O ajuste de estoque já guarda quem ajustou e o motivo na `movimentacao_estoque`.
>- feat: valor da grande encomenda e taxas por forma de pagamento configuráveis (RF14). O `ParametroService` (M12) guarda os dois no arquivo de parâmetros (`pedido.valorMinimoGrandeEncomenda` e `pagamento.taxa.PIX`...), só pelo Administrativo ou pelo Super Admin; o `PagamentoService` lê as taxas a cada pagamento (os já gravados mantêm a da época). O `ParametroRemoto` ganha `alterarValorMinimoGrandeEncomenda`, `buscarTaxasDePagamento` e `alterarTaxaDePagamento` (`TaxaDePagamentoDTO`). Nas Configurações do Guilherme, o valor da grande encomenda fica editável e é salvo junto com o sinal, e a aba "Pagamentos e taxas" passa a mostrar e editar as taxas do servidor (sai o aviso de dados de exemplo). O momento da baixa de estoque e os acessos de cada papel continuam fixos no código.
>- feat: comanda da cozinha em ESC/POS para a impressora térmica ou em arquivo (RF10). A `Comanda` monta o texto em 48 colunas (papel de 80 mm) com o número em letra dupla, a data combinada, os itens, as restrições e a observação em negrito, na página de código 850, e corta o papel. A `ImpressoraDeComanda` manda para a impressora da estação (`-Dcoreerp.impressora=NOME`) ou, sem ela, grava `comanda-N-data.bin` e a prévia `.txt` em `~/CoreERP/comandas` (`-Dcoreerp.comandas`). O botão da impressora no cartão da Cozinha imprime, e com a impressora configurada a comanda sai sozinha ao iniciar a produção.
>- feat: registro da saída para entrega com entregador, custo e taxa (RF08, `EntregaRemoto`, entidade `Entrega` na tabela `entrega`). A saída completa a entrega já combinada, passa o pedido para "Em rota" pelo `PedidoService` e desfaz a gravação se a mudança de status for recusada. Na Cozinha e no detalhe do pedido, "Saiu para entrega" abre o `DialogoSaidaParaEntrega`.
>- feat: painel com faturamento, lucro e saldos a receber calculados pelo servidor (RF16, `DashboardRemoto`). O `ResultadoService` soma, no período, o faturamento, o custo dos insumos pela ficha técnica (custo de hoje), as taxas, o custo das entregas e os gastos gerais (despesas pagas no Financeiro). O lucro líquido é sem imposto (RN05). A `TelaDashboard` foi reescrita sobre o servidor, com hoje, 7 dias e mês, e sai o aviso de dados de exemplo.
>- feat: estrutura dos requisitos que ainda não têm tela, testada e sem publicar no servidor: lista de compras pelos pedidos em aberto (RF13, `coreerp.compras`), importação de insumos por CSV conferida linha a linha (RF19, `coreerp.importacao`), relatórios de vendas, CMV e margem com exportação em CSV (RF15, `coreerp.relatorio`), anonimização de clientes pela LGPD mantendo os pedidos (RNF03, `coreerp.lgpd`), cópia de segurança com `pg_dump` guardando as 7 mais recentes (RNF05, `coreerp.backup`) e resumo fiscal com o contrato do emissor de nota (RF21/RF09, `coreerp.fiscal`, sem SEFAZ).
>- docs: README com as entregas e o painel na lista de módulos, as opções da impressora e a recarga do banco na v15.0.0.
>- test: data combinada (`PedidoServiceTest` +2, `TelaCozinhaTest`, `TelaPedidosTest`, `TelaNovoPedidoTest` e `DigitacaoTest` +1 cada), Financeiro (`ContaPagarServiceTest` +3 com o log e o setor, `ContaReceberPelosPedidosDAOTest` 4, `FinanceiroPostgresTest` 2), log do pedido (`PedidoServiceTest` +3), parâmetros (`ParametroServiceTest` +3, `ParametroPelaRedeTest` +1, `TelaConfiguracoesTest` +1), comanda (`ComandaTest` 5), entregas (15), painel (10) e a estrutura (19). Conferido com o PostgreSQL 18 (`01_schema` + `03_dados` novos, `-Dcoreerp.banco.testar=true`) e pelo jar da distribuição: pedido 8 pronto e saindo com o entregador (log com quem fez), cancelamento sem usuário recusado, despesa lançada e paga com o log, recebimento pelo Financeiro virando sinal do pedido 9, taxa do Pix e valor da grande encomenda mudados e o painel de novembro. 595 testes, todos verdes.
---

## 30/11/26: Lucas Neves — v15.1.0

>- feat: fornecedores pelo servidor (`FornecedorRemoto`), com o que cada um fornece, as compras do mês e a última compra tirados das entradas de compra do estoque. O cadastro confere o CPF/CNPJ e os telefones e é só do Administrativo e do Super Admin; a conferência de papel do servidor fica na `ConferenciaDePapel`, usada pelos módulos novos. A `TelaFornecedores` sai dos dados de exemplo e ganha o cadastro e a ficha. O `FornecedorDTO` do Thiago ganha os telefones, os insumos, as compras do mês e a última compra (as listas aceitam nulo).
>- feat: estoque pelo servidor (`InsumoRemoto`), com o saldo, o mínimo, a validade, o consumo previsto pelos pedidos aguardando produção nos próximos 7 dias (`ConsumoPrevisto`) e o último fornecedor de cada insumo. A entrada de compra pede o fornecedor e o valor pago; o ajuste para mais, para menos ou a perda exige o motivo. Entradas e ajustes vão para o `log_auditoria` com quem fez, na mesma transação da movimentação (RF18). No `EstoqueInsumoServiceImpl` do Gustavo entram o construtor com o relógio (sem ele, não grava o log, como antes), a conferência do fornecedor e `listarMovimentacoesDesde`; no `MovimentacaoEstoqueDAO`, `listarDesde`. A `TelaEstoque` sai dos dados de exemplo, com as abas Saldos e Movimentações (30, 7 ou 90 dias).
>- feat: lista de compras com a data-limite (RF13) e importação de insumos por CSV (RF19) no Estoque. A data-limite de cada item é a entrega mais próxima entre os pedidos que usam o insumo (`ItemDeCompraDTO.precisaAte`); os itens em ruptura e os mais urgentes vêm primeiro. A importação é tudo ou nada: o CSV é conferido linha a linha, e os insumos entram numa transação só, com o log "Importou N insumos por CSV". Só o Administrativo e o Super Admin importam (o `ImportacaoRemoto.importarInsumos` recebe o usuário logado). O arquivo do Excel no Windows (Windows-1252) é lido sem estragar os acentos.
>- feat: Produtos pelo servidor (`ProdutoRemoto.fichaTecnica`), com o preço, o custo pela ficha técnica (preço de hoje dos insumos), a margem e o que foi vendido no mês. Produto com margem abaixo de 55% aparece em vermelho e no alerta do topo, e "Ver ficha" abre os insumos do produto, do que mais pesa no custo para o que menos pesa. A `TelaProdutos` (M03, do Jefferson) sai dos dados de exemplo; as categorias e a visibilidade saíram porque o banco não tem essas colunas, e o cadastro de produtos continua fora desta versão (o botão "Novo produto" não aparece).
>- feat: lucro real por pedido, resumo fiscal e relatórios em CSV no Financeiro (RF15, RF09). A aba "Lucro por pedido" da `TelaFinanceiro` do Guilherme sai dos dados de exemplo: receita, taxas, insumos, entrega, lucro e margem de cada pedido (RN05), com este mês, mês passado ou os últimos 90 dias, o alerta dos pedidos abaixo de 40% e os cartões de receitas, despesas pagas, imposto estimado (6%, 1ª faixa do Simples Nacional) e resultado. "Exportar CSV" salva vendas por produto, lucro por pedido ou faturamento por dia, que abrem no Excel com os acentos. O servidor publica o `RelatorioRemoto` e o `FiscalRemoto`; a emissão da nota continua sem emissor, porque depende do certificado digital e do credenciamento na SEFAZ.
>- feat: anonimização LGPD na ficha do cliente (RNF03) e cópia de segurança diária (RNF05). Na ficha da `TelaClientes` do Murilo, o Administrativo e o Super Admin anonimizam o cliente: nome, CPF/CNPJ, nascimento, telefones e a rua e o número dos endereços trocados, os pedidos mantidos e a ação no log, tudo numa transação só (`ClientesParaAnonimizar`). O `LgpdRemoto.anonimizarCliente` passa a receber o usuário logado primeiro, e o `ClienteDTO` ganha `anonimizado()` (o cliente anonimizado não conta como empresa). O servidor faz a cópia com o `pg_dump` todo dia às 02:00 (`-Dcoreerp.copias.hora`) na pasta `CoreERP/copias` (`-Dcoreerp.copias`) e guarda as 7 mais recentes; nas Configurações do Guilherme, a aba "Cópia de segurança", só do Super Admin, lista as cópias e faz uma na hora, que vai para o log.
>- docs: README com os módulos novos no console do servidor, as opções das cópias e o passo a passo da cópia, da mídia externa e da restauração; LEIA-ME da distribuição com o `pg_dump`.
>- test: fornecedores (9), estoque (12), lista de compras e importação (+9), produtos (+5), Financeiro (5), LGPD (4 com H2 e 1 na tela), cópia de segurança (7) e configuração do banco e do servidor (+3). Conferido pelo jar da distribuição num PostgreSQL 18 carregado com o `01_schema` e o `03_dados`: os 18 módulos publicados, fornecedor cadastrado, entrada e perda com o log, ajuste sem motivo recusado, lista de compras com a data-limite, CSV importado e recusado na segunda vez, ficha técnica, lucro dos 8 pedidos, os 3 CSV, resumo fiscal, cliente anonimizado (e recusado na segunda vez), cópia feita e restaurada com o `pg_restore`, e o papel errado recusado em cada ação. 650 testes, todos verdes.
---

## 30/11/26: Lucas Neves — v15.2.0

>- feat: dados da loja gravados no servidor e capacidade diária da cozinha nas encomendas (RF12, CT05). A aba Loja das Configurações do Guilherme sai dos dados fixos (classe nova `AbaLoja`): nome, CNPJ, telefone, endereço, regime, imposto estimado, margem mínima e capacidade diária, gravados pelo `ParametroRemoto` no arquivo de parâmetros (chaves `loja.*`) e só pelo Administrativo e o Super Admin. O `PedidoService` recusa a encomenda num dia que já tem o limite de encomendas (0 = sem limite), sem gravar nada. O imposto estimado do Financeiro e a margem mínima dos Produtos passam a vir da loja, em vez de 6% e 55% fixos no código.
>- feat: cadastro e alteração de produtos com a ficha técnica pela `TelaProdutos` do Jefferson (RF02). "Novo produto" e "Alterar produto" (na ficha) abrem o formulário com o nome, o preço e os insumos da ficha, com o custo e a margem calculados enquanto a ficha é montada. O `ProdutoRemoto` ganha `cadastrarProduto` e `atualizarProduto`, só da gestão e com o log; o preço novo vale para os pedidos novos, e os itens já vendidos mantêm o preço do ato da venda (RN14). O `ItemDaFichaDTO` ganha o `idInsumo`.
>- feat: cadastro e alteração de insumos um a um no Estoque. "Novo insumo" na `TelaEstoque` do Gustavo, e o clique na linha abre o cadastro para a gestão (nome, unidade, estoque mínimo, custo e validade). O insumo novo entra com saldo zero (o saldo só muda por entrada, ajuste ou perda), e o nome repetido é recusado. No `EstoqueInsumoService` do Gustavo entram `cadastrarInsumo` e `atualizarInsumo`, com o log; no `InsumoRemoto`, os dois métodos, só da gestão.
>- feat: alterar e excluir cliente pela ficha e cadastro de cliente pela `TelaClientes` do Murilo. Na ficha, qualquer papel altera o nome, o CPF/CNPJ e os telefones (pelo menos um, RN09) e tira endereços que nenhum pedido usou; o Administrativo e o Super Admin excluem o cliente sem pedidos (com pedidos, a ficha indica Anonimizar). "Cadastrar cliente" faz o cadastro rápido do novo pedido. O `ClienteRemoto` ganha `alterarCliente` e `excluirCliente`, com o log, e o `ClienteRemotoImpl` recebe a conferência de papel e a auditoria.
>- test: loja e capacidade (+8), produtos (+6), insumos (+5) e clientes (+5). Conferido pelo jar da distribuição num PostgreSQL 18 carregado com o `01_schema` e o `03_dados`: a loja gravada e recusada para o Operacional, a segunda encomenda do mesmo dia recusada com limite 1 e aceita no dia seguinte, produto cadastrado e alterado com a ficha, nome e insumo repetidos recusados, preço novo sem mudar os itens já vendidos, insumo cadastrado com saldo zero e alterado sem mexer no saldo, cliente alterado com o endereço removido, endereço de pedido e exclusão de cliente com pedidos recusados, e o log de cada ação. 674 testes, todos verdes.
---

## 30/11/26: Lucas Neves — v15.3.0

>- feat: alterar e excluir fornecedor pela ficha da `TelaFornecedores` do Thiago. Na ficha, o Administrativo e o Super Admin alteram o nome, o CPF/CNPJ, o e-mail e os telefones (os que saem da lista são apagados) e excluem o fornecedor que ainda não tem compra registrada no estoque (com compras, a exclusão é recusada, porque o histórico aponta para ele). "Cadastrar fornecedor" e "Alterar" usam o mesmo formulário. O `FornecedorRemoto` ganha `alterarFornecedor` e `excluirFornecedor`, e o `FornecedorRemotoImpl` recebe a auditoria: as duas ações vão para o log.
>- feat: excluir produto que nunca foi vendido pela ficha técnica da `TelaProdutos` do Jefferson ("Excluir produto", só para a gestão). O produto que aparece em algum pedido, cancelado ou não, fica, porque o pedido guarda o item vendido e o preço da época (RN14). A ficha técnica sai junto. O `ProdutoRemoto` ganha `excluirProduto`, com o log, e o `ProdutoRemotoImpl` recebe os pedidos gravados.
>- feat: excluir insumo pelo cadastro do Estoque ("Excluir insumo" ao clicar na linha, só para a gestão) na `TelaEstoque` do Gustavo. Só sai o insumo que não está em nenhuma ficha técnica (a mensagem diz quais fichas tirar) e nunca teve movimentação no estoque. No `EstoqueInsumoService` do Gustavo entra `excluirInsumo`, com o log na mesma transação; no `InsumoRemoto`, o método só da gestão.
>- test: fornecedores (+4), produtos (+2) e insumos (+2). Conferido pelo jar da distribuição num PostgreSQL 18 carregado com o `01_schema` e o `03_dados`: fornecedor com compras alterado (nome, e-mail e telefones trocados e tirados), documento de outro fornecedor recusado, exclusão de fornecedor com compras recusada e sem compras feita (telefones apagados junto), produto vendido recusado e produto novo excluído com a ficha, insumo em ficha e insumo com movimentação recusados e insumo novo excluído, o Operacional recusado em cada ação, e o log de cada uma. 682 testes, todos verdes.
---

## 01/12/26: Lucas Neves — v15.4.0

>- feat: avisos de mudança do servidor para as estações por callback RMI (passo 3 da base técnica, padrão Observer). No `shared`, o `TipoMudanca` (pedidos, clientes, produtos, estoque, fornecedores, financeiro, usuários e parâmetros), o `OuvinteDeMudancas` que cada estação exporta e o `NotificacaoRemoto` para se inscrever; o `Rede` ganha `portaDaEstacao()` (1100, `-Dcoreerp.porta.estacao`). No servidor, a `CentralDeNotificacoes` guarda as estações inscritas e avisa cada uma numa thread separada, para uma estação lenta ou desligada não atrasar quem gravou, e tira da lista a que não responde. O `NotificadorDeMudancas` envolve 13 contratos publicados e avisa só depois de uma gravação que deu certo: `listar*`, `buscar*`, `verificar*`, `conferir*` e as consultas do painel e do financeiro não avisam, e a gravação recusada pela regra de negócio também não. O servidor publica o `NotificacaoRemoto` junto com os módulos.
>- feat: a tela aberta na estação recarrega sozinha quando outra estação grava algo daquela área. A `AssinaturaDeMudancas` exporta o callback na porta 1100 (ou numa livre, com duas estações na mesma máquina), se inscreve no servidor e renova a inscrição a cada 30 segundos, para voltar sozinha quando o servidor reinicia; ao sair da conta ou fechar a janela, ela se desinscreve. A `AreaLogada` repassa o aviso na EDT só para o módulo aberto que mostra aquela área (`moduloInteressado`; um pedido, por exemplo, atualiza Pedidos, Cozinha, Dashboard, Financeiro, Estoque e Clientes). A `Tela` ganha `aoReceberMudanca`, que por padrão recarrega como o `aoAbrir`. A tela de Pedidos recarrega a lista ou o detalhe aberto sem interromper o Novo pedido; nas Configurações do Guilherme, um aviso de usuários recarrega só a aba Usuários. A Cozinha recarrega na hora e mantém a busca a cada 10 segundos para quando o aviso não chega (porta 1100 fechada). A estação passa a anunciar o IP da rede local, como o servidor, para o servidor conseguir chamá-la.
>- feat: raia "Em entrega" na Cozinha. O pedido que saiu para entrega continua no quadro, numa quarta coluna, com o endereço e o bairro de destino. Quitado, o cartão tem "Concluir entrega"; com saldo devedor, mostra "Aguardando quitação" com o valor, e a conclusão fica pela tela de Pedidos (RN04).
>- docs: README com o passo 3 e o passo 4 concluídos, as peças do callback, a porta 1100 nas estações, a opção `-Dcoreerp.porta.estacao` e o que fazer quando a estação não atualiza sozinha; LEIA-ME da distribuição com a porta 1100 no firewall das estações.
>- test: avisos pela rede (`NotificacaoPelaRedeTest` 2: duas estações avisadas só depois da gravação que deu certo, desinscrição e estação desligada tirada da lista), assinatura e módulos interessados (`AreaLogadaMudancaTest` 3), `ServidorRmiTest` com o `NotificacaoRemoto` publicado e `TelaCozinhaTest` com a raia Em entrega. O `RemotoSobDemandaTest` espera a porta do registro liberar antes de recriá-lo, o que acabava com uma falha que aparecia às vezes no Linux (`BindException`). Conferido em 3 máquinas Linux na mesma rede (1 servidor e 2 estações logadas com contas diferentes), com a mudança de uma estação aparecendo na outra sem trocar de tela. 687 testes, todos verdes.
---

## 01/12/26: Lucas Neves — v15.4.1

>- fix: a taxa de entrega cobrada do cliente entra no saldo devedor e na conta a receber do pedido (RN04, RF04, RF08). Antes, a taxa ficava só na entrega: o pedido de entrega era "quitado" e concluído sem ela, e o Financeiro não a cobrava, embora o lucro (RN05) já a contasse como receita. Agora o saldo é o total dos itens mais a taxa registrada na saída, menos os pagamentos, no `PedidoService`, no `PagamentoService` (o pagamento da taxa é aceito como quitação) e no `ContaReceberPelosPedidosDAO`, pela interface nova `TaxaDeEntregaDoPedido`, que o servidor lê da entrega gravada. O `PedidoDTO` ganha `taxaDeEntrega` (o construtor antigo continua, com taxa zero), e o detalhe do pedido mostra a taxa abaixo do total.
>- fix: pagamento com data e hora anteriores ao registro do pedido é recusado (RN11), com a data do registro na mensagem. Antes, o servidor só recusava data futura.
>- test: taxa de entrega no saldo e na conclusão (`PedidoServiceTest` +1), na quitação (`PagamentoServiceTest` +1) e na conta a receber (`ContaReceberPelosPedidosDAOTest` +1); data anterior ao pedido recusada (`PagamentoServiceTest` +1, e dois testes que pagavam antes do registro do pedido passaram a registrá-lo antes). Conferido também com o PostgreSQL 18 (`-Dcoreerp.banco.testar=true`). 691 testes, todos verdes.
---

## 01/12/26: Lucas Neves — [Não lançado]

>- feat: cardápio de adicionais (RN07, RF14). Tabela nova `adicional` (insumo, porção por unidade do produto e preço; cada insumo uma vez só), com a entidade `Adicional` e o `AdicionalHibernateDAO`. O `ProdutoRemoto` ganha `listarAdicionais`, `salvarAdicional` (inclui ou altera pelo insumo) e `excluirAdicional`: qualquer papel lê, só Administrativo e Super Admin alteram, e cada mudança vai para o log de auditoria. Nova aba **Configurações › Adicionais**, que recarrega sozinha quando outra estação muda produtos ou estoque. O insumo que está no cardápio não pode ser excluído. O `03_dados.sql` traz 4 adicionais (morango, chocolate meio amargo, leite condensado e creme de leite).
>- feat: personalização do item do pedido (RN07). No Novo pedido, cada item escolhido tem **Personalizar**: acrescenta adicionais do cardápio, que somam ao preço de cada unidade, e tira ingredientes da ficha técnica, sem custo. O servidor busca a porção e o preço no cardápio e na ficha, recusa o adicional que saiu do cardápio, o ingrediente fora da ficha e o mesmo ingrediente duas vezes, e grava cada personalização na tabela nova `personalizacao_item` (a `Personalizacao` virou `@Embeddable` do `ItemPedido`). A personalização deixa de ir como texto para a observação do item. Ela entra na baixa de estoque (o tirado não sai, o acrescentado sai junto com a ficha), no consumo previsto do estoque e no custo do lucro (RN05), e aparece no detalhe do pedido, no cartão da Cozinha e na comanda. O `NovoItemDTO` e o `ItemPedidoDTO` ganham as listas novas, e os construtores antigos continuam. O insumo usado numa personalização não pode ser excluído.
>- docs: README com as classes do `persistence.xml`, as 22 tabelas e o aviso de recarregar o banco (ou criar só as duas tabelas novas) na v15.5.0.
>- test: cardápio pela rede (`ProdutoPelaRedeTest` +3), `AdicionalHibernateDAOTest` (H2), insumo do cardápio ou de uma personalização que não sai (`InsumoRemotoImplTest` +2), personalização no modelo (`PersonalizacaoTest` +2, `ItemPedidoTest` e `PedidoTest`), gravada e lida com a ordem fixa (`PedidoHibernateDAOTest`), pela rede (`PedidoPelaRedeTest` +2), na baixa de estoque (`BaixaEstoqueServiceTest` +1), no consumo previsto (`ConsumoPrevistoTest` +1) e no custo (`ResultadoServiceTest` +1); na estação, o texto e o preço da personalização (`TelaNovoPedidoTest` +2, `TelaDetalhePedidoTest` +1, `ComandaTest` +1, `ItemPedidoDTOTest`) e o aviso de produtos e estoque para as Configurações (`AreaLogadaMudancaTest` +1); `02_testes.sql` com os testes 15 a 18. Conferido também com o PostgreSQL 18 (`-Dcoreerp.banco.testar=true`) e num pedido de ponta a ponta no banco (gravado, lido com o nome dos insumos e com a baixa sem o ingrediente tirado). 712 testes, todos verdes.
---
