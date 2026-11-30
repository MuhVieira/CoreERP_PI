package coreerp.compras;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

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
 * @param precisaAte      a entrega (ou retirada) mais próxima entre os pedidos que usam o insumo, que é a
 *                        data-limite da compra; {@code null} quando o insumo só está abaixo do mínimo
 */
public record ItemDeCompraDTO(int idInsumo, String nome, String unidade, BigDecimal saldo, BigDecimal estoqueMinimo,
                              BigDecimal reservado, BigDecimal saldoPrevisto, BigDecimal comprar, boolean ruptura,
                              LocalDateTime precisaAte)
        implements Serializable {
}
