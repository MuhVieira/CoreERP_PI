package coreerp.produto.dao;

import coreerp.produto.model.Produto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementação de {@link ProdutoDAO} que grava os produtos e as fichas técnicas
 * no banco pelo Hibernate (tabelas {@code produto} e {@code receita}).
 *
 * Cada operação abre o próprio {@link EntityManager} e o fecha no fim; as que
 * gravam rodam numa transação, desfeita se der erro.
 */
public class ProdutoHibernateDAO implements ProdutoDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public ProdutoHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void salvar(Produto produto) {
        executarEmTransacao(em -> em.persist(produto));
    }

    @Override
    public void atualizar(Produto produto) {
        executarEmTransacao(em -> {
            if (em.find(Produto.class, produto.getIdProduto()) == null) {
                throw new IllegalArgumentException("Produto com ID " + produto.getIdProduto() + " não foi encontrado.");
            }
            em.merge(produto);
        });
    }

    @Override
    public void deletar(int idProduto) {
        executarEmTransacao(em -> {
            Produto produto = em.find(Produto.class, idProduto);
            if (produto != null) {
                em.remove(produto);
            }
        });
    }

    @Override
    public Produto buscarPorId(int idProduto) {
        return consultar(em -> em.find(Produto.class, idProduto));
    }

    @Override
    public Produto buscarPorNome(String nome) {
        return consultar(em -> {
            List<Produto> encontrados = em.createQuery(
                            "SELECT p FROM Produto p WHERE LOWER(p.nome) = LOWER(:nome)", Produto.class)
                    .setParameter("nome", nome.trim())
                    .getResultList();
            return encontrados.isEmpty() ? null : encontrados.get(0);
        });
    }

    @Override
    public List<Produto> listarTodos() {
        return consultar(em -> em.createQuery("SELECT p FROM Produto p ORDER BY p.idProduto", Produto.class)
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
