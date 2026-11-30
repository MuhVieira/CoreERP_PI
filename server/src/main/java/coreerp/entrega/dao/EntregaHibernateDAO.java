package coreerp.entrega.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.entrega.model.Entrega;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * {@link EntregaDAO} que grava no banco pelo Hibernate (tabela {@code entrega}).
 *
 * <p>Cada operação abre e fecha o próprio {@link EntityManager}, porque as estações chamam o
 * servidor ao mesmo tempo. As gravações rodam numa transação, desfeita se der erro. Se o banco
 * recusar por uma restrição (segunda entrega do mesmo pedido, pedido que não existe, valor
 * negativo), o erro vira uma {@link RegraDeNegocioException}.</p>
 */
public class EntregaHibernateDAO implements EntregaDAO {

    private static final String RECUSADA = "O banco recusou a entrega: confira se o pedido existe e se ele já "
            + "não tem outra entrega.";

    private final EntityManagerFactory fabrica;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param fabrica a fábrica de {@link EntityManager} do banco
     */
    public EntregaHibernateDAO(EntityManagerFactory fabrica) {
        this.fabrica = fabrica;
    }

    @Override
    public void salvar(Entrega entrega) {
        executarEmTransacao(em -> em.persist(entrega));
    }

    @Override
    public void atualizar(Entrega entrega) {
        executarEmTransacao(em -> em.merge(entrega));
    }

    @Override
    public void remover(int idEntrega) {
        executarEmTransacao(em -> {
            Entrega entrega = em.find(Entrega.class, idEntrega);
            if (entrega != null) {
                em.remove(entrega);
            }
        });
    }

    @Override
    public Entrega buscarPorPedido(int idPedido) {
        return consultar(em -> em.createQuery("SELECT e FROM Entrega e WHERE e.idPedido = :pedido", Entrega.class)
                .setParameter("pedido", idPedido)
                .getResultStream().findFirst().orElse(null));
    }

    @Override
    public List<Entrega> listarTodas() {
        return consultar(em -> em.createQuery("SELECT e FROM Entrega e ORDER BY e.idEntrega", Entrega.class)
                .getResultList());
    }

    private <T> T consultar(Function<EntityManager, T> leitura) {
        EntityManager em = fabrica.createEntityManager();
        try {
            return leitura.apply(em);
        } finally {
            em.close();
        }
    }

    private void executarEmTransacao(Consumer<EntityManager> trabalho) {
        EntityManager em = fabrica.createEntityManager();
        try {
            em.getTransaction().begin();
            trabalho.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (foiRecusadoPeloBanco(e)) {
                throw new RegraDeNegocioException(RECUSADA);
            }
            throw e;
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
