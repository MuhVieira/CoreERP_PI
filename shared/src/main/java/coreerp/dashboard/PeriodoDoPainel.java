package coreerp.dashboard;

import java.time.LocalDate;

/**
 * Os períodos que o painel principal mostra (RF16). O fim é sempre o dia de hoje do servidor.
 */
public enum PeriodoDoPainel {

    /** Só o dia de hoje. */
    HOJE("Hoje"),

    /** Hoje e os 6 dias anteriores. */
    SETE_DIAS("Últimos 7 dias"),

    /** Do dia 1 do mês até hoje. */
    MES("Este mês");

    private final String nomeExibicao;

    PeriodoDoPainel(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    /**
     * O nome do período como aparece na tela.
     *
     * @return ex.: {@code "Últimos 7 dias"}
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }

    /**
     * O primeiro dia do período.
     *
     * @param hoje o dia de hoje, que é o último dia do período
     * @return o primeiro dia, inclusive
     */
    public LocalDate inicio(LocalDate hoje) {
        return switch (this) {
            case HOJE -> hoje;
            case SETE_DIAS -> hoje.minusDays(6);
            case MES -> hoje.withDayOfMonth(1);
        };
    }
}
