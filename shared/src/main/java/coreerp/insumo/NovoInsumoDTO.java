package coreerp.insumo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * O cadastro de um insumo como a tela do estoque manda ao servidor (M03, RN13). O saldo não vem
 * aqui: ele só muda pelas movimentações (RN12).
 *
 * @param nome          o nome do insumo
 * @param unidade       a unidade de medida (ex.: {@code g}, {@code ml}, {@code un})
 * @param estoqueMinimo abaixo dele o insumo entra nos alertas da lista de compras (RN13)
 * @param custoUnitario o custo de uma unidade, com até 4 casas
 * @param validade      a validade do lote atual, ou {@code null}
 */
public record NovoInsumoDTO(String nome, String unidade, BigDecimal estoqueMinimo, BigDecimal custoUnitario,
                            LocalDate validade) implements Serializable {
}
