27/10/26: Murilo

Criação do Changlog para registro de alterações do software.

Refatoração do arquivo Cliente.java para uso do Hibernate que facilita a conexão com o banco de dados. 

30/10/26: Murilo

Criação do arquivo persistence.xml com as dependências necessárias para conectar com o banco de dados

Arquivo ClienteEmMemoriaDAO excluído. Este arquivo fazia os métodos de ClienteDAO na memória local pela falta de um banco de dados. Agora com o banco em criação, não é mais necessário

Alterações no arquivo pom.xml para conectar com o banco de dados PostgreSQL.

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
