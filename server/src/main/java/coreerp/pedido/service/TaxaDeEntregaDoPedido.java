package coreerp.pedido.service;

import java.math.BigDecimal;

/**
 * A taxa de entrega cobrada do cliente em cada pedido (RF08), que entra no saldo devedor (RN04) e
 * na conta a receber do pedido (RF04).
 *
 * <p>A taxa fica na entrega (M07) e é registrada na saída do pedido. Antes da saída, e nos pedidos
 * de retirada, ela vale zero.</p>
 */
@FunctionalInterface
public interface TaxaDeEntregaDoPedido {

    /** Para quem não registra entregas: a taxa é sempre zero. */
    TaxaDeEntregaDoPedido NENHUMA = idPedido -> BigDecimal.ZERO;

    /**
     * Devolve a taxa de entrega cobrada do cliente no pedido.
     *
     * @param idPedido o identificador do pedido
     * @return a taxa, ou zero se o pedido ainda não tem entrega registrada
     */
    BigDecimal taxaDe(int idPedido);
}
