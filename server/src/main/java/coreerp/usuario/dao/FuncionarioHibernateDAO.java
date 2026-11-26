package coreerp.usuario.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementação de {@link FuncionarioDAO} que usa o PostgreSQL pelo Hibernate
 * (tabelas {@code funcionario}, {@code setor}, {@code cargo} e {@code log_auditoria}).
 *
 * <p>Segue o mesmo jeito do {@code ClienteHibernateDAO}: cada operação abre o próprio
 * {@link EntityManager} e fecha no fim, porque o servidor atende as duas estações ao mesmo tempo,
 * cada uma numa thread. As gravações rodam numa transação só, com o funcionário e o log juntos.</p>
 */
public class FuncionarioHibernateDAO implements FuncionarioDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public FuncionarioHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public Funcionario buscarPorId(int idFuncionario) {
        return consultar(em -> em.find(Funcionario.class, idFuncionario));
    }

    @Override
    public Funcionario buscarPorLogin(String login) {
        if (login == null) {
            return null;
        }
        return consultar(em -> em.createQuery(
                        "SELECT f FROM Funcionario f WHERE LOWER(f.login) = :login", Funcionario.class)
                .setParameter("login", login.trim().toLowerCase(Locale.ROOT))
                .getResultStream()
                .findFirst()
                .orElse(null));
    }

    @Override
    public List<Funcionario> listarTodos() {
        return consultar(em -> em.createQuery(
                "SELECT f FROM Funcionario f ORDER BY f.nome", Funcionario.class).getResultList());
    }

    @Override
    public boolean cpfEmUso(String cpf) {
        return consultar(em -> em.createQuery(
                        "SELECT COUNT(f) FROM Funcionario f WHERE f.cpf = :cpf", Long.class)
                .setParameter("cpf", cpf)
                .getSingleResult()) > 0;
    }

    @Override
    public boolean emailEmUso(String email) {
        return consultar(em -> em.createQuery(
                        "SELECT COUNT(f) FROM Funcionario f WHERE LOWER(f.email) = :email", Long.class)
                .setParameter("email", email.trim().toLowerCase(Locale.ROOT))
                .getSingleResult()) > 0;
    }

    @Override
    public long contarPorPapel(Papel papel) {
        return consultar(em -> em.createQuery(
                        "SELECT COUNT(f) FROM Funcionario f WHERE f.papel = :papel", Long.class)
                .setParameter("papel", papel)
                .getSingleResult());
    }

    @Override
    public void cadastrar(Funcionario novo, LogAuditoria registro) {
        executarEmTransacao(em -> {
            em.persist(novo);
            em.persist(registro);
        });
    }

    @Override
    public void atualizar(Funcionario funcionario, LogAuditoria registro) {
        executarEmTransacao(em -> {
            if (em.find(Funcionario.class, funcionario.getIdFuncionario()) == null) {
                throw new IllegalArgumentException(
                        "Funcionário com ID " + funcionario.getIdFuncionario() + " não foi encontrado.");
            }
            em.merge(funcionario);
            em.persist(registro);
        });
    }

    @Override
    public List<Setor> listarSetores() {
        return consultar(em -> em.createQuery("SELECT s FROM Setor s ORDER BY s.nome", Setor.class)
                .getResultList());
    }

    @Override
    public List<Cargo> listarCargos() {
        return consultar(em -> em.createQuery("SELECT c FROM Cargo c ORDER BY c.nome", Cargo.class)
                .getResultList());
    }

    @Override
    public Setor buscarSetor(int idSetor) {
        return consultar(em -> em.find(Setor.class, idSetor));
    }

    @Override
    public Cargo buscarCargo(int idCargo) {
        return consultar(em -> em.find(Cargo.class, idCargo));
    }

    /**
     * Roda uma leitura sem transação e fecha o {@link EntityManager} no fim.
     *
     * @param leitura o que ler
     * @param <T>     o tipo do resultado
     * @return o resultado da leitura
     */
    private <T> T consultar(Function<EntityManager, T> leitura) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return leitura.apply(em);
        } finally {
            em.close();
        }
    }

    /**
     * Roda o trabalho numa transação: confirma se der certo e desfaz tudo se der erro.
     * Se o banco recusar por um valor repetido (login, CPF ou e-mail), o erro vira uma
     * {@link RegraDeNegocioException}, que a tela consegue mostrar.
     *
     * @param trabalho o que gravar
     */
    private void executarEmTransacao(Consumer<EntityManager> trabalho) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            trabalho.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (foiRecusadoPeloBanco(e)) {
                throw new RegraDeNegocioException(
                        "Não foi possível gravar o usuário: o login, o CPF ou o e-mail já está cadastrado.");
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /**
     * Diz se o erro veio de uma restrição do banco, procurando nas causas.
     *
     * @param erro o erro lançado na gravação
     * @return {@code true} se alguma causa for uma {@link ConstraintViolationException}
     */
    private static boolean foiRecusadoPeloBanco(RuntimeException erro) {
        if (!(erro instanceof PersistenceException)) {
            return false;
        }
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException) {
                return true;
            }
        }
        return false;
    }
}
