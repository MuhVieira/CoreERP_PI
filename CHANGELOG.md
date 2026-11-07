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