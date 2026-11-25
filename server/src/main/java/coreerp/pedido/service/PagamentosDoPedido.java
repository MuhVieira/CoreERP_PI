package coreerp.pedido.service;

import java.math.BigDecimal;

/**
 * O que o {@link PedidoService} precisa saber dos pagamentos de um pedido (M06).
 *
 * <p>O módulo de Pagamentos implementa esta interface. Assim o service de pedidos confere o
 * sinal (RN02) e o saldo (RN04) sem depender de como os pagamentos são gravados.</p>
 */
public interface PagamentosDoPedido {

    /**
     * Soma os pagamentos já registrados para um pedido (sinal, integral e quitação, RN11).
     *
     * @param idPedido o identificador do pedido
     * @return o valor total pago; {@code 0} se o pedido não tiver pagamentos
     */
    BigDecimal totalPago(int idPedido);
}
