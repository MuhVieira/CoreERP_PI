package coreerp.pagamento;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Um pagamento registrado (M06), como o histórico de pagamentos do pedido mostra.
 *
 * @param id           o identificador do pagamento
 * @param idPedido     o pedido pago
 * @param valorPago    o valor recebido do cliente
 * @param forma        a forma de pagamento
 * @param tipo         sinal, integral ou quitação
 * @param taxaAplicada a taxa da forma de pagamento, que é custo da loja (RN05)
 * @param valorLiquido o valor pago menos a taxa
 * @param dataHora     quando o pagamento foi recebido
 */
public record PagamentoDTO(int id, int idPedido, BigDecimal valorPago, FormaPagamento forma, TipoPagamento tipo,
                           BigDecimal taxaAplicada, BigDecimal valorLiquido, LocalDateTime dataHora)
        implements Serializable {
}
