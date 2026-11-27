package coreerp.pagamento;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Um pagamento recebido, como a tela do pedido monta para registrar (RF06).
 *
 * <p>A taxa e o valor líquido não vão junto: o servidor calcula pela forma de pagamento.</p>
 *
 * @param idPedido o pedido pago
 * @param valor    o valor recebido do cliente, até o saldo devedor
 * @param forma    a forma de pagamento
 * @param tipo     sinal, integral ou quitação, que precisa combinar com o valor
 * @param dataHora quando o pagamento foi recebido, para registrar um pagamento antigo; use
 *                 {@code null} para a data e a hora do servidor, porque o relógio da estação pode
 *                 estar adiantado e o servidor recusa data futura
 */
public record NovoPagamentoDTO(int idPedido, BigDecimal valor, FormaPagamento forma, TipoPagamento tipo,
                               LocalDateTime dataHora) implements Serializable {
}
