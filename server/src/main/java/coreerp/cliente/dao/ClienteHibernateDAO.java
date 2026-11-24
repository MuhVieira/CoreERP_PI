package coreerp.cliente.dao;

import coreerp.cliente.model.Cliente;
import coreerp.comum.RegraDeNegocioException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementação de {@link ClienteDAO} que grava os clientes, os endereços e os
 * telefones no banco pelo Hibernate (tabelas {@code cliente}, {@code endereco} e
 * {@code telefone_cliente}).
 *
 * Cada operação abre o próprio {@link EntityManager} e o fecha no fim, porque o
 * servidor atende várias estações ao mesmo tempo; as que gravam rodam numa
 * transação, desfeita se der erro.
 */
public class ClienteHibernateDAO implements ClienteDAO {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public ClienteHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void salvar(Cliente cliente) {
        executarEmTransacao(em -> em.persist(cliente),
                "Não foi possível gravar o cliente: algum dado já está cadastrado.");
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se um endereço removido já foi usado em um pedido
     */
    @Override
    public void atualizar(Cliente cliente) {
        executarEmTransacao(em -> {
            if (em.find(Cliente.class, cliente.getIdCliente()) == null) {
                throw new IllegalArgumentException("Cliente com ID " + cliente.getIdCliente() + " não foi encontrado.");
            }
            em.merge(cliente);
        }, "Não foi possível gravar o cliente: um endereço removido já foi usado em um pedido.");
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o cliente já tiver pedidos registrados
     */
    @Override
    public void deletar(int idCliente) {
        executarEmTransacao(em -> {
            Cliente cliente = em.find(Cliente.class, idCliente);
            if (cliente != null) {
                em.remove(cliente);
            }
        }, "O cliente tem pedidos registrados e não pode ser excluído.");
    }

    @Override
    public Cliente buscarPorId(int idCliente) {
        return consultar(em -> em.find(Cliente.class, idCliente));
    }

    @Override
    public Cliente buscarPorDocumento(String cpfCnpj) {
        return consultar(em -> {
            List<Cliente> encontrados = em.createQuery(
                            "SELECT c FROM Cliente c WHERE c.cpfCnpj = :cpfCnpj", Cliente.class)
                    .setParameter("cpfCnpj", cpfCnpj)
                    .getResultList();
            return encontrados.isEmpty() ? null : encontrados.get(0);
        });
    }

    @Override
    public List<Cliente> listarTodos() {
        return consultar(em -> em.createQuery("SELECT c FROM Cliente c ORDER BY c.idCliente", Cliente.class)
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
     * Quando o banco recusa a gravação por uma restrição (chave estrangeira ou valor
     * repetido), o erro vira uma {@link RegraDeNegocioException} com a mensagem informada.
     *
     * @param trabalho              o que gravar
     * @param mensagemSeBancoRecusar a mensagem para o usuário quando o banco recusar
     */
    private void executarEmTransacao(Consumer<EntityManager> trabalho, String mensagemSeBancoRecusar) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            trabalho.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (foiRecusadoPeloBanco(e)) {
                throw new RegraDeNegocioException(mensagemSeBancoRecusar);
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /**
     * Diz se o erro veio de uma restrição do banco, procurando nas causas.
     *
     * @param erro o erro lançado na gravação
     * @return {@code true} se alguma causa for uma {@link ConstraintViolationException}
     */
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
