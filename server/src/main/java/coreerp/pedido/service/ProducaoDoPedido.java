package coreerp.pedido.service;

import coreerp.pedido.model.Pedido;
import coreerp.producao.model.FaltaInsumo;

import java.math.BigDecimal;
import java.util.List;

/**
 * O que o {@link PedidoService} precisa do estoque de insumos quando o pedido entra em produção
 * ou é cancelado depois disso.
 *
 * <p>A implementação usa a ficha técnica dos produtos e o {@code BaixaEstoqueService} (M03).
 * Assim o service de pedidos aplica a RN03, a RN08 e a RN10 sem depender de como o estoque é
 * gravado.</p>
 */
public interface ProducaoDoPedido {

    /**
     * Lista os insumos sem estoque suficiente para produzir o pedido (RN10). Não altera o estoque.
     *
     * @param pedido o pedido que vai entrar em produção
     * @return os insumos que faltam; lista vazia se o estoque for suficiente
     */
    List<FaltaInsumo> verificarFaltas(Pedido pedido);

    /**
     * Desconta do estoque os insumos usados pelo pedido, com uma saída de produção por insumo
     * (RN03).
     *
     * @param pedido o pedido que está entrando em produção
     */
    void baixarEstoque(Pedido pedido);

    /**
     * Registra como perda os insumos já baixados de um pedido cancelado em produção (RN08).
     *
     * @param idPedido o identificador do pedido cancelado
     * @return o valor perdido em insumos
     */
    BigDecimal registrarPerda(int idPedido);
}
