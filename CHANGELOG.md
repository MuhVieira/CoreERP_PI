## 27/10/26: Murilo

>Criação do Changlog para registro de alterações do software.
>
>Refatoração do arquivo Cliente.java para uso do Hibernate que facilita a conexão com o banco de dados. 
---
## 30/10/26: Murilo

>Criação do arquivo persistence.xml com as dependências necessárias para conectar com o banco de dados
>
>Arquivo ClienteEmMemoriaDAO excluído. Este arquivo fazia os métodos de ClienteDAO na memória local pela falta de um banco de dados. Agora com o banco em criação, não é mais necessário
>
>Alterações no arquivo pom.xml para conectar com o banco de dados PostgreSQL.
>
>Criação do arquivo ClienteHibernateDAO. Nele estão os métodos criados no ClienteDAO (Salvar, Atualizar, Deletar, etc...).
---
## 02/11/26 : Lucas Neves

>- Alterações para formatação .md do 'CHANGELOG.md';
>- Alterações no "pom" para o JDK 25, e adição do JUnit para testes, junto as dependências do Maven e PostegreSQL;
>- Configuração para documentação ser feita em JavaDoc
>- Simulação no 'ClienteHibernateDAO': implementação provisória dos métodos deletar, buscarPorId, buscarPorDocumento e listartodos;
>
>**Justificativa da simulação:** a classe ClienteHibernateDAO declara "implements ClienteDAO", e a interface funciona como um contrato: a classe precisa ter todos os métodos dela. Faltavam três métodos e o deletar estava vazio, então o projeto não compilava, e o Maven não rodava nada (nem os testes do módulo de Pedidos). Como o Murilo estava offline, os métodos foram completados para destravar o desenvolvimento. O salvar e o atualizar não foram alterados, e a transação continua dentro do DAO para seguir o padrão do Murilo. É uma versão provisória, marcada no código com o comentário "[SIMULAÇÃO - Lucas, 02/11/2026]": o Murilo pode substituir pela versão dele, e no merge vale a versão dele.
---
## 02/11/26 Lucas Neves

>- Adicionando enum's de pedidos
>- Vale considerar que o 'ItemPedido' é uma lista dependente de produtos, Gustavo deve criar uma lista com todos os produtos no diretório 'produtos.model'
>- Tipagem da classe pedidos -- Em desenvolvimento.
---

## 02/11/26 Lucas Neves

>- Adicionando Getters e Setters para a Classe pedidos
>- Adicionando Constructor vazio para Estanciar objetos
>- Acesso à arrays -- Manipulação de lista
>- Adicionando tipagem para Hibernate JPA
---

## 02/11/26 Lucas Neves

>- Tipando "PedidoDAO" seguindo a mesma estrutura do Murilo
---

## 03/11/26 Lucas Neves

>- Arquivos temporários do draw.io (`.$pedidos-m05.drawio.bkp` e `.dtmp`) removidos do git e adicionados ao `.gitignore`;
>- Novo enum `FormaEntrega` (RETIRADA, ENTREGA) e `TipoPedido` corrigido para BALCAO e ENCOMENDA, conforme o diagrama de classes: o tipo diz se o pedido é feito na hora ou agendado, e a forma diz como ele sai da loja;
>- `Pedido`: o status passa a ser privado, sem setter, e todo pedido novo começa em AGUARDANDO_PAGAMENTO. A mudança de status vai ser feita só pelos métodos `avancarPara()` e `cancelar()` (próxima etapa);
>- `Pedido`: `endereco` e `observacoes` podem ser nulos (pedido de retirada não tem endereço), coluna `forma_entrega` adicionada e `idCliente` provisório até o `Cliente` do Murilo ficar pronto;
>- `Pedido`: lista de itens, `addItem`/`removeItem` e `getItems`/`setItems` comentados até o `ItemPedido` estar pronto;
>- `ItemPedido` movido de `produtos.model` para `pedido.model`, porque o item faz parte do pedido (composição). Da Dupla 2 fica só o `Produto`;
>- Testes de DAO vazios (`PedidoTestDAO` e `PedidoHibernateTestDAO`) removidos. O teste do DAO fica para quando o banco estiver configurado;
>- `StatusPedido.podeIrPara(destino)`: diz se a transição de status é permitida, seguindo o fluxo do item 5.5 (AGUARDANDO_PAGAMENTO → EM_PRODUCAO → PRONTO → EM_ROTA/CONCLUIDO, com cancelamento até EM_ROTA);
>- `StatusPedido.isFinal()`: CONCLUIDO e CANCELADO são estados finais;
>- `StatusPedidoTest` em `src/test/java/org/example/enums` com 8 testes, um para cada linha do fluxo de status e para os estados finais. `mvn test` passando.
---
## 03/11/26: Murilo

