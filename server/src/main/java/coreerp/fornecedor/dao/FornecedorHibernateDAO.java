package coreerp.fornecedor.dao;

import coreerp.fornecedor.model.Fornecedor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementação de {@link FornecedorDAO} que grava os fornecedores e os telefones
 * no banco pelo Hibernate (tabelas {@code fornecedor} e {@code telefone_fornecedor}).
 *
 * Cada operação abre o próprio {@link EntityManager} e o fecha no fim; as que
 * gravam rodam numa transação, desfeita se der erro.
 */
public class FornecedorHibernateDAO implements FornecedorDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public FornecedorHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void salvar(Fornecedor fornecedor) {
        executarEmTransacao(em -> em.persist(fornecedor));
    }

    @Override
    public void atualizar(Fornecedor fornecedor) {
        executarEmTransacao(em -> {
            if (em.find(Fornecedor.class, fornecedor.getIdFornecedor()) == null) {
                throw new IllegalArgumentException("Fornecedor com ID " + fornecedor.getIdFornecedor() + " não foi encontrado.");
            }
            em.merge(fornecedor);
        });
    }

    @Override
    public void deletar(int idFornecedor) {
        executarEmTransacao(em -> {
            Fornecedor fornecedor = em.find(Fornecedor.class, idFornecedor);
            if (fornecedor != null) {
                em.remove(fornecedor);
            }
        });
    }

    @Override
    public Fornecedor buscarPorId(int idFornecedor) {
        return consultar(em -> em.find(Fornecedor.class, idFornecedor));
    }

    @Override
    public Fornecedor buscarPorDocumento(String cpfCnpj) {
        return consultar(em -> {
            List<Fornecedor> encontrados = em.createQuery(
                            "SELECT f FROM Fornecedor f WHERE f.cpfCnpj = :cpfCnpj", Fornecedor.class)
                    .setParameter("cpfCnpj", cpfCnpj)
                    .getResultList();
            return encontrados.isEmpty() ? null : encontrados.get(0);
        });
    }

    @Override
    public List<Fornecedor> listarTodos() {
        return consultar(em -> em.createQuery("SELECT f FROM Fornecedor f ORDER BY f.idFornecedor", Fornecedor.class)
                .getResultList());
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
     * Roda o trabalho numa transação: confirma se der certo, desfaz se der erro.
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
            throw e;
        } finally {
            em.close();
        }
    }
}
