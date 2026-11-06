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