>- Reorganização dos pacotes do projeto que estavam desorganizados;
>- Finalização dos métodos do ClienteHibernateDAO;
>- Criação do arquivo Endereco.java no pacote model;
>- Ajuste no mapeamento do Cliente.java, adicionando a coluna "endereço";
>- Criação do ClienteService, que centraliza as regras de negócio do módulo de clientes.
---
## 08/11/26: Jefferson

>- Criação do pacote `provisorio` com a classe `Insumo`: versão provisória do insumo, só com os campos usados pela parte de produtos e fichas técnicas (id, nome, unidade de medida, quantidade em estoque e custo unitário), seguindo a tabela `Insumo` do modelo lógico;
>- Quantidade e custo em `BigDecimal`, para evitar os erros de arredondamento do `double`;
>
>A versão provisória permite desenvolver produtos, ficha técnica e cálculo de custo sem esperar versão final. Quando o definitivo chegar, o pacote `provisorio` é apagado e os imports são trocados.
---
## 09/11/26: Jefferson

>- Criação do pacote `produto.model` com a classe `Produto` (id, nome e preço unitário de venda), seguindo a tabela `Produto` do modelo lógico;
>- As anotações do Hibernate ficam para a etapa de mapeamento com o banco, depois que a ficha técnica e o `Insumo` definitivo estiverem prontos;
>- Os campos `quantidade` e `data_validade` da tabela `Produto` não foram incluídos: como os produtos são feitos sob encomenda, estoque e validade pertencem ao insumo. A confirmar .
---
## 09/11/26: Jefferson

>- Criação da classe `ItemReceita` (ficha técnica), seguindo a tabela `Receita_Contem` do modelo lógico: o insumo e a quantidade usada em uma unidade do produto, na unidade de medida do insumo;
>- `Produto`: lista de itens da ficha técnica, com `adicionarItemReceita`, `removerItemReceita` e `getItensReceita` (somente leitura, para que a ficha técnica só mude pelos métodos do produto);
>- Cálculo do custo (UC16): `ItemReceita.calcularCusto()` (quantidade × custo unitário do insumo) e `Produto.calcularCusto()` (soma dos itens). O `subtotal` da tabela `Receita_Contem` é calculado, e não guardado, por ser um atributo derivado;
>- `ProdutoTest` em `src/test/java/org/example/produto/model` com 5 testes: produto sem ficha técnica, custo de um item, soma dos itens, remoção de item e lista somente leitura. `mvn test` passando.
---
## 10/11/26: Jefferson

>- Criação da interface `ProdutoDAO` em `produto.dao`, seguindo o padrão do `ClienteDAO` (salvar, atualizar, deletar, buscar por id, buscar por nome e listar);
>- Criação do `ProdutoEmMemoriaDAO`, que guarda os produtos na memória, com id gerado em sequência como no banco. Permite desenvolver e testar as regras de produto sem depender do banco; a implementação com Hibernate entra quando o banco estiver configurado;
>- `ProdutoEmMemoriaDAOTest` com 6 testes (geração de id, buscas, atualização, atualização de produto inexistente e exclusão). `mvn test` passando.
---
## 10/11/26: Jefferson

>- Criação do `ProdutoService` em `produto.service`, com as regras do cadastro de produtos e fichas técnicas (UC15, UC16 e UC17): nome obrigatório e sem repetir, preço maior que zero, e itens da ficha técnica com insumo informado, quantidade maior que zero e sem insumo repetido;
>- O produto pode ser cadastrado sem ficha técnica: o cadastro do produto e do preço é do Administrativo (UC17) e a ficha técnica é do Operacional (UC15), em momentos diferentes;
>- Erros seguem o padrão do `ClienteService`: `IllegalArgumentException` para dado inválido e `IllegalStateException` para conflito (nome repetido), com mensagens para o usuário;
>- `calcularCusto(idProduto)` para outros módulos consultarem o custo pelo id (ex.: lucro do pedido, RN05);
>- `ProdutoServiceTest` com 10 testes, um para cada regra. `mvn test` passando.
---
## 10/11/26: Jefferson

