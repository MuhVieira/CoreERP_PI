package coreerp.financeiro.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.model.ContaPagar;
import coreerp.usuario.model.LogAuditoria;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;

import java.util.List;
import java.util.function.Consumer;

/**
 * Implementação de {@link ContaPagarDAO} que guarda as contas na tabela {@code despesa}, pelo
 * Hibernate.
 *
 * <p>Cada operação abre um {@link EntityManager} e fecha ao terminar, como os outros DAOs do
 * servidor, para as duas estações não dividirem a mesma sessão. A conta e o registro de auditoria
 * são gravados na mesma transação: ou entram os dois, ou nenhum.</p>
 */
public class ContaPagarHibernateDAO implements ContaPagarDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO sobre a conexão com o banco.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public ContaPagarHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o banco recusar a conta (setor ou funcionário que não existe)
     */
    @Override
    public void salvar(ContaPagar conta, LogAuditoria registro) {
        executarEmTransacao(em -> {
            em.persist(conta);
            em.persist(registro);
        });
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o banco recusar a mudança
     */
    @Override
    public void atualizar(ContaPagar conta, LogAuditoria registro) {
        executarEmTransacao(em -> {
            em.merge(conta);
            em.persist(registro);
        });
    }

    @Override
    public ContaPagar buscarPorId(long id) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return em.find(ContaPagar.class, (int) id);
        } finally {
            em.close();
        }
    }

    @Override
    public List<ContaPagar> listarTodas() {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return em.createQuery("SELECT c FROM ContaPagar c ORDER BY c.id", ContaPagar.class).getResultList();
        } finally {
            em.close();
        }
    }

    private void executarEmTransacao(Consumer<EntityManager> acao) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            acao.accept(em);
            em.getTransaction().commit();
        } catch (PersistenceException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RegraDeNegocioException(
                    "Não foi possível gravar a despesa: o setor ou o usuário do lançamento não está cadastrado.");
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}
