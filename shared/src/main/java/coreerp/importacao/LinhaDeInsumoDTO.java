package coreerp.importacao;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Um insumo lido de uma linha do CSV (RF19), já conferido.
 *
 * <p>O saldo não entra pela planilha: ele só muda por movimentação registrada (RN12). O insumo
 * importado começa com saldo zero, e a primeira compra entra pelo Estoque.</p>
 *
 * @param linha         o número da linha no arquivo (a 1 é o cabeçalho)
 * @param nome          o nome do insumo
 * @param unidade       a unidade de medida (kg, g, l, ml, un...)
 * @param estoqueMinimo o estoque mínimo (RN13), com até 3 casas
 * @param custoUnitario o custo de uma unidade, com até 4 casas
 * @param validade      a data de validade, ou {@code null}
 */
public record LinhaDeInsumoDTO(int linha, String nome, String unidade, BigDecimal estoqueMinimo,
                               BigDecimal custoUnitario, LocalDate validade) implements Serializable {
}
