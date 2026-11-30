package coreerp.produto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um insumo da ficha técnica de um produto, com o custo pelo preço de hoje do insumo.
 *
 * @param idInsumo      o identificador do insumo
 * @param insumo        o nome do insumo
 * @param unidade       a unidade de medida do insumo
 * @param quantidade    quanto o produto usa
 * @param custoUnitario o custo de uma unidade do insumo
 * @param custo         quanto o insumo pesa no custo do produto ({@code quantidade × custoUnitario})
 */
public record ItemDaFichaDTO(int idInsumo, String insumo, String unidade, BigDecimal quantidade,
                             BigDecimal custoUnitario, BigDecimal custo) implements Serializable {
}
