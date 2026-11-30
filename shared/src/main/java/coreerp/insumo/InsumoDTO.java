package coreerp.insumo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Um insumo ou embalagem como o Estoque mostra.
 *
 * @param idInsumo         o identificador no banco
 * @param nome             o nome
 * @param unidade          a unidade de medida (g, ml, un...)
 * @param saldo            a quantidade em estoque agora (pode ser negativa, RN10)
 * @param estoqueMinimo    o estoque mínimo (RN13)
 * @param custoUnitario    o custo de uma unidade, com até 4 casas (ex.: R$ 0,0045 por grama)
 * @param validade         a validade do lote em estoque, ou {@code null}
 * @param consumoPrevisto  quanto os pedidos dos próximos 7 dias vão consumir pela ficha técnica
 * @param pedidos          quantos desses pedidos usam o insumo
 * @param ultimoFornecedor o fornecedor da última entrada de compra, ou {@code null}
 */
public record InsumoDTO(int idInsumo, String nome, String unidade, BigDecimal saldo, BigDecimal estoqueMinimo,
                        BigDecimal custoUnitario, LocalDate validade, BigDecimal consumoPrevisto, int pedidos,
                        String ultimoFornecedor) implements Serializable {

    /**
     * O saldo depois do consumo previsto.
     *
     * @return o saldo menos o consumo dos próximos 7 dias
     */
    public BigDecimal saldoPrevisto() {
        return saldo.subtract(consumoPrevisto);
    }
}
