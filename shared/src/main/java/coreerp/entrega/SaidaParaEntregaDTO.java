package coreerp.entrega;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * O que a estação manda quando o pedido sai para entrega (RF08, UC49).
 *
 * @param idPedido           o pedido que está saindo
 * @param entregador         quem leva o pedido
 * @param custoEntrega       o custo do deslocamento para a loja; {@code null} vale zero
 * @param taxaCobradaCliente a taxa de entrega cobrada do cliente; {@code null} vale zero
 */
public record SaidaParaEntregaDTO(int idPedido, String entregador, BigDecimal custoEntrega,
                                  BigDecimal taxaCobradaCliente) implements Serializable {
}
