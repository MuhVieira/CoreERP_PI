package coreerp.dashboard.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.DashboardRemoto;
import coreerp.dashboard.PainelDTO;
import coreerp.dashboard.PeriodoDoPainel;
import coreerp.dashboard.ResultadoDoPeriodoDTO;
import coreerp.dashboard.service.ResultadoService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * O painel principal pela rede (implementa o {@link DashboardRemoto} do {@code shared}).
 *
 * <p>As contas são as do {@link ResultadoService}; aqui só se escolhe o período pelo relógio do
 * servidor, para as estações verem os mesmos números mesmo com o relógio delas diferente.</p>
 */
public class DashboardRemotoImpl implements DashboardRemoto {

    private final ResultadoService resultados;
    private final Clock relogio;

    /**
     * Cria a implementação.
     *
     * @param resultados as contas do resultado
     * @param relogio    de onde vem o dia de hoje
     */
    public DashboardRemotoImpl(ResultadoService resultados, Clock relogio) {
        this.resultados = resultados;
        this.relogio = relogio;
    }

    @Override
    public PainelDTO painel(PeriodoDoPainel periodo) {
        if (periodo == null) {
            throw new RegraDeNegocioException("Escolha o período do painel.");
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        LocalDate hoje = agora.toLocalDate();
        return new PainelDTO(periodo, resultados.resultadoEntre(periodo.inicio(hoje), hoje),
                resultados.saldosAReceber(), agora);
    }

    @Override
    public ResultadoDoPeriodoDTO resultadoEntre(LocalDate inicio, LocalDate fim) {
        return resultados.resultadoEntre(inicio, fim);
    }
}