>- Contrato provisório `EstoqueInsumoService` no pacote `provisorio`, com o que a baixa de estoque precisa da parte de insumos: buscar o insumo, registrar uma saída de estoque e listar as saídas de um pedido;
>- O contrato permite estoque negativo: pela RN10, a falta de insumo gera alerta e pede confirmação, mas não bloqueia a produção;
>- Implementação provisória `EstoqueInsumoEmMemoria`, o `record` `MovimentacaoEstoque` (insumo, quantidade, motivo, pedido e data/hora) e o `enum` `MotivoMovimentacao` (`PRODUCAO` e `PERDA`);
>- `EstoqueInsumoEmMemoriaTest` com 7 testes, que também servem de referência para o comportamento esperado da versão definitiva. `mvn test` passando.
---

## 11/11/26: Jefferson

>- Criação do pacote `producao` com o `BaixaEstoqueService`: cálculo do consumo de insumos de um pedido pela ficha técnica (quantidade da ficha × quantidade do produto, somando insumos repetidos), alerta de estoque insuficiente (UC19, RN10), baixa do estoque ao entrar em produção (UC18, RN03) e registro de perda no cancelamento depois da produção (RN08);
>- A baixa não bloqueia por falta de estoque: a tela chama `verificarFaltas`, mostra o alerta e só depois da confirmação chama `baixarEstoque`. A baixa confere todos os insumos antes de descontar qualquer um e recusa um pedido que já teve baixa;
>- No cancelamento, o estoque não volta: as saídas do pedido passam de `PRODUCAO` para `PERDA` (nova operação `reclassificarComoPerda` no contrato provisório) e o método devolve o valor perdido;
>- Entrada no formato `ItemProducao` (produto + quantidade), para não depender da classe `Pedido`: a parte de pedidos converte os itens dela nesse formato;
>- Pendente: personalização dos itens (RN07, remover ou adicionar ingrediente), que depende de como a parte de pedidos vai guardar as personalizações;
>- `BaixaEstoqueServiceTest` com 10 testes e mais 1 teste no `EstoqueInsumoEmMemoriaTest`. `mvn test` passando (47 testes).
---
Criação do arquivo ClienteHibernateDAO. Nele estão os métodos criados no ClienteDAO (Salvar, Atualizar, Deletar, etc...).

06/11/26: Lucas Neves

Projeto versionado para o Java 25: no pom.xml, maven.compiler.source/target 26 trocados por maven.compiler.release 25, e no IntelliJ (.idea/misc.xml) SDK ms-25 com nível de linguagem JDK_25.

README.md: pré-requisitos com JDK 25 e Maven, e tutorial de como clonar o repositório e entrar na branch develop_THP.

Criação do CHECKLIST.md com o plano da Dupla 3 (Guilherme e Thiago): introdução com os módulos (base técnica, M01, M12, M08 e M02) e a comunicação com as outras duplas, checklist de desenvolvimento por fase, conclusão com o que é esperado e um anexo sobre o JUnit 6.1.3 e o Surefire 3.6.1 (motivo, versões e como colocar no projeto).

11/11/26: Guilherme

Base técnica (fase 1 do CHECKLIST da Dupla 3): estrutura do projeto e janela principal.

Projeto Maven dividido em 3 módulos. O pom.xml da raiz virou o "pom pai": lista os módulos shared, server e client e guarda num lugar só o Java 25 e as versões das bibliotecas, iguais às da develop (Hibernate 6.6.40, PostgreSQL, H2, JUnit 5, Mockito). O Hibernate e o driver do PostgreSQL ficam só no server; o client depende só do shared.

shared: RegraDeNegocioException e o contrato do login: enum Papel (Operacional, Administrativo, Super Admin), UsuarioDTO sem a senha e a interface remota UsuarioService.

