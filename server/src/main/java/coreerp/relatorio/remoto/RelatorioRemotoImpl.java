package coreerp.relatorio.remoto;

import coreerp.dashboard.ResultadoDoPeriodoDTO;
import coreerp.relatorio.MargemDoPedidoDTO;
import coreerp.relatorio.RelatorioRemoto;
import coreerp.relatorio.TipoDeRelatorio;
import coreerp.relatorio.service.RelatorioService;

import java.time.LocalDate;
import java.util.List;

/**
 * Os relatórios pela rede (implementa o {@link RelatorioRemoto} do {@code shared}).
 */
public class RelatorioRemotoImpl implements RelatorioRemoto {

    private final RelatorioService relatorios;

    /**
     * Cria a implementação.
     *
     * @param relatorios os relatórios
     */
    public RelatorioRemotoImpl(RelatorioService relatorios) {
        this.relatorios = relatorios;
    }

    @Override
    public ResultadoDoPeriodoDTO vendas(LocalDate inicio, LocalDate fim) {
        return relatorios.vendas(inicio, fim);
    }

    @Override
    public List<MargemDoPedidoDTO> margemPorPedido(LocalDate inicio, LocalDate fim) {
        return relatorios.margemPorPedido(inicio, fim);
    }

    @Override
    public String exportarCsv(TipoDeRelatorio tipo, LocalDate inicio, LocalDate fim) {
        return relatorios.exportarCsv(tipo, inicio, fim);
    }
}
