package coreerp.produto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um item do cardápio de adicionais (RN07): o insumo que o cliente pode acrescentar a um produto do
 * pedido, com a porção e o preço definidos pela gestão.
 *
 * @param id         o identificador do adicional
 * @param idInsumo   o identificador do insumo acrescentado
 * @param insumo     o nome do insumo
 * @param unidade    a unidade de medida do insumo
 * @param quantidade a porção acrescentada a cada unidade do produto, na unidade do insumo
 * @param preco      quanto o adicional soma ao preço de cada unidade do produto
 */
public record AdicionalDTO(int id, int idInsumo, String insumo, String unidade, BigDecimal quantidade,
                           BigDecimal preco) implements Serializable {
}
