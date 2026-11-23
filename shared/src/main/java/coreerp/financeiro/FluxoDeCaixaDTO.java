package coreerp.financeiro;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Fluxo de caixa de um período, semana a semana (M08, RF05).
 *
 * @param inicio             primeiro dia do período
 * @param fim                último dia do período
 * @param saldoHoje          saldo do caixa hoje (saldo inicial + tudo que já entrou − tudo que já saiu)
 * @param entradasPrevistas  o que ainda vai entrar de hoje até o fim do período
 * @param saidasPrevistas    o que ainda vai sair de hoje até o fim do período
 * @param menorSaldoPrevisto o menor saldo que o caixa vai ter de hoje até o fim do período
 * @param diaMenorSaldo      o dia desse menor saldo
 * @param reservaMinima      saldo mínimo que a loja quer manter no caixa
 * @param semanas            as semanas do período, em ordem
 */
public record FluxoDeCaixaDTO(LocalDate inicio, LocalDate fim, BigDecimal saldoHoje,
                              BigDecimal entradasPrevistas, BigDecimal saidasPrevistas,
                              BigDecimal menorSaldoPrevisto, LocalDate diaMenorSaldo,
                              BigDecimal reservaMinima, List<SemanaDoFluxoDTO> semanas) implements Serializable {

    /**
     * Diz se o caixa vai ficar abaixo da reserva mínima em algum dia do período.
     *
     * @return {@code true} se o menor saldo previsto for menor que a reserva mínima
     */
    public boolean ficaAbaixoDaReserva() {
        return menorSaldoPrevisto.compareTo(reservaMinima) < 0;
    }
}
