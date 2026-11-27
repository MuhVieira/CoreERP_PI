package coreerp.pedido;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um item de um pedido já registrado, como as telas de pedidos e a Cozinha mostram.
 *
 * @param idProduto     o identificador do produto
 * @param produto       o nome do produto, ex.: "Bolo de cenoura"
 * @param quantidade    quantas unidades
 * @param precoUnitario o preço de uma unidade no momento da venda, já com os adicionais
 * @param subtotal      o preço unitário vezes a quantidade, com 2 casas
 * @param observacao    as restrições e as personalizações do item, ex.: "sem lactose", ou
 *                      {@code null} se não houver
 */
public record ItemPedidoDTO(int idProduto, String produto, int quantidade, BigDecimal precoUnitario,
                            BigDecimal subtotal, String observacao) implements Serializable {
}
