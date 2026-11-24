package coreerp.cliente.dao;
import coreerp.cliente.model.Cliente;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;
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
            if (cliente.getEndereco() != null && cliente.getEndereco().getIdEndereco() > 0) {
                cliente.setEndereco(entityManager.merge(cliente.getEndereco()));
            }
            entityManager.persist(cliente);
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao salvar o cliente no banco: " + e.getMessage(), e);
        }
    }

    @Override
    public void atualizar(Cliente cliente) {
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

    @Override
    public void deletar(int idCliente) {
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

    @Override
    public Cliente buscarPorId(int idCliente) {
        String jpql = "SELECT c FROM Cliente c LEFT JOIN FETCH c.endereco WHERE c.idCliente = :id";
        TypedQuery<Cliente> query = entityManager.createQuery(jpql, Cliente.class);
        query.setParameter("id", idCliente);
        try {
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @Override
    public Cliente buscarPorDocumento(String cpfCnpj) {
        String jpql = "SELECT c FROM Cliente c LEFT JOIN FETCH c.endereco WHERE c.cpfCnpj = :doc";
        TypedQuery<Cliente> query = entityManager.createQuery(jpql, Cliente.class);
        query.setParameter("doc", cpfCnpj);
        try {
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @Override
    public List<Cliente> listarTodos() {
        String jpql = "SELECT c FROM Cliente c LEFT JOIN FETCH c.endereco";
        return entityManager.createQuery(jpql, Cliente.class).getResultList();
    }
}