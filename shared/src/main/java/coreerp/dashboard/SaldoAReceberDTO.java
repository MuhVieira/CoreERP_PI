package coreerp.dashboard;

import coreerp.pedido.StatusPedido;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Um pedido em aberto que ainda tem saldo a receber (RF04, RF07), para o painel.
 *
 * @param idPedido       o pedido
 * @param cliente        o nome do cliente
 * @param status         o status do pedido
 * @param dataHoraPedido quando o pedido foi registrado
 * @param total          o total dos itens (o mesmo total do saldo da tela de Pedidos)
 * @param pago           a soma dos pagamentos registrados
 */
public record SaldoAReceberDTO(int idPedido, String cliente, StatusPedido status, LocalDateTime dataHoraPedido,
                               BigDecimal total, BigDecimal pago) implements Serializable {

    /**
     * O saldo devedor (RN04).
     *
     * @return o total menos o que já foi pago
     */
    public BigDecimal saldo() {
        return total.subtract(pago);
    }
}
