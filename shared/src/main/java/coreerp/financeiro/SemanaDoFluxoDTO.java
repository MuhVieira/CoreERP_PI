package coreerp.financeiro;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Uma semana do fluxo de caixa (M08, RF05).
 *
 * <p>Nas semanas que já passaram, as entradas e saídas são o que aconteceu de verdade
 * (realizado). Da data de hoje em diante, são o que está previsto pelas contas pendentes.</p>
 *
 * @param inicio        primeiro dia da semana
 * @param fim           último dia da semana
 * @param entradas      dinheiro que entrou (ou vai entrar) na semana
 * @param saidas        dinheiro que saiu (ou vai sair) na semana
 * @param saldoNoFim    saldo do caixa no último dia da semana
 * @param menorSaldo    menor saldo do caixa num dia da semana
 * @param diaMenorSaldo dia em que o caixa fica com o menor saldo
 * @param andamento     se a semana já passou, está em andamento ou ainda vai começar
 */
public record SemanaDoFluxoDTO(LocalDate inicio, LocalDate fim, BigDecimal entradas, BigDecimal saidas,
                               BigDecimal saldoNoFim, BigDecimal menorSaldo, LocalDate diaMenorSaldo,
                               Andamento andamento) implements Serializable {

    /** Em que ponto a semana está em relação a hoje. */
    public enum Andamento {
        /** A semana inteira já passou: só valores realizados. */
        REALIZADA,
        /** Hoje está dentro da semana: realizado até hoje e previsto depois. */
        EM_ANDAMENTO,
        /** A semana ainda vai começar: só valores previstos. */
        PREVISTA
    }
}