server: AppServidor, ponto de entrada do Host (RMI e Hibernate entram na próxima etapa).

client: design system do protótipo traduzido para Java (pacote visual): Tema com cores, fontes Geist, espaçamentos e raios; ícones Lucide; componentes como botão, card, selo de status, tabela, alertas e filtros. FlatLaf 3.6 como tema do Swing.

client: janela principal com menu lateral filtrado pelo papel do usuário (RN01), cabeçalho de página e tela "em construção" para os módulos ainda sem tela. Cada tela nova é registrada em RegistroDeTelas.

client: tela de login chamando o UsuarioService dentro de SwingWorker. Por enquanto usa o UsuarioServiceProvisorio (usuários de teste no código), que sai quando o login de verdade estiver no Host.


12/11/26: Guilherme

Tela do Dashboard (M02 · RF16): mostra faturamento, lucro bruto, gastos gerais e lucro líquido do período escolhido (hoje, esta semana ou este mês), com a fórmula do RN05 proposta no CHECKLIST (lucro bruto = faturamento − insumos; lucro líquido = lucro bruto − taxas − gastos gerais). Tem também os cards do início do dia: pedidos por status com o alerta de pedido bloqueado, o que entra no caixa hoje, o lucro bruto dia a dia do mês e as contas a pagar da semana. Usa dados de exemplo até o DashboardService existir no Host.


16/11/26: Guilherme

Tela do Financeiro (M08 · RF03, RF04, RF05), com três abas. Contas a pagar e a receber: alerta de lançamentos sem categoria e sem comprovante, indicadores (a pagar, a receber, atrasados e pago no mês, calculados a partir da própria lista), filtros por tipo, situação e categoria, e o botão "Marcar pago" / "Marcar recebido" que atualiza os números na hora. Fluxo de caixa: entradas e saídas por semana, realizado e previsto, com o menor saldo previsto e a reserva mínima. Lucro por pedido: receita menos taxa da forma de pagamento, insumos pela ficha, entrega e imposto estimado. Usa dados de exemplo até os services de contas a pagar e a receber existirem no Host.

Tela de Pedidos (front da Dupla 1, com dados de exemplo): lista com busca e filtro por status, alerta de pedidos sem sinal, detalhe do pedido (andamento, itens com adicional e restrição alimentar, pagamentos, saldo e lucro do pedido; aprovar, avançar status, registrar pagamento e cancelar com motivo) e novo pedido em 3 passos (cliente, itens, entrega e pagamento) com resumo e sinal mínimo (RN02). No passo do cliente, o cadastro de cliente novo fica destacado, com nome e telefone obrigatórios. Os status seguem os nomes do StatusPedido da develop.

Cabeçalho da página: agora acompanha as partes internas de uma tela (ex.: Operação › Pedidos › Novo pedido), mostra os passos do novo pedido no lugar do botão de ação e esconde o botão "Novo pedido" quando ele já está aberto. Com isso, o novo pedido não tem mais uma segunda barra de título dentro da tela.

Tela de Configurações (M12 e M01 · RF14, RF17), com quatro abas. Regras de negócio: sinal mínimo da grande encomenda (RN02), o que conta como grande encomenda (valor, quantidade de unidades e tipo do pedido, com "qualquer critério" ou "todos") e quando o estoque é baixado (RN03); cada regra mostra um exemplo do efeito que muda na hora, e só Administrativo e Super Admin podem salvar (RN01). Usuários e papéis: lista de usuários e o que cada papel pode fazer. Pagamentos e taxas: a taxa de cada forma de pagamento, usada no lucro real do pedido. Loja: dados da empresa. Usa valores de exemplo até o ParametroService existir no Host.

Tela da Cozinha (front da Dupla 1, com dados de exemplo): quadro com as colunas A produzir, Em produção e Pronto, ordenado pela hora de entrega, com as comandas atrasadas em vermelho no topo. Restrição alimentar aparece em faixa forte na comanda (RN07). Os botões movem a comanda entre as colunas e permitem voltar uma etapa; a impressão da comanda fica em tela/PDF no MVP.

Tela de Clientes (front da Dupla 1, com dados de exemplo): lista com busca por nome ou telefone, filtros de recorrentes e de restrição alimentar, ordenação por último pedido, nome ou total gasto, e selos de Recorrente (3 ou mais pedidos em 12 meses, RN09) e da restrição de cada cliente.

