package coreerp.insumo.dao;

import jakarta.persistence.EntityManager;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.enums.TipoMovimentacao;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementação de {@link MovimentacaoEstoqueDAO} com Hibernate (JPA).
 */
public class MovimentacaoEstoqueHibernateDAO implements MovimentacaoEstoqueDAO {

    private final EntityManager entityManager;

    /**
     * Cria o DAO.
     *
     * @param entityManager o gerenciador de entidades a usar
     */
    public MovimentacaoEstoqueHibernateDAO(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void salvar(MovimentacaoEstoque movimentacao) {
        entityManager.persist(movimentacao);
    }

    @Override
    public List<MovimentacaoEstoque> listarPorInsumo(int idInsumo) {
        return entityManager
                .createQuery("SELECT m FROM MovimentacaoEstoque m WHERE m.insumo.idInsumo = :idInsumo "
                        + "ORDER BY m.dataHora DESC, m.idMovimentacao DESC", MovimentacaoEstoque.class)
                .setParameter("idInsumo", idInsumo)
                .getResultList();
    }

    @Override
    public List<MovimentacaoEstoque> listarDesde(LocalDateTime inicio) {
        return entityManager
                .createQuery("SELECT m FROM MovimentacaoEstoque m JOIN FETCH m.insumo WHERE m.dataHora >= :inicio "
                        + "ORDER BY m.dataHora DESC, m.idMovimentacao DESC", MovimentacaoEstoque.class)
                .setParameter("inicio", inicio)
                .getResultList();
    }

    @Override
    public List<MovimentacaoEstoque> listarSaidasDoPedido(int idPedido) {
        return listarDoPedido(idPedido, List.of(TipoMovimentacao.SAIDA_PRODUCAO, TipoMovimentacao.PERDA));
    }

    @Override
    public List<MovimentacaoEstoque> listarSaidasDeProducaoDoPedido(int idPedido) {
        return listarDoPedido(idPedido, List.of(TipoMovimentacao.SAIDA_PRODUCAO));
    }

    private List<MovimentacaoEstoque> listarDoPedido(int idPedido, List<TipoMovimentacao> tipos) {
        return entityManager
                .createQuery("SELECT m FROM MovimentacaoEstoque m WHERE m.idPedido = :idPedido "
                        + "AND m.tipo IN :tipos ORDER BY m.idMovimentacao", MovimentacaoEstoque.class)
                .setParameter("idPedido", idPedido)
                .setParameter("tipos", tipos)
                .getResultList();
    }
}
