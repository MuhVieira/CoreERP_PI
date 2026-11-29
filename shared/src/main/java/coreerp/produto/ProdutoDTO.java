package coreerp.produto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um produto do catálogo (M03), como as telas de produtos e de novo pedido mostram.
 *
 * @param id            o identificador do produto, o que vai no {@code NovoItemDTO}
 * @param nome          o nome do produto (ex.: "Bolo de pote")
 * @param precoUnitario o preço de venda de uma unidade
 * @param custoFicha    o custo de uma unidade pela ficha técnica (UC16), com 2 casas; zero se o
 *                      produto não tiver ficha
 * @param itensNaFicha  quantos insumos a ficha técnica tem
 */
public record ProdutoDTO(int id, String nome, BigDecimal precoUnitario, BigDecimal custoFicha, int itensNaFicha)
        implements Serializable {
}
