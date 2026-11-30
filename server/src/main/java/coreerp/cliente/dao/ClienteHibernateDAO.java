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
 * Implementação de {@link ClienteDAO} que grava os clientes no banco pelo
 * Hibernate (tabelas {@code cliente}, {@code endereco} e {@code telefone_cliente}).
 *
 * <p>Cada operação abre o próprio {@link EntityManager} e o fecha no fim, porque
 * as 2 estações chamam o servidor ao mesmo tempo e um {@code EntityManager} não
 * pode ser usado por duas threads. As operações que gravam rodam numa transação,
 * desfeita se der erro. Os endereços e os telefones são gravados e apagados junto
 * com o cliente, pela cascata, e já vêm carregados ao ler o cliente.</p>
 *
 * <p>Se o banco recusar a gravação por uma restrição (CPF/CNPJ repetido, endereço
 * já usado em pedido, cliente com pedidos), o erro vira uma
 * {@link RegraDeNegocioException} com a mensagem para o usuário.</p>
 */
public class ClienteHibernateDAO implements ClienteDAO {

    private static final String DADO_JA_CADASTRADO =
            "Não foi possível gravar o cliente: algum dado já está cadastrado.";
    private static final String ENDERECO_USADO_EM_PEDIDO =
            "Não foi possível gravar o cliente: um endereço removido já foi usado em um pedido.";
    private static final String CLIENTE_COM_PEDIDOS =
            "O cliente tem pedidos registrados e não pode ser excluído.";

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO usando a fábrica de conexões do servidor.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public ClienteHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o CPF/CNPJ ou um telefone repetido for
     *                                 recusado pelo banco
     */
    @Override
    public void salvar(Cliente cliente) {
        executarEmTransacao(em -> em.persist(cliente), DADO_JA_CADASTRADO);
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se um endereço removido já foi usado em um
     *                                 pedido
     */
    @Override
    public void atualizar(Cliente cliente) {
        executarEmTransacao(em -> {
            if (em.find(Cliente.class, cliente.getIdCliente()) == null) {
                throw new IllegalArgumentException(
                        "Cliente com ID " + cliente.getIdCliente() + " não foi encontrado.");
            }
            em.merge(cliente);
        }, ENDERECO_USADO_EM_PEDIDO);
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o cliente tiver pedidos registrados
     */
    @Override
    public void deletar(int idCliente) {
        executarEmTransacao(em -> {
            Cliente cliente = em.find(Cliente.class, idCliente);
            if (cliente != null) {
                em.remove(cliente);
            }
        }, CLIENTE_COM_PEDIDOS);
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
     * Se o banco recusar por uma restrição, lança a mensagem para o usuário.
     *
     * @param trabalho               o que gravar
     * @param mensagemSeBancoRecusar a mensagem mostrada se o banco recusar
     * @throws RegraDeNegocioException se o banco recusar a gravação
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
     * Diz se o erro veio de uma restrição do banco (chave única, chave
     * estrangeira ou CHECK), procurando a {@link ConstraintViolationException}
     * nas causas.
     *
     * @param erro o erro da gravação
     * @return {@code true} se o banco recusou por uma restrição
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
