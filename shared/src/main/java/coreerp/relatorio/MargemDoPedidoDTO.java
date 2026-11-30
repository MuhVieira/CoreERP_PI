package coreerp.relatorio;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * O lucro de um pedido pela RN05, para o relatório de margem por pedido (RF15).
 *
 * @param idPedido       o pedido
 * @param cliente        o nome do cliente
 * @param dataHoraPedido quando o pedido foi registrado
 * @param receita        os itens mais a taxa de entrega cobrada
 * @param custoInsumos   o custo dos insumos pela ficha técnica
 * @param taxas          o que as formas de pagamento descontaram
 * @param custoEntrega   o custo do deslocamento da entrega
 */
public record MargemDoPedidoDTO(int idPedido, String cliente, LocalDateTime dataHoraPedido, BigDecimal receita,
                                BigDecimal custoInsumos, BigDecimal taxas, BigDecimal custoEntrega)
        implements Serializable {

    /**
     * O lucro líquido do pedido (RN05, sem imposto estimado).
     *
     * @return a receita menos os insumos, as taxas e a entrega
     */
    public BigDecimal lucro() {
        return receita.subtract(custoInsumos).subtract(taxas).subtract(custoEntrega);
    }

    /**
     * A margem do pedido, em porcentagem da receita.
     *
     * @return a margem com 1 casa; zero se não houve receita
     */
    public BigDecimal margem() {
        if (receita.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return lucro().multiply(new BigDecimal("100")).divide(receita, 1, RoundingMode.HALF_UP);
    }
}
