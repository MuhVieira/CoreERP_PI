package coreerp.pagamento.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.model.Pagamento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;

/**
 * Implementação de {@link PagamentoDAO} que guarda os pagamentos no banco de dados, na tabela
 * {@code pagamento}, pelo Hibernate.
 *
 * <p>Cada operação abre um {@link EntityManager} e fecha ao terminar, como o
 * {@code PedidoHibernateDAO}. Se o banco recusar a gravação por uma regra da tabela (pedido que
 * não existe, valor ou taxa fora do permitido), o erro vira uma {@link RegraDeNegocioException}
 * com a mensagem para o usuário.</p>
 */
public class PagamentoHibernateDAO implements PagamentoDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO sobre a conexão com o banco.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public PagamentoHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o banco recusar o pagamento (por exemplo, pedido que não
     *         está cadastrado)
     */
    @Override
    public void salvar(Pagamento pagamento) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(pagamento);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (foiRecusadoPeloBanco(e)) {
                throw new RegraDeNegocioException(
                        "Não foi possível gravar o pagamento: o pedido não está cadastrado ou o valor não é válido.");
            }
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Pagamento> listarPorPedido(int idPedido) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return em.createQuery("SELECT p FROM Pagamento p WHERE p.idPedido = :idPedido"
                            + " ORDER BY p.dataHoraPagamento, p.idPagamento", Pagamento.class)
                    .setParameter("idPedido", idPedido)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public List<Pagamento> listarTodos() {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return em.createQuery("SELECT p FROM Pagamento p ORDER BY p.dataHoraPagamento, p.idPagamento",
                    Pagamento.class).getResultList();
        } finally {
            em.close();
        }
    }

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
