package coreerp.dashboard;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Tudo o que o painel principal mostra de uma vez (RF16).
 *
 * @param periodo    o período escolhido
 * @param resultado  o resultado do período
 * @param aReceber   os pedidos em aberto (de qualquer data) com saldo a receber, do mais antigo para
 *                   o mais recente
 * @param calculadoEm quando o servidor fez as contas
 */
public record PainelDTO(PeriodoDoPainel periodo, ResultadoDoPeriodoDTO resultado, List<SaldoAReceberDTO> aReceber,
                        LocalDateTime calculadoEm) implements Serializable {

    /**
     * Guarda uma cópia da lista, para o painel não mudar depois de montado.
     */
    public PainelDTO {
        aReceber = List.copyOf(aReceber);
    }

    /**
     * Quanto falta receber dos pedidos em aberto.
     *
     * @return a soma dos saldos
     */
    public BigDecimal totalAReceber() {
        return aReceber.stream().map(SaldoAReceberDTO::saldo).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
