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
