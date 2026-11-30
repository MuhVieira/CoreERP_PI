package coreerp.parametro.remoto;

import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.service.TaxasDePagamento;
import coreerp.parametro.DadosDaLojaDTO;
import coreerp.parametro.ParametroRemoto;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.parametro.TaxaDePagamentoDTO;
import coreerp.parametro.service.ParametroService;
import coreerp.pedido.service.ParametrosDoPedido;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Os parâmetros que a tela de parâmetros chama pela rede (implementa o {@link ParametroRemoto} do
 * {@code shared}).
 *
 * <p>Não tem regra de negócio: passa a chamada para o {@link ParametroService}, que confere o
 * papel de quem pede e os valores, e devolve os parâmetros como {@link ParametrosDoPedidoDTO},
 * {@link TaxaDePagamentoDTO} e {@link DadosDaLojaDTO}.</p>
 */
public class ParametroRemotoImpl implements ParametroRemoto {

    private final ParametroService parametros;

    /**
     * Cria a implementação com o service do M12.
     *
     * @param parametros as regras dos parâmetros, o mesmo service que os pedidos consultam
     */
    public ParametroRemotoImpl(ParametroService parametros) {
        this.parametros = parametros;
    }

    @Override
    public ParametrosDoPedidoDTO buscarParametrosDoPedido() {
        ParametrosDoPedido atuais = parametros.parametrosDoPedido();
        return new ParametrosDoPedidoDTO(atuais.percentualSinal(), atuais.valorMinimoGrandeEncomenda());
    }

    @Override
    public void alterarPercentualSinal(long idQuemPede, BigDecimal percentual) {
        parametros.alterarPercentualSinal(paraId(idQuemPede), percentual);
    }

    @Override
    public void alterarValorMinimoGrandeEncomenda(long idQuemPede, BigDecimal valor) {
        parametros.alterarValorMinimoGrandeEncomenda(paraId(idQuemPede), valor);
    }

    @Override
    public List<TaxaDePagamentoDTO> buscarTaxasDePagamento() {
        TaxasDePagamento atuais = parametros.taxasDePagamento();
        return Arrays.stream(FormaPagamento.values())
                .map(forma -> new TaxaDePagamentoDTO(forma, atuais.percentualDe(forma)))
                .toList();
    }

    @Override
    public void alterarTaxaDePagamento(long idQuemPede, FormaPagamento forma, BigDecimal percentual) {
        parametros.alterarTaxaDePagamento(paraId(idQuemPede), forma, percentual);
    }

    @Override
    public DadosDaLojaDTO buscarDadosDaLoja() {
        return parametros.dadosDaLoja();
    }

    @Override
    public DadosDaLojaDTO alterarDadosDaLoja(long idQuemPede, DadosDaLojaDTO dados) {
        return parametros.alterarDadosDaLoja(paraId(idQuemPede), dados);
    }

    private static int paraId(long id) {
        return id < 0 || id > Integer.MAX_VALUE ? 0 : (int) id;
    }
}
