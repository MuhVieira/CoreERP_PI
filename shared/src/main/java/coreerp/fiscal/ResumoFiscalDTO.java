package coreerp.fiscal;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * O resumo de receitas e despesas de um período, com a estimativa de imposto (RF09, RF21).
 *
 * <p>É uma estimativa para o comerciante se planejar, não a apuração oficial: a alíquota é a que
 * ele informar (ex.: a faixa do Simples Nacional em que está).</p>
 *
 * @param inicio            o primeiro dia, inclusive
 * @param fim               o último dia, inclusive
 * @param receitas          o faturamento do período (itens mais taxas de entrega, sem cancelados)
 * @param despesas          as despesas pagas no período
 * @param aliquota          a alíquota usada, em porcentagem (ex.: {@code 6.00})
 * @param impostoEstimado   a receita vezes a alíquota
 */
public record ResumoFiscalDTO(LocalDate inicio, LocalDate fim, BigDecimal receitas, BigDecimal despesas,
                              BigDecimal aliquota, BigDecimal impostoEstimado) implements Serializable {

    /**
     * O que sobra depois das despesas e do imposto estimado.
     *
     * @return receitas − despesas − imposto estimado
     */
    public BigDecimal resultado() {
        return receitas.subtract(despesas).subtract(impostoEstimado);
    }
}
