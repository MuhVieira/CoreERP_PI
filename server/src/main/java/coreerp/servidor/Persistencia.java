package coreerp.servidor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.hibernate.Session;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Ligação do servidor com o banco: um único {@link EntityManagerFactory} para o servidor inteiro.
 *
 * <p>O {@link EntityManager} não pode ser compartilhado entre chamadas, porque o RMI atende cada
 * estação numa thread diferente. Por isso cada operação abre o seu, pelos métodos
 * {@link #consultar(Function)} e {@link #executarEmTransacao(Consumer)}, e fecha no fim.
 * Os services que já recebem um {@link EntityManagerFactory} (como o {@code EstoqueInsumoServiceImpl})
 * usam {@link #fabrica()}.</p>
 *
 * <p>O {@code persistence.xml} usa {@code hibernate.hbm2ddl.auto=validate}: ao conectar, o Hibernate
 * confere se cada entidade listada bate com as tabelas do banco e não altera nada nelas.</p>
 */
public final class Persistencia implements AutoCloseable {

    /** Nome da unidade de persistência no {@code persistence.xml}. */
    public static final String UNIDADE = "SaborMagiaPU";

    private final EntityManagerFactory fabrica;

    /**
     * Usa uma fábrica já criada, por exemplo a de um banco H2 nos testes.
     *
     * @param fabrica a fábrica de {@link EntityManager}
     */
    public Persistencia(EntityManagerFactory fabrica) {
        this.fabrica = fabrica;
    }

    /**
     * Conecta ao banco da configuração e confere as entidades do {@code persistence.xml}.
     *
     * @param configuracao endereço e credenciais do banco
     * @return a persistência pronta para uso
     * @throws IllegalStateException se não for possível conectar ou se alguma entidade não bater com
     *         o banco; a mensagem traz a configuração (sem a senha) e o motivo
     */
    public static Persistencia conectar(ConfiguracaoBanco configuracao) {
        try {
            testarConexao(configuracao);
            return new Persistencia(Persistence.createEntityManagerFactory(UNIDADE, configuracao.propriedadesJpa()));
        } catch (SQLException | RuntimeException e) {
            throw new IllegalStateException(
                    "Não foi possível usar o banco " + configuracao + ": " + causaRaiz(e).getMessage(), e);
        }
    }

    /**
     * Devolve a fábrica, para os services que controlam os próprios {@link EntityManager}.
     *
     * @return a fábrica de {@link EntityManager} do servidor
     */
    public EntityManagerFactory fabrica() {
        return fabrica;
    }

    /**
     * Roda uma leitura com um {@link EntityManager} só dela, fechado no fim.
     *
     * @param <T> o tipo do resultado
     * @param leitura o que ler do banco
     * @return o resultado da leitura
     */
    public <T> T consultar(Function<EntityManager, T> leitura) {
        EntityManager em = fabrica.createEntityManager();
        try {
            return leitura.apply(em);
        } finally {
            em.close();
        }
    }

    /**
     * Roda uma gravação numa transação: confirma se der certo e desfaz tudo se der erro.
     *
     * @param trabalho o que gravar no banco
     * @throws RuntimeException a mesma exceção lançada pelo trabalho, depois de desfazer a transação
     */
    public void executarEmTransacao(Consumer<EntityManager> trabalho) {
        EntityManager em = fabrica.createEntityManager();
        try {
            em.getTransaction().begin();
            trabalho.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /**
     * Pergunta ao banco o nome e a versão dele, para mostrar no console do servidor.
     *
     * @return por exemplo {@code "PostgreSQL 18.6"}
     */
    public String descricaoDoBanco() {
        return consultar(em -> em.unwrap(Session.class).doReturningWork(conexao -> {
            var dados = conexao.getMetaData();
            return dados.getDatabaseProductName() + " " + dados.getDatabaseProductVersion();
        }));
    }

    /**
     * Fecha a fábrica e as conexões com o banco.
     */
    @Override
    public void close() {
        if (fabrica.isOpen()) {
            fabrica.close();
        }
    }

    private static void testarConexao(ConfiguracaoBanco configuracao) throws SQLException {
        Properties credenciais = new Properties();
        credenciais.setProperty("user", configuracao.usuario());
        if (configuracao.senha() != null) {
            credenciais.setProperty("password", configuracao.senha());
        }
        try (Connection _ = DriverManager.getConnection(configuracao.url(), credenciais)) {
        }
    }

    private static Throwable causaRaiz(Throwable erro) {
        Throwable atual = erro;
        while (atual.getCause() != null && atual.getCause() != atual) {
            atual = atual.getCause();
        }
        return atual;
    }
}
