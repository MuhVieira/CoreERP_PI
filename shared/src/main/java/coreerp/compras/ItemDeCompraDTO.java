package coreerp.compras;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um insumo da lista de compras (RF13, RN13).
 *
 * @param idInsumo        o insumo
 * @param nome            o nome do insumo
 * @param unidade         a unidade de medida (kg, g, l, un...)
 * @param saldo           o saldo de hoje no estoque
 * @param estoqueMinimo   o estoque mínimo definido pelo comerciante (RN13)
 * @param reservado       o que os pedidos em aberto ainda vão consumir, pela ficha técnica
 * @param saldoPrevisto   o saldo depois de produzir esses pedidos ({@code saldo − reservado})
 * @param comprar         quanto comprar para o saldo previsto voltar ao estoque mínimo
 * @param ruptura         {@code true} se o saldo previsto fica negativo: falta insumo para os pedidos
 */
public record ItemDeCompraDTO(int idInsumo, String nome, String unidade, BigDecimal saldo, BigDecimal estoqueMinimo,
                              BigDecimal reservado, BigDecimal saldoPrevisto, BigDecimal comprar, boolean ruptura)
        implements Serializable {
}
