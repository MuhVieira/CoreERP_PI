package coreerp.pedido.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.StatusPedido;
import coreerp.pedido.model.Pedido;
import coreerp.usuario.model.LogAuditoria;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementação de {@link PedidoDAO} que guarda os pedidos no banco de dados, nas tabelas
 * {@code pedido} e {@code item_pedido}, pelo Hibernate.
 *
 * <p>Cada operação abre um {@link EntityManager} e fecha ao terminar, como o
 * {@code ClienteHibernateDAO}. Por isso o pedido volta com o cliente, o endereço e os itens já
 * carregados. Os itens são gravados junto com o pedido. Se o banco recusar a gravação por uma
 * chave estrangeira (cliente, endereço ou produto que não existe), o erro vira uma
 * {@link RegraDeNegocioException} com a mensagem para o usuário.</p>
 */
public class PedidoHibernateDAO implements PedidoDAO {

    private static final String DADO_NAO_CADASTRADO =
            "Não foi possível gravar o pedido: o cliente, o endereço ou algum produto não está cadastrado.";

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Cria o DAO sobre a conexão com o banco.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do banco
     */
    public PedidoHibernateDAO(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    /**
     * {@inheritDoc}
     *
     * <p>O identificador é definido pelo banco e fica no próprio pedido.</p>
     *
     * @throws RegraDeNegocioException se o cliente, o endereço ou algum produto não estiver cadastrado
     */
    @Override
    public void salvar(Pedido pedido) {
        executarEmTransacao(em -> em.persist(pedido), DADO_NAO_CADASTRADO);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Os itens tirados do pedido são apagados do banco, e os acrescentados são gravados.</p>
     *
     * @throws IllegalArgumentException se não existir pedido com esse identificador
     * @throws RegraDeNegocioException  se o endereço ou algum produto novo não estiver cadastrado
     */
    @Override
    public void atualizar(Pedido pedido) {
        executarEmTransacao(em -> {
            if (em.find(Pedido.class, pedido.getIdPedido()) == null) {
                throw new IllegalArgumentException("Pedido com ID " + pedido.getIdPedido() + " não foi encontrado.");
            }
            em.merge(pedido);
        }, DADO_NAO_CADASTRADO);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Os itens são apagados junto. Se o pedido não existir, nada acontece.</p>
     *
     * @throws RegraDeNegocioException se o pedido já tiver pagamento, entrega ou movimentação de
     *         estoque registrados
     */
    @Override
    public void atualizar(Pedido pedido, LogAuditoria registro) {
        executarEmTransacao(em -> {
            if (em.find(Pedido.class, pedido.getIdPedido()) == null) {
                throw new IllegalArgumentException("Pedido com ID " + pedido.getIdPedido() + " não foi encontrado.");
            }
            em.merge(pedido);
            em.persist(registro);
        }, "Não foi possível gravar o pedido e o log de auditoria: o usuário do registro não está cadastrado.");
    }

    @Override
    public void deletar(int idPedido) {
        executarEmTransacao(em -> {
            Pedido pedido = em.find(Pedido.class, idPedido);
            if (pedido != null) {
                em.remove(pedido);
            }
        }, "O pedido já tem pagamento, entrega ou baixa de estoque registrados e não pode ser excluído: cancele o pedido.");
    }

    /**
     * {@inheritDoc}
     *
     * @return o pedido, com o cliente, o endereço e os itens, ou {@code null} se não existir
     */
    @Override
    public Pedido buscarPorId(int idPedido) {
        return consultar(em -> em.find(Pedido.class, idPedido));
    }

    /**
     * {@inheritDoc}
     *
     * <p>A ordem é pela data e hora do pedido, do mais antigo para o mais novo.</p>
     */
    @Override
    public List<Pedido> listarPorStatus(StatusPedido status) {
        return consultar(em -> em.createQuery(
                        "SELECT p FROM Pedido p WHERE p.statusPedido = :status ORDER BY p.dataHoraPedido, p.idPedido",
                        Pedido.class)
                .setParameter("status", status)
                .getResultList());
    }

    /**
     * {@inheritDoc}
     *
     * <p>A ordem é pela data e hora do pedido, do mais antigo para o mais novo.</p>
     */
    @Override
    public List<Pedido> listarPedidos() {
        return consultar(em -> em.createQuery(
                        "SELECT p FROM Pedido p ORDER BY p.dataHoraPedido, p.idPedido", Pedido.class)
                .getResultList());
    }

    private <T> T consultar(Function<EntityManager, T> leitura) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return leitura.apply(em);
        } finally {
            em.close();
        }
    }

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