Tela de Produtos e Fichas (front da Dupla 2, com dados de exemplo): catálogo com preço, custo pela ficha técnica e margem, filtro por categoria e alerta dos produtos com margem abaixo do mínimo (55%).

Tela de Estoque (front da Dupla 2, com dados de exemplo): saldos de insumos e embalagens com consumo previsto pelos pedidos dos próximos 7 dias, situação (ruptura prevista, acabando ou ok) e alerta de ruptura; aba de movimentações com entradas, saídas pela ficha (RN03), perdas e ajustes.

Tela de Fornecedores (front da Dupla 2, com dados de exemplo): cadastro com contato, prazo de reposição, o que cada um fornece, compras no mês e situação (ativo ou inativo).


## 17/11/26: Lucas Neves — v5.0.0

>- refactor!: pacote raiz `org.example` trocado por `coreerp` em shared, server e client (pastas movidas com `git mv`, `package`/`import`, `groupId` dos 4 poms e `persistence.xml`). Todo `import org.example...` passa a ser `import coreerp...`. 74 testes passando.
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

## 19/11/26: Murilo Vieira — v7.0.0

>- feat: `TelefoneCliente` (tabela `telefone_cliente`) no lugar da lista de `String` no `Cliente`. O construtor completo do `Cliente` passa a receber `List<TelefoneCliente>`.
>- feat: `ClienteService` valida cliente nulo e nome também na atualização, e vincula cada telefone ao cliente antes de salvar.
---


## 18/11/26: Guilherme Carvalho — v7.0.0

>- feat: logo do CoreERP no menu e no login (imagem em `client/src/main/resources/imagens`), login no layout do design do grupo (frase "Tudo no controle.", formulário em cartão, "Primeiro acesso?", servidor da loja e versão do sistema) e ícone no botão Sair. A versão vem do `pom.xml` pelo `versao.properties` (filtering no pom do client).
>- feat: Estoque mostra a validade de cada insumo (âmbar quando vence em até 7 dias, vermelho se já venceu) e filtra o que vence em até 7 dias. Clientes mostra pessoa física ou empresa com CPF/CNPJ, filtra as empresas e busca por CNPJ.
>- feat: Financeiro (M08) no servidor: contas a pagar (lançar, pagar e cancelar com motivo), contas a receber (geradas pelo pedido, recebidas em partes, saldo = total − recebido, RN04) e fluxo de caixa por semana, realizado e previsto (RF03, RF04, RF05). As contas ficam na memória do servidor até o banco ser ligado.
>- Para a Dupla 1: quando o pedido for aprovado, o `PedidoService` chama `ContaReceberService.gerarParaPedido`; a cada pagamento, o `PagamentoService` chama `registrarRecebimentoDoPedido`.
>- test: 37 testes do Financeiro (contas, services e fluxo de caixa).
>- feat: Financeiro pela rede: contrato `FinanceiroRemoto` no `shared`, `FinanceiroRemotoImpl` publicado no `AppServidor` e `ConexaoHost.financeiro()` na estação. O servidor começa com contas de exemplo (`provisorio.FinanceiroDeExemplo`).
>- test: 4 testes do Financeiro com RMI de verdade. O `ServidorRmiTest` passa a esperar os 2 módulos publicados (`UsuarioRemoto` e `FinanceiroRemoto`).
>- feat: tela do Financeiro busca as contas e o fluxo de caixa no servidor: lançar despesa, marcar pago, marcar recebido (inteiro ou em parte) e cancelar com motivo. A aba "Lucro por pedido" continua com dados de exemplo até os Pedidos estarem no servidor.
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

## 23/11/26: Lucas Neves — [Não lançado]

>- docs: Javadoc em todo o módulo `pedido` (`Pedido`, `ItemPedido`, `Personalizacao`, `StatusPedido` com as transições permitidas, `TipoPedido`, `FormaEntrega`, `TipoPersonalizacao`, `PedidoDAO` e `PedidoHibernateDAO`). O `PedidoHibernateDAO` ganhou o construtor vazio explícito só para ter Javadoc. Nenhuma lógica mudou.
---
