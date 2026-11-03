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

## 02/11/26 Lucasa Neves

>- Tipando "PedidoDAO" seguindo a mesma estrutura do Murilo
---