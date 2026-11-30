package coreerp.fiscal.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.service.ResultadoService;
import coreerp.fiscal.NotaFiscalDTO;
import coreerp.fiscal.ResumoFiscalDTO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

/**
 * O resumo fiscal por período (RF09) e a emissão de nota (RF21).
 *
 * <p>As receitas vêm das mesmas contas do painel ({@link ResultadoService}); as despesas pagas
 * chegam pelo construtor, do Financeiro. O imposto é só estimado, pela alíquota informada.</p>
 */
public class FiscalService {

    private static final BigDecimal CEM = new BigDecimal("100");

    private final ResultadoService resultados;
    private final BiFunction<LocalDate, LocalDate, BigDecimal> despesasPagas;
    private final IntFunction<Pedido> buscarPedido;
    private final EmissorFiscal emissor;

    /**
     * Cria o service.
     *
     * @param resultados    as contas do resultado
     * @param despesasPagas a soma das despesas pagas entre duas datas, inclusive
     * @param buscarPedido  acha um pedido pelo número ({@code null} se não existir)
     * @param emissor       quem emite a nota ({@link EmissorFiscal#NENHUM} enquanto não houver)
     */
    public FiscalService(ResultadoService resultados, BiFunction<LocalDate, LocalDate, BigDecimal> despesasPagas,
                         IntFunction<Pedido> buscarPedido, EmissorFiscal emissor) {
        this.resultados = resultados;
        this.despesasPagas = despesasPagas;
        this.buscarPedido = buscarPedido;
        this.emissor = emissor;
    }

    /**
     * Monta o resumo do período.
     *
     * @param inicio   o primeiro dia, inclusive
     * @param fim      o último dia, inclusive
     * @param aliquota a alíquota em porcentagem, de 0 a 100
     * @return o resumo
     * @throws RegraDeNegocioException se a alíquota faltar ou estiver fora de 0 a 100, ou se o
     *                                 período estiver errado
     */
    public ResumoFiscalDTO resumo(LocalDate inicio, LocalDate fim, BigDecimal aliquota) {
        if (aliquota == null || aliquota.signum() < 0 || aliquota.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("Informe a alíquota em porcentagem, de 0 a 100.");
        }
        BigDecimal receitas = resultados.resultadoEntre(inicio, fim).faturamento();
        BigDecimal despesas = despesasPagas.apply(inicio, fim).setScale(2, RoundingMode.HALF_UP);
        BigDecimal imposto = receitas.multiply(aliquota).divide(CEM, 2, RoundingMode.HALF_UP);
        return new ResumoFiscalDTO(inicio, fim, receitas, despesas, aliquota.setScale(2, RoundingMode.HALF_UP), imposto);
    }

    /**
     * Emite a nota de um pedido concluído.
     *
     * @param idPedido o pedido
     * @return a nota
     * @throws RegraDeNegocioException se o pedido não existir, não estiver concluído ou não houver
     *                                 emissor ligado
     */
    public NotaFiscalDTO emitirNota(int idPedido) {
        Pedido pedido = buscarPedido.apply(idPedido);
        if (pedido == null) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " não foi encontrado.");
        }
        if (pedido.getStatusPedido() != StatusPedido.CONCLUIDO) {
            throw new RegraDeNegocioException("Só dá para emitir a nota de um pedido concluído.");
        }
        try {
            return emissor.emitir(pedido);
        } catch (UnsupportedOperationException e) {
            throw new RegraDeNegocioException(e.getMessage());
        }
    }
}
