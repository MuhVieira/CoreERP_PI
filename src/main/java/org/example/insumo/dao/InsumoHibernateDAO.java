package org.example.insumo.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.example.insumo.model.Insumo;

import java.util.List;

/**
 * Implementação de {@link InsumoDAO} com Hibernate (JPA).
 */
public class InsumoHibernateDAO implements InsumoDAO {

    private final EntityManager entityManager;

    /**
     * Cria o DAO.
     *
     * @param entityManager o gerenciador de entidades a usar
     */
    public InsumoHibernateDAO(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void salvar(Insumo insumo) {
        entityManager.persist(insumo);
    }

    @Override
    public Insumo buscarPorId(int idInsumo) {
        return entityManager.find(Insumo.class, idInsumo);
    }

    @Override
    public Insumo buscarPorIdParaAtualizar(int idInsumo) {
        return entityManager.find(Insumo.class, idInsumo, LockModeType.PESSIMISTIC_WRITE);
    }

    @Override
    public List<Insumo> listarTodos() {
        return entityManager
                .createQuery("SELECT i FROM Insumo i ORDER BY i.nome", Insumo.class)
                .getResultList();
    }

    @Override
    public List<Insumo> buscarPorNome(String trecho) {
        String texto = trecho == null ? "" : trecho.trim().toLowerCase();
        return entityManager
                .createQuery("SELECT i FROM Insumo i WHERE LOWER(i.nome) LIKE :texto ORDER BY i.nome", Insumo.class)
                .setParameter("texto", "%" + texto + "%")
                .getResultList();
    }

    @Override
    public List<Insumo> listarAbaixoDoMinimo() {
        return entityManager
                .createQuery("SELECT i FROM Insumo i WHERE i.quantidadeEstoque < i.estoqueMinimo ORDER BY i.nome",
                        Insumo.class)
                .getResultList();
    }
}
