package coreerp.produto.dao;

import coreerp.produto.model.Adicional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Cardápio de adicionais gravado no banco, na tabela {@code adicional}.
 */
public class AdicionalHibernateDAO implements AdicionalDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public AdicionalHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void salvar(Adicional adicional) {
        executarEmTransacao(em -> {
            if (adicional.getIdAdicional() == 0) {
                em.persist(adicional);
            } else {
                em.merge(adicional);
            }
        });
    }

    @Override
    public void deletar(int idAdicional) {
        executarEmTransacao(em -> {
            Adicional adicional = em.find(Adicional.class, idAdicional);
            if (adicional != null) {
                em.remove(adicional);
            }
        });
    }

    @Override
    public Adicional buscarPorId(int idAdicional) {
        return consultar(em -> em.find(Adicional.class, idAdicional));
    }

    @Override
    public List<Adicional> listarTodos() {
        return consultar(em -> em.createQuery("SELECT a FROM Adicional a JOIN FETCH a.insumo ORDER BY a.idAdicional",
                Adicional.class).getResultList());
    }

    @Override
    public Adicional buscarPorInsumo(int idInsumo) {
        return consultar(em -> em.createQuery("SELECT a FROM Adicional a JOIN FETCH a.insumo i WHERE i.idInsumo = :id",
                        Adicional.class)
                .setParameter("id", idInsumo)
                .getResultStream()
                .findFirst()
                .orElse(null));
    }

    private <T> T consultar(Function<EntityManager, T> leitura) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return leitura.apply(em);
        } finally {
            em.close();
        }
    }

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
            throw e;
        } finally {
            em.close();
        }
    }
}
