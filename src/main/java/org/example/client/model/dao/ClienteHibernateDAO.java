package org.example.client.model.dao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.example.client.model.Cliente;
import java.util.List;

public class ClienteHibernateDAO implements ClienteDAO {

    private final EntityManager entityManager;

    public ClienteHibernateDAO(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void salvar(Cliente cliente) {
        try {
            entityManager.getTransaction().begin();
            entityManager.persist(cliente);
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao salvar o cliente no banco: " + e.getMessage(), e);
        }

    }

    public void atualizar (Cliente cliente) {
        try {
            entityManager.getTransaction().begin();
            entityManager.merge(cliente);
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao atualizar o cliente no banco: " + e.getMessage(), e);
        }
    }

    public void deletar (int idCliente) {

    }
}
