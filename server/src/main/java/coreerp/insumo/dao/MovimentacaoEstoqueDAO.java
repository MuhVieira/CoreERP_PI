package coreerp.insumo.dao;

import coreerp.insumo.model.MovimentacaoEstoque;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Acesso ao banco para {@link MovimentacaoEstoque}. Os métodos não abrem nem fecham
 * transação: quem controla a transação é o serviço de estoque.
 */
public interface MovimentacaoEstoqueDAO {

    /**
     * Grava uma movimentação nova.
     *
     * @param movimentacao a movimentação a gravar
     */
    void salvar(MovimentacaoEstoque movimentacao);

    /**
     * Lista o histórico de um insumo, da movimentação mais recente para a mais antiga.
     *
     * @param idInsumo o identificador do insumo
     * @return as movimentações do insumo
     */
    List<MovimentacaoEstoque> listarPorInsumo(int idInsumo);

    /**
     * Lista as movimentações de todos os insumos a partir de um momento, da mais recente para a
     * mais antiga.
     *
     * @param inicio o primeiro momento que entra
     * @return as movimentações do período
     */
    List<MovimentacaoEstoque> listarDesde(LocalDateTime inicio);

    /**
     * Lista as saídas (produção ou perda) de um pedido, na ordem em que foram registradas.
     *
     * @param idPedido o identificador do pedido
     * @return as saídas do pedido
     */
    List<MovimentacaoEstoque> listarSaidasDoPedido(int idPedido);

    /**
     * Lista só as saídas de produção de um pedido, na ordem em que foram registradas.
     *
     * @param idPedido o identificador do pedido
     * @return as saídas de produção do pedido
     */
    List<MovimentacaoEstoque> listarSaidasDeProducaoDoPedido(int idPedido);
}
