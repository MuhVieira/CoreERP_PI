package org.example.cliente.dao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.example.cliente.model.Cliente;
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
        try {
            entityManager.getTransaction().begin();
            Cliente cliente = entityManager.find(Cliente.class, idCliente);
            if (cliente != null) {
                entityManager.remove(cliente);
            }
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao deletar o cliente do banco: " + e.getMessage(), e);
        }
    }

    public Cliente buscarPorId (int idCliente) {
        return entityManager.find(Cliente.class, idCliente); //.find() só funciona quando é chave primária
    }

    public Cliente buscarPorDocumento (String cpfCnpj) {
        String jpql = "SELECT c FROM Cliente c WHERE c.cpfCnpj = :doc";
        TypedQuery<Cliente> query = entityManager.createQuery(jpql, Cliente.class);
        query.setParameter("doc", cpfCnpj);
        try {
            return query.getSingleResult();
        } catch (Exception e) {
            return null;
        }
    }

    public List<Cliente> listarTodos() {
        String jpql = "SELECT c FROM Cliente c";
        return entityManager.createQuery(jpql, Cliente.class).getResultList();
    }
}
