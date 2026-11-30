package coreerp.entrega;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A entrega de um pedido (RF08), como as estações recebem do servidor.
 *
 * @param id                 o identificador da entrega
 * @param idPedido           o pedido entregue (no máximo uma entrega por pedido)
 * @param entregador         quem levou o pedido (motoboy terceiro, não precisa ser funcionário)
 * @param custoEntrega       o custo do deslocamento para a loja (combustível, diária, taxa fixa)
 * @param taxaCobradaCliente a taxa de entrega cobrada do cliente
 * @param dataHoraSaida      quando o pedido saiu, ou {@code null} se a entrega foi combinada e o
 *                           pedido ainda não saiu
 */
public record EntregaDTO(int id, int idPedido, String entregador, BigDecimal custoEntrega,
                         BigDecimal taxaCobradaCliente, LocalDateTime dataHoraSaida) implements Serializable {

    /**
     * Diz se o pedido já saiu para entrega.
     *
     * @return {@code true} se a data e hora de saída já foram registradas
     */
    public boolean saiu() {
        return dataHoraSaida != null;
    }

    /**
     * O que a entrega deixa para a loja: a taxa cobrada menos o custo do deslocamento (RN05).
     *
     * @return o resultado da entrega; negativo se o custo passou da taxa
     */
    public BigDecimal resultado() {
        return taxaCobradaCliente.subtract(custoEntrega);
    }
}